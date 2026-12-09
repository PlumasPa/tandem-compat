param(
    [int]$BootTimeoutSec = 600
)
$ErrorActionPreference = 'Stop'
$repo   = 'E:\001MyWorkSpace\MC\tandem-compat-1201'
$root   = 'E:\001MyWorkSpace\MC\testpacks-1201'
$pack   = Join-Path $root 'forge'
$srv    = Join-Path $root 'runtime\forge'
$java   = 'E:\001MyWorkSpace\MC\.toolchains\jdk-17.0.21.1+2\bin\java.exe'
$rconPort = 25587
$report = Join-Path $root '_logs\compat6-extendedae-acceptance.log'
$console = Join-Path $root '_logs\forge-compat6-extendedae.log'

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

# refresh the adapter jar from build output so the pack is never stale
$lib = Join-Path $repo 'modules\extendedae_plus\forge\1.20.1\build\libs'
Get-ChildItem $lib -Filter 'tandem-compat-extendedae_plus-forge-*.jar' |
    Copy-Item -Destination (Join-Path $pack 'mods') -Force

# ---------------- prepare runtime (default pack: EnderIO present, Create disabled) ----------------
$modsDir = Join-Path $srv 'mods'
New-Item -ItemType Directory -Force -Path $modsDir | Out-Null
Get-ChildItem $modsDir -Filter *.jar -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item (Join-Path $pack 'mods\*.jar') $modsDir -Force
[System.IO.File]::WriteAllText((Join-Path $srv 'eula.txt'), "eula=true`n", (New-Object System.Text.UTF8Encoding($false)))
$propsPath = Join-Path $srv 'server.properties'
$props = Get-Content $propsPath -Raw
$props = [regex]::Replace($props, '(?m)^level-name=.*$', 'level-name=world')
$props = [regex]::Replace($props, '(?m)^enable-rcon=.*$', 'enable-rcon=true')
$props = [regex]::Replace($props, '(?m)^rcon.port=.*$', "rcon.port=$rconPort")
[System.IO.File]::WriteAllText($propsPath, $props, (New-Object System.Text.UTF8Encoding($false)))

# Tandem serves /mcp on the shared HTTP port (config/tandem `mcp.port` + 1 in this build);
# the log line "Shared HTTP listening on ...:18767 (/skins, /mcp)" is authoritative.
$mcpPort = 18767
Log "[compat6:extendedae] mcpPort=$mcpPort"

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
$script:srvProc = $p
Log "[compat6:extendedae] pid=$($p.Id) start $(Get-Date -Format o)"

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
    Log "[compat6:extendedae] FAIL boot (exited=$($p.HasExited))"
    Get-Content $console -Tail 80 -ErrorAction SilentlyContinue | ForEach-Object { Log "  $_" }
    if (-not $p.HasExited) { & taskkill /PID $p.Id /T /F | Out-Null }
    exit 2
}
Log "[compat6:extendedae] BOOT OK"
Start-Sleep -Seconds 3
Rcon 'gamerule doMobSpawning false' | Out-Null
Rcon 'kill @e[type=minecraft:slime]' | Out-Null
Rcon 'effect give Tester minecraft:instant_health 5 10 true' | Out-Null
Rcon 'tandem summon Tester' | Out-Null
Start-Sleep -Seconds 2

Log '=== mods present (AE chain) ==='
foreach ($jar in (Get-ChildItem $modsDir -Filter '*.jar' | Where-Object {
            $_.Name -match 'ExtendedAE|extendedae|Glodium|appliedenergistics' })) {
    Log ("  " + $jar.Name)
}

Log '=== tandem compat list ==='
$list = Rcon 'tandem compat list'
foreach ($line in ($list -split "`r?`n")) { if ($line.Trim()) { Log "  $line" } }

Mcp 'initialize' @{ protocolVersion = '2025-06-18'; capabilities = @{}; clientInfo = @{ name = 'compat6-extendedae'; version = '1' } } | Out-Null
try { Mcp 'notifications/initialized' @{} | Out-Null } catch { }

$candidates = @('extendedae_plus:circuit_cutter_plus', 'extendedae_plus:assembler_matrix_pattern_plus',
    'extendedae_plus:assembler_matrix_crafter_plus', 'extendedae_plus:network_pattern_controller',
    'extendedae_plus:wireless_transceiver', 'extendedae_plus:labeled_wireless_transceiver',
    'extendedae_plus:mirror_pattern_provider')
$x = 20
foreach ($block in $candidates) {
    Log "=== probe $block @ $x,-60,0"
    Rcon ("forceload add $x 0") | Out-Null
    Rcon ("tp Tester $x -60 2 180 0") | Out-Null
    Start-Sleep -Milliseconds 600
    $sb = Rcon ("setblock $x -60 0 $block replace")
    Log ("  setblock -> " + ($sb -join ' '))
    Start-Sleep -Milliseconds 2000
    $snap = Snap $x -60 0
    $controls = @($snap.data.controls)
    Log ("  describe controls=" + $controls.Count)
    if ($controls.Count -le 1) {
        Log ("  raw=" + ($snap | ConvertTo-Json -Depth 8 -Compress))
    } else {
        foreach ($ctl in $controls) {
            $val = if ($ctl.metadata.value) { $ctl.metadata.value } else { '' }
            $acts = @($ctl.actions) -join '|'
            Log ("    " + $ctl.id + " kind=" + $ctl.kind + " actions=" + $acts + " value=" + $val)
        }
    }
    $x += 4
}

Log ''
Log '=== canonical case: extendedae_plus:mirror_pattern_provider ==='
$x = 60
$block = 'extendedae_plus:mirror_pattern_provider'
$pass = 0
$fail = 0
Rcon ("forceload add $x 0") | Out-Null
Rcon ("tp Tester $x -60 2 180 0") | Out-Null
Start-Sleep -Milliseconds 800
$sb = Rcon ("setblock $x -60 0 $block replace")
Log ("  setblock -> " + ($sb -join ' '))
Start-Sleep -Milliseconds 2500
try {
    $snap = Snap $x -60 0
    $controls = @($snap.data.controls)
    Log ("  describe controls=" + $controls.Count)
    if ($controls.Count -lt 10) { throw 'provider did not describe the target control surface' }
    $status = Control $snap 'extendedae_plus.status'
    if (-not $status) { throw 'extendedae_plus.status missing' }
    if ($status.metadata.block -ne $block) { throw "status block mismatch: $($status.metadata.block)" }
    $tanks = @($controls | Where-Object { $_.id -like 'extendedae_plus.tank.*' })
    $slots = @($controls | Where-Object { $_.id -like 'extendedae_plus.slot.*' })
    Log ("  tanks=" + $tanks.Count + " slots=" + $slots.Count +
            " writable_slots=" + @($slots | Where-Object { $_.kind -eq 'TEXT_FIELD' }).Count)

    $ro = Act $x -60 0 'extendedae_plus.status' 'SET_VALUE' 'x' $null
    Log ("  invoke(extendedae_plus.status,SET_VALUE) -> " + $ro.content[0].text)

    $slotId = $slots[0].id
    $wr = Act $x -60 0 $slotId 'SET_VALUE' 'minecraft:stone' @{ count = 1 }
    Log ("  invoke(" + $slotId + ",SET_VALUE minecraft:stone) -> " + $wr.content[0].text)
    Start-Sleep -Milliseconds 400
    $snap2 = Snap $x -60 0
    $after = Control $snap2 $slotId
    Log ("  readback " + $slotId + " value=" + $after.metadata.value)

    $statusText = $ro.content[0].text
    $slotText = $wr.content[0].text
    $writable = @($slots | Where-Object { $_.kind -eq 'TEXT_FIELD' })
    if ($writable.Count -eq 0 -and $slotText -match 'UNSUPPORTED_ACTION') {
        Log '  RESULT: READ_ONLY (describe works; target exposes a read-only IItemHandler, no writable capability)'
        $pass++
    } elseif ($slotText -match '"ok":true' -and $after.metadata.value -match 'minecraft:stone') {
        Log '  RESULT: PASS (slot write + readback)'
        $pass++
    } else {
        throw "unexpected write result: $slotText"
    }
} catch {
    $fail++
    Log ("  FAIL: " + $_.Exception.Message)
}

Log "[compat6:extendedae] pass=$pass fail=$fail"
try { Rcon 'stop' | Out-Null; Log '[compat6] stop sent' } catch { }
$exitBy = (Get-Date).AddSeconds(120)
while (-not $p.HasExited -and (Get-Date) -lt $exitBy) { Start-Sleep -Milliseconds 500 }
if (-not $p.HasExited) { & taskkill /PID $p.Id /T /F | Out-Null }
if ($fail -gt 0) { exit 1 }
exit 0
