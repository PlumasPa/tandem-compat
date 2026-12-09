param(
    [Parameter(Mandatory = $true)][ValidateSet('botania_blood', 'create')][string]$Phase,
    [int]$BootTimeoutSec = 600
)
$ErrorActionPreference = 'Stop'
$repo   = 'E:\001MyWorkSpace\MC\tandem-compat-1201'
$root   = 'E:\001MyWorkSpace\MC\testpacks-1201'
$pack   = Join-Path $root 'forge'
$srv    = Join-Path $root 'runtime\forge'
$java   = 'E:\001MyWorkSpace\MC\.toolchains\jdk-17.0.21.1+2\bin\java.exe'
$rconPort = 25587
$mcpPort  = 18767
$report = Join-Path $root ("_logs\compat5-" + $Phase + "-acceptance.log")
$console = Join-Path $root ("_logs\forge-compat5-" + $Phase + ".log")

function Log([string]$line) {
    Write-Host $line
    [System.IO.File]::AppendAllText($report, $line + "`n", (New-Object System.Text.UTF8Encoding($false)))
}

# refresh module jars from build output so the pack is never stale
foreach ($m in @('botania', 'blood_magic', 'create')) {
    $lib = Join-Path $repo "modules\$m\forge\1.20.1\build\libs"
    Get-ChildItem $lib -Filter "tandem-compat-$m-forge-*.jar" |
        Copy-Item -Destination (Join-Path $pack 'mods') -Force
}

# ---------------- prepare runtime ----------------
$modsDir = Join-Path $srv 'mods'
New-Item -ItemType Directory -Force -Path $modsDir | Out-Null
Get-ChildItem $modsDir -Filter *.jar -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item (Join-Path $pack 'mods\*.jar') $modsDir -Force
[System.IO.File]::WriteAllText((Join-Path $srv 'eula.txt'), "eula=true`n", (New-Object System.Text.UTF8Encoding($false)))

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
$p = Start-Process -FilePath $java -ArgumentList @('-Xmx4G', '-Xms1G', '-Dfile.encoding=UTF-8',
        '@libraries\net\minecraftforge\forge\1.20.1-47.4.29\win_args.txt', 'nogui') `
    -WorkingDirectory $srv -RedirectStandardOutput $console -RedirectStandardError ($console + '.err') `
    -WindowStyle Hidden -PassThru
Log "[compat5:$Phase] pid=$($p.Id) start $(Get-Date -Format o)"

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
    Log "[compat5:$Phase] FAIL boot (exited=$($p.HasExited))"
    Get-Content $console -Tail 80 -ErrorAction SilentlyContinue | ForEach-Object { Log "  $_" }
    if (-not $p.HasExited) { & taskkill /PID $p.Id /T /F | Out-Null }
    exit 2
}
Log "[compat5:$Phase] BOOT OK"
Start-Sleep -Seconds 3
Rcon 'gamerule doMobSpawning false' | Out-Null
Rcon 'kill @e[type=minecraft:slime]' | Out-Null
Rcon 'effect give Tester minecraft:instant_health 5 10 true' | Out-Null
Rcon 'tandem summon Tester' | Out-Null
Start-Sleep -Seconds 2

Log '=== tandem compat list ==='
$list = Rcon 'tandem compat list'
foreach ($line in ($list -split "`r?`n")) { if ($line.Trim()) { Log "  $line" } }

Mcp 'initialize' @{ protocolVersion = '2025-06-18'; capabilities = @{}; clientInfo = @{ name = "compat5-$Phase"; version = '1' } } | Out-Null
try { Mcp 'notifications/initialized' @{} | Out-Null } catch { }

if ($Phase -eq 'botania_blood') {
    $cases = @(
        @{ mod='botania'; block='botania:mana_pool'; control='botania.mana.receive';
           action='SET_VALUE'; value='1000'; arguments=$null; readback='botania.mana' },
        @{ mod='blood_magic'; block='bloodmagic:altar'; control='bloodmagic.altar.fill';
           action='SET_VALUE'; value='1000'; arguments=$null; readback='bloodmagic.altar.blood' }
    )
} else {
    $cases = @(
        @{ mod='create'; block='create:sequenced_gearshift'; control='create.sequencer.add';
           action='CUSTOM'; value=$null; arguments=@{ type='DELAY'; value='20'; speed='FORWARD' };
           readback='create.sequencer.count' }
    )
}

$x = 10
$pass = 0
$fail = 0
foreach ($c in $cases) {
    Log "=== $($c.mod) $($c.block) @ $x,-60,0"
    Rcon ("forceload add $x 0") | Out-Null
    Rcon ("tp Tester $x -60 2 180 0") | Out-Null
    Start-Sleep -Milliseconds 1000
    $sb = $null
    for ($sbTry = 1; $sbTry -le 3; $sbTry++) {
        $sb = Rcon ("setblock $x -60 0 $($c.block) replace")
        if (($sb -join ' ') -match 'Changed the block') { break }
        Start-Sleep -Milliseconds 1500
    }
    Log ("  setblock -> " + ($sb -join ' '))
    Start-Sleep -Milliseconds 3000
    try {
        $snap = $null
        for ($attempt = 1; $attempt -le 6; $attempt++) {
            $snap = Snap $x -60 0
            if ((Control $snap $c.control) -or (@($snap.data.controls).Count -gt 1)) { break }
            Log ("  describe attempt $attempt empty, retrying")
            Start-Sleep -Milliseconds 2000
        }
        $controls = @($snap.data.controls)
        if ($controls.Count -le 1) { Log ("  raw=" + ($snap | ConvertTo-Json -Depth 8 -Compress)) }
        Log ("  describe controls=" + $controls.Count)
        foreach ($ctl in $controls) {
            Log ("    " + $ctl.id + " kind=" + $ctl.kind + " value=" + $ctl.metadata.value)
        }
        $hit = Control $snap $c.control
        if (-not $hit) { throw "control $($c.control) not described" }
        $before = Control $snap $c.readback
        Log ("  readback.before " + $c.readback + "=" + $before.metadata.value + " " + $before.metadata.blood + $before.metadata.count)
        $act = Act $x -60 0 $c.control $c.action $c.value $c.arguments
        Log ("  invoke(" + $c.control + "," + $c.action + ") -> " + $act.content[0].text)
        Start-Sleep -Milliseconds 500
        $snap2 = Snap $x -60 0
        $after = Control $snap2 $c.readback
        Log ("  readback.after " + $c.readback + " value=" + $after.metadata.value + " blood=" + $after.metadata.blood + " count=" + $after.metadata.count)
        $ok = $false
        if ($c.mod -eq 'botania') {
            $ok = [int]$after.metadata.mana -ge 1000
        } elseif ($c.mod -eq 'blood_magic') {
            $ok = [int]$after.metadata.blood -gt 0
        } else {
            $ok = [int]$after.metadata.count -ge 3
        }
        if (-not $ok) { throw "readback did not change ($($c.readback)=$($after.metadata.value))" }
        $pass++
    } catch {
        $fail++
        Log ("  FAIL: " + $_.Exception.Message)
    }
    $x += 4
}

Log "[compat5:$Phase] pass=$pass fail=$fail"
try { Rcon 'stop' | Out-Null; Log '[compat5] stop sent' } catch { }
$exitBy = (Get-Date).AddSeconds(120)
while (-not $p.HasExited -and (Get-Date) -lt $exitBy) { Start-Sleep -Milliseconds 500 }
if (-not $p.HasExited) { & taskkill /PID $p.Id /T /F | Out-Null }
if ($fail -gt 0) { exit 1 }
exit 0
