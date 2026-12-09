param(
    [int]$BootTimeoutSec = 600
)
$ErrorActionPreference = 'Stop'
$repo   = 'E:\001MyWorkSpace\MC\tandem-compat-1201'
$root   = 'E:\001MyWorkSpace\MC\testpacks-1201'
$pack   = Join-Path $root 'forge'
$disabled = Join-Path $root '_disabled'
$srv    = Join-Path $root 'runtime\forge'
$java   = 'E:\001MyWorkSpace\MC\.toolchains\jdk-17.0.21.1+2\bin\java.exe'
$rconPort = 25587
$mcpPort  = 18767
$world  = 'world-create2'
$report = Join-Path $root '_logs\compat6-create-acceptance.log'
$console = Join-Path $root '_logs\forge-compat6-create.log'

function Log([string]$line) {
    Write-Host $line
    [System.IO.File]::AppendAllText($report, $line + "`n", (New-Object System.Text.UTF8Encoding($false)))
}
trap {
    Log ("  TRAP: " + $_.Exception.Message)
    if ($script:srvProc -and -not $script:srvProc.HasExited) {
        & taskkill /PID $script:srvProc.Id /T /F | Out-Null
    }
    exit 1
}

# refresh module jar from build output
Get-ChildItem (Join-Path $repo 'modules\create\forge\1.20.1\build\libs') -Filter 'tandem-compat-create-forge-*.jar' |
    Copy-Item -Destination (Join-Path $pack 'mods') -Force

# ---------------- isolated runtime: minimal Create-only set ----------------
# The host is memory-constrained while another session runs a client, so this re-verification
# boots only what the Create adapter needs (Create bundles Flywheel/Registrate/MixinExtras via
# JarJar). The earlier full-pack run is compat5-create-acceptance.log.
$modsDir = Join-Path $srv 'mods'
New-Item -ItemType Directory -Force -Path $modsDir | Out-Null
Get-ChildItem $modsDir -Filter *.jar -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item (Join-Path $disabled 'create-1.20.1-0.5.1.j.jar') $modsDir -Force
Copy-Item (Join-Path $pack 'mods\tandem-0.1.0+mc1.20.1.jar') $modsDir -Force
Copy-Item (Join-Path $pack 'mods\tandem-compat-create-forge-1.20.1-0.1.0.jar') $modsDir -Force
[System.IO.File]::WriteAllText((Join-Path $srv 'eula.txt'), "eula=true`n", (New-Object System.Text.UTF8Encoding($false)))

$propsPath = Join-Path $srv 'server.properties'
$props = Get-Content $propsPath -Raw
$props = [regex]::Replace($props, '(?m)^level-name=.*$', "level-name=$world")
$props = [regex]::Replace($props, '(?m)^enable-rcon=.*$', 'enable-rcon=true')
$props = [regex]::Replace($props, '(?m)^rcon.port=.*$', "rcon.port=$rconPort")
[System.IO.File]::WriteAllText($propsPath, $props, (New-Object System.Text.UTF8Encoding($false)))

# seed the world's tandem serverconfig so the MCP server is enabled on first boot
$newCfgDir = Join-Path $srv "$world\serverconfig"
New-Item -ItemType Directory -Force -Path $newCfgDir | Out-Null
Copy-Item (Join-Path $srv 'world\serverconfig\tandem-server.toml') (Join-Path $newCfgDir 'tandem-server.toml') -Force
Log "[compat6:create] world=$world mcpPort=$mcpPort"

function Rcon([string]$command) {
    & powershell -NoProfile -ExecutionPolicy Bypass -File 'E:\001MyWorkSpace\MC\tandem-wt-1201-int\tools\rcon.ps1' -Command $command -Port $rconPort
}

$script:session = $null
function Mcp([string]$method, $params) {
    $token = (Get-Content (Join-Path $srv 'config\tandem\mcp-token.txt') -Raw).Trim()
    $headers = @{ Authorization = "Bearer $token"; Accept = 'application/json, text/event-stream' }
    if ($script:session) { $headers['Mcp-Session-Id'] = $script:session }
    $body = @{ jsonrpc = '2.0'; id = 1; method = $method; params = $params } | ConvertTo-Json -Depth 12 -Compress
    $resp = Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:$mcpPort/mcp" -Method Post `
        -ContentType 'application/json' -Headers $headers -Body $body -TimeoutSec 30
    $sid = $resp.Headers['Mcp-Session-Id']
    if ($sid) { $script:session = @($sid)[0] }
    $text = $resp.Content
    if ($text -match '(?m)^data:\s*(.+)$') { $text = $Matches[1] }
    return ($text | ConvertFrom-Json)
}
function Tool([string]$name, $arguments) {
    $r = Mcp 'tools/call' @{ name = $name; arguments = $arguments }
    if ($r.error) { throw ("tools/call $name failed: " + ($r.error | ConvertTo-Json -Compress)) }
    return $r.result
}
function Pos($x, $y, $z) { return @{ x = $x; y = $y; z = $z } }
function Snap($x, $y, $z) {
    $r = Tool 'gui_snapshot' @{ pos = (Pos $x $y $z); include_controls = $true; max_controls = 256 }
    return ($r.content[0].text | ConvertFrom-Json)
}
function Act($x, $y, $z, $control, $action, $value, $arguments) {
    $a = @{ pos = (Pos $x $y $z); control = $control; action = $action }
    if ($null -ne $value) { $a.value = $value }
    if ($null -ne $arguments) { $a.arguments = $arguments }
    return Tool 'gui_act' $a
}
function Control($snap, $id) {
    return (@($snap.data.controls) | Where-Object { $_.id -eq $id } | Select-Object -First 1)
}

# ---------------- start ----------------
[System.IO.File]::WriteAllText($report, '', (New-Object System.Text.UTF8Encoding($false)))
$latest = Join-Path $srv 'logs\latest.log'
if (Test-Path $latest) { Remove-Item $latest -Force }
$p = Start-Process -FilePath $java -ArgumentList @('-Xmx2G', '-Xms512M', '-Dfile.encoding=UTF-8',
        '@libraries\net\minecraftforge\forge\1.20.1-47.4.29\win_args.txt', 'nogui') `
    -WorkingDirectory $srv -RedirectStandardOutput $console -RedirectStandardError ($console + '.err') `
    -WindowStyle Hidden -PassThru
$script:srvProc = $p
Log "[compat6:create] pid=$($p.Id) start $(Get-Date -Format o)"

$deadline = (Get-Date).AddSeconds($BootTimeoutSec)
$done = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    if (Test-Path $latest) {
        $text = Get-Content $latest -Raw -ErrorAction SilentlyContinue
        if ($text -match 'Done \(') { $done = $true; break }
    }
    if ($p.HasExited) { break }
}
if (-not $done) {
    Log "[compat6:create] FAIL boot (exited=$($p.HasExited))"
    Get-Content $console -Tail 80 -ErrorAction SilentlyContinue | ForEach-Object { Log "  $_" }
    if (-not $p.HasExited) { & taskkill /PID $p.Id /T /F | Out-Null }
    exit 2
}
Log "[compat6:create] BOOT OK"
Start-Sleep -Seconds 3
Rcon 'gamerule doMobSpawning false' | Out-Null
Rcon 'kill @e[type=minecraft:slime]' | Out-Null
Rcon 'effect give Tester minecraft:instant_health 5 10 true' | Out-Null
Rcon 'tandem summon Tester' | Out-Null
Start-Sleep -Seconds 2

Log '=== mods present (create chain) ==='
foreach ($jar in (Get-ChildItem $modsDir -Filter '*.jar' | Where-Object {
            $_.Name -match '^create|create-1\.20|flywheel|Registrate' })) {
    Log ("  " + $jar.Name)
}
Log '=== tandem compat list ==='
$list = Rcon 'tandem compat list'
foreach ($line in ($list -split "`r?`n")) { if ($line.Trim()) { Log "  $line" } }

Mcp 'initialize' @{ protocolVersion = '2025-06-18'; capabilities = @{}; clientInfo = @{ name = 'compat6-create'; version = '1' } } | Out-Null
try { Mcp 'notifications/initialized' @{} | Out-Null } catch { }

$pass = 0
$fail = 0
$x = 10
$block = 'create:sequenced_gearshift'
Log "=== $block @ $x,-60,0 (fresh world $world)"
Rcon ("forceload add $x 0") | Out-Null
Rcon ("tp Tester $x -60 2 180 0") | Out-Null
Start-Sleep -Milliseconds 800
$sb = Rcon ("setblock $x -60 0 $block replace")
Log ("  setblock -> " + ($sb -join ' '))
Start-Sleep -Milliseconds 3000
try {
    $snap = $null
    for ($attempt = 1; $attempt -le 6; $attempt++) {
        $snap = Snap $x -60 0
        if (Control $snap 'create.sequencer.add') { break }
        Log ("  describe attempt ${attempt}: controls=" + @($snap.data.controls).Count)
        Start-Sleep -Milliseconds 1500
    }
    $controls = @($snap.data.controls)
    Log ("  describe controls=" + $controls.Count)
    foreach ($ctl in $controls) {
        $val = if ($ctl.metadata.value) { $ctl.metadata.value } else { '' }
        Log ("    " + $ctl.id + " kind=" + $ctl.kind + " value=" + $val)
    }
    $add = Control $snap 'create.sequencer.add'
    $cnt = Control $snap 'create.sequencer.count'
    if (-not $add) { throw 'create.sequencer.add not described' }
    if (-not $cnt) { throw 'create.sequencer.count not described' }
    $before = [int]$cnt.metadata.count
    Log ("  readback.before create.sequencer.count=" + $before)
    $act = Act $x -60 0 'create.sequencer.add' 'CUSTOM' $null @{ type = 'DELAY'; value = '20'; speed = 'FORWARD' }
    Log ("  invoke(create.sequencer.add,CUSTOM DELAY 20) -> " + $act.content[0].text)
    Start-Sleep -Milliseconds 600
    $snap2 = Snap $x -60 0
    $cnt2 = Control $snap2 'create.sequencer.count'
    Log ("  readback.after create.sequencer.count=" + $cnt2.metadata.count)
    if ([int]$cnt2.metadata.count -ne ($before + 1)) { throw "count did not increase ($before -> $($cnt2.metadata.count))" }
    Log '  RESULT: PASS'
    $pass++
} catch {
    $fail++
    Log ("  FAIL: " + $_.Exception.Message)
}

Log "[compat6:create] pass=$pass fail=$fail"
try { Rcon 'stop' | Out-Null; Log '[compat6] stop sent' } catch { }
$exitBy = (Get-Date).AddSeconds(120)
while (-not $p.HasExited -and (Get-Date) -lt $exitBy) { Start-Sleep -Milliseconds 500 }
if (-not $p.HasExited) { & taskkill /PID $p.Id /T /F | Out-Null }
if ($fail -gt 0) { exit 1 }
exit 0
