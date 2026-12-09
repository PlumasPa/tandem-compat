param(
    [Parameter(Mandatory = $true)][string]$Module,
    [Parameter(Mandatory = $true)][string]$BlockCommand,
    [Parameter(Mandatory = $true)][string]$ProbeControl,
    [string]$ProbeAction = 'SET_VALUE',
    [string]$ProbeValue = '',
    [string]$ExpectValue = '',
    [string]$RestoreValue = '',
    [string]$Readback = 'control',
    [string]$ReadbackExpectBlock = 'minecraft:air',
    [string]$SetupCommand = '',
    [int]$BlockX = 10,
    [int]$Port = 25598,
    [int]$RconPort = 25587,
    [int]$BootTimeoutSec = 180
)

# Single-module acceptance for the NeoForge 1.20.1 compat adapters.
# The caller populates testpacks-1201/neoforge/mods with tandem core, the target
# mod (+ dependencies) and the built adapter. This script boots the dedicated
# server, checks `tandem compat list`, describes the block at 10,-60,0 and invokes
# one control, then reads the value back.
$ErrorActionPreference = 'Stop'
$root = 'E:\001MyWorkSpace\MC\testpacks-1201'
$pack = Join-Path $root 'neoforge'
$srv = Join-Path $root 'runtime\neoforge'
$java = 'E:\001MyWorkSpace\MC\.toolchains\jdk-17.0.21.1+2\bin\java.exe'
$pw = 'tandem-test'
$logDir = Join-Path $root '_logs'
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$report = Join-Path $logDir "neoforge-compat-$Module.log"
$console = Join-Path $logDir "neoforge-compat-$Module-console.log"

function Write-Report([string]$line) {
    Write-Host $line
    [System.IO.File]::AppendAllText($report, $line + "`n", (New-Object System.Text.UTF8Encoding($false)))
}

# ---------------- prepare runtime ----------------
$modsDir = Join-Path $srv 'mods'
New-Item -ItemType Directory -Force -Path $modsDir | Out-Null
Get-ChildItem $modsDir -Filter *.jar -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item (Join-Path $pack 'mods\*.jar') $modsDir -Force
[System.IO.File]::WriteAllText((Join-Path $srv 'eula.txt'), "eula=true`n", (New-Object System.Text.UTF8Encoding($false)))
$props = @(
    "server-port=$Port",
    'enable-rcon=true',
    "rcon.port=$RconPort",
    "rcon.password=$pw",
    'online-mode=false',
    'spawn-protection=0',
    'max-tick-time=-1',
    'level-type=minecraft:flat',
    'generate-structures=false',
    'view-distance=6',
    'simulation-distance=4',
    'allow-nether=false',
    'sync-chunk-writes=false',
    'motd=Tandem NeoForge compat acceptance'
) -join "`n"
[System.IO.File]::WriteAllText((Join-Path $srv 'server.properties'), $props + "`n", (New-Object System.Text.UTF8Encoding($false)))
$cfgSrc = 'E:\001MyWorkSpace\MC\tandem-wt-1201-int\neoforge\run\server'
Copy-Item (Join-Path $cfgSrc 'config\tandem-common.toml') (Join-Path $srv 'config\tandem-common.toml') -Force -ErrorAction SilentlyContinue
# Several acceptance servers can run side by side; give this one its own shared
# skin/MCP HTTP port instead of fighting over the default 18767.
$cfgPath = Join-Path $srv 'config\tandem-common.toml'
if (Test-Path $cfgPath) {
    $httpPort = $Port + 1000
    $cfgText = [System.IO.File]::ReadAllText($cfgPath)
    $cfgText = [regex]::Replace($cfgText, '(?m)^\s*http_port\s*=\s*\d+', "`thttp_port = $httpPort")
    [System.IO.File]::WriteAllText($cfgPath, $cfgText, (New-Object System.Text.UTF8Encoding($false)))
}
New-Item -ItemType Directory -Force -Path (Join-Path $srv 'world\serverconfig') | Out-Null
Copy-Item (Join-Path $cfgSrc 'world\serverconfig\tandem-server.toml') (Join-Path $srv 'world\serverconfig\tandem-server.toml') -Force -ErrorAction SilentlyContinue
$serverCfgPath = Join-Path $srv 'world\serverconfig\tandem-server.toml'
if (Test-Path $serverCfgPath) {
    $serverCfg = [System.IO.File]::ReadAllText($serverCfgPath)
    $serverCfg = [regex]::Replace($serverCfg, '(?m)^\s*port\s*=\s*\d+', "`tport = $($Port + 999)")
    [System.IO.File]::WriteAllText($serverCfgPath, $serverCfg, (New-Object System.Text.UTF8Encoding($false)))
}

# ---------------- RCON ----------------
function Read-Exact([System.IO.Stream]$stream, [int]$count) {
    $buffer = New-Object byte[] $count
    $offset = 0
    while ($offset -lt $count) {
        $read = $stream.Read($buffer, $offset, $count - $offset)
        if ($read -le 0) { throw 'RCON stream closed' }
        $offset += $read
    }
    return $buffer
}
function Send-RconPacket([System.IO.Stream]$stream, [int]$id, [int]$type, [string]$body) {
    $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes($body)
    $ms = New-Object System.IO.MemoryStream
    $bw = New-Object System.IO.BinaryWriter($ms)
    $bw.Write([int](4 + 4 + $bodyBytes.Length + 2))
    $bw.Write([int]$id); $bw.Write([int]$type); $bw.Write($bodyBytes)
    $bw.Write([byte]0); $bw.Write([byte]0); $bw.Flush()
    $bytes = $ms.ToArray()
    $stream.Write($bytes, 0, $bytes.Length); $stream.Flush()
}
function Read-RconPacket([System.IO.Stream]$stream) {
    $length = [System.BitConverter]::ToInt32((Read-Exact $stream 4), 0)
    $payload = Read-Exact $stream $length
    return [pscustomobject]@{
        Id = [System.BitConverter]::ToInt32($payload, 0)
        Type = [System.BitConverter]::ToInt32($payload, 4)
        Body = [System.Text.Encoding]::UTF8.GetString($payload, 8, [Math]::Max(0, $length - 10))
    }
}
$script:RconClient = $null
$script:RconStream = $null
$script:RconId = 0
function Connect-Rcon() {
    $script:RconClient = New-Object System.Net.Sockets.TcpClient
    $script:RconClient.Connect('127.0.0.1', $RconPort)
    $script:RconStream = $script:RconClient.GetStream()
    $script:RconStream.ReadTimeout = 15000
    Send-RconPacket $script:RconStream 1 3 $pw
    $auth = Read-RconPacket $script:RconStream
    if ($auth.Id -eq -1) { throw 'RCON authentication failed' }
}
function Close-Rcon() {
    if ($script:RconClient) {
        try { $script:RconClient.Close() } catch { }
    }
    $script:RconClient = $null
    $script:RconStream = $null
}
function Invoke-RconOnce([string]$command) {
    if (-not $script:RconClient) { Connect-Rcon }
    $script:RconId++
    Send-RconPacket $script:RconStream $script:RconId 2 $command
    return (Read-RconPacket $script:RconStream).Body
}
function Invoke-Rcon([string]$command) {
    # Keep one authenticated connection for the whole run: the vanilla RCON
    # listener eventually stops accepting fresh clients after many short-lived
    # connections. Reconnect once if the stream was closed.
    for ($attempt = 1; ; $attempt++) {
        try {
            return (Invoke-RconOnce $command)
        } catch {
            Close-Rcon
            if ($attempt -ge 4) { throw }
            Start-Sleep -Milliseconds 700
        }
    }
}
function Say([string]$title, [string]$text) {
    Write-Report "=== $title ==="
    foreach ($line in ($text -split "`r?`n")) { if ($line -ne '') { Write-Report "  $line" } }
}

# ---------------- MCP (Streamable HTTP) ----------------
$script:McpSession = $null
$script:McpPort = 18766
function Invoke-Mcp([string]$method, $params) {
    $tokenFile = Get-ChildItem (Join-Path $srv 'config') -Recurse -Filter 'mcp-token.txt' -ErrorAction SilentlyContinue | Select -First 1
    if (-not $tokenFile) { throw 'mcp-token.txt not found under config/' }
    $token = (Get-Content $tokenFile.FullName -Raw).Trim()
    $headers = @{ Authorization = "Bearer $token"; Accept = 'application/json, text/event-stream' }
    if ($script:McpSession) { $headers['Mcp-Session-Id'] = $script:McpSession }
    $body = @{ jsonrpc = '2.0'; id = 1; method = $method; params = $params } | ConvertTo-Json -Depth 12 -Compress
    $resp = Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:$($script:McpPort)/mcp" -Method Post `
        -ContentType 'application/json' -Headers $headers -Body $body -TimeoutSec 30
    $sid = $resp.Headers['Mcp-Session-Id']
    if ($sid) { $script:McpSession = @($sid)[0] }
    $text = $resp.Content
    if ($text -match '(?m)^data:\s*(.+)$') { $text = $Matches[1] }
    return ($text | ConvertFrom-Json)
}
function Initialize-Mcp {
    $r = Invoke-Mcp 'initialize' @{ protocolVersion = '2025-06-18'; capabilities = @{}; clientInfo = @{ name = 'tandem-neoforge-acceptance'; version = '1' } }
    Invoke-Mcp 'notifications/initialized' @{} | Out-Null
    return $r
}
function Invoke-Tool([string]$name, $arguments) {
    $r = Invoke-Mcp 'tools/call' @{ name = $name; arguments = $arguments }
    if ($r.error) { throw ("tools/call $name failed: " + ($r.error | ConvertTo-Json -Compress)) }
    return $r.result
}

# ---------------- start server ----------------
# A previous acceptance run can leave the dedicated server alive on the same
# ports; stop only java processes whose command line belongs to this pack.
Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -like '*testpacks-1201\runtime\neoforge*' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
[System.IO.File]::WriteAllText($report, '', (New-Object System.Text.UTF8Encoding($false)))
$latest = Join-Path $srv 'logs\latest.log'
if (Test-Path $latest) { Remove-Item $latest -Force }
$javaArgs = @('-Xmx2G', '-Xms512M', '-Dfile.encoding=UTF-8',
    '@libraries\net\neoforged\forge\1.20.1-47.1.106\win_args.txt', 'nogui')
Write-Report "[neoforge] module=$Module start $(Get-Date -Format o) port=$Port rcon=$RconPort"
$proc = Start-Process -FilePath $java -ArgumentList $javaArgs -WorkingDirectory $srv `
    -RedirectStandardOutput $console -RedirectStandardError ($console + '.err') -WindowStyle Hidden -PassThru

$deadline = (Get-Date).AddSeconds($BootTimeoutSec)
$done = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    if (Test-Path $latest) {
        $text = Get-Content $latest -Raw -ErrorAction SilentlyContinue
        if ($text -match 'Done \(') { $done = $true; break }
    }
    if ($proc.HasExited) { break }
}
if (-not $done) {
    Write-Report "[neoforge] FAIL: server did not reach Done (exited=$($proc.HasExited))"
    Get-Content $latest -Tail 80 -ErrorAction SilentlyContinue | ForEach-Object { Write-Report "  $_" }
    if (-not $proc.HasExited) { & taskkill /PID $proc.Id /T /F | Out-Null }
    exit 2
}
Write-Report ("[neoforge] BOOT OK: " + (Select-String -Path $latest -Pattern 'Done \(').Line)
Start-Sleep -Seconds 3

$fail = 0
try {
    Say 'tandem compat list' (Invoke-Rcon 'tandem compat list')
    Invoke-Rcon 'tandem summon Tester' | Out-Null
    Invoke-Rcon 'gamerule sendCommandFeedback true' | Out-Null
    Invoke-Rcon 'difficulty peaceful' | Out-Null
    Invoke-Rcon 'time set noon' | Out-Null
    Invoke-Rcon 'kill @e[type=minecraft:slime]' | Out-Null
    Invoke-Rcon "forceload add $($BlockX - 2) -1 $($BlockX + 2) 1" | Out-Null
    Invoke-Rcon "tp Tester $BlockX -60 3 180 0" | Out-Null
    Start-Sleep -Seconds 2
    if ($SetupCommand -ne '') {
        Write-Report ("  setup: " + $SetupCommand + " -> " + (Invoke-Rcon $SetupCommand))
    }
    # The first setblock can race the chunk load after a teleport; retry until
    # the server confirms the change.
    $placed = $false
    for ($attempt = 1; $attempt -le 5; $attempt++) {
        $result = Invoke-Rcon $BlockCommand
        Write-Report ("  setup: " + $BlockCommand + " -> " + $result)
        if ($result -match 'Changed the block') { $placed = $true; break }
        Start-Sleep -Seconds 1
        Invoke-Rcon "tp Tester $BlockX -60 3 180 0" | Out-Null
    }
    if (-not $placed) { throw "could not place the test block: $BlockCommand" }
    Start-Sleep -Seconds 2
    Invoke-Rcon "tp Tester $BlockX -60 3 180 0" | Out-Null

    $listen = Select-String -Path $latest -Pattern 'Shared HTTP listening on' | Select -Last 1
    if ($listen -and $listen.Line -match ':(\d+) \(') { $script:McpPort = [int]$Matches[1] }
    Write-Report "[neoforge] MCP HTTP port: $($script:McpPort)"
    $init = Initialize-Mcp
    Write-Report "[neoforge] MCP initialize: $($init.result.serverInfo.name) $($init.result.serverInfo.version)"

    $pos = @{ x = $BlockX; y = -60; z = 0 }
    Write-Report '--- describe ---'
    $snap = Invoke-Tool 'gui_snapshot' @{ pos = $pos; include_controls = $true; max_controls = 256 }
    $env = $snap.content[0].text | ConvertFrom-Json
    $controls = @($env.data.controls)
    Write-Report ("  adapter=" + $env.data.adapter.id + " mod=" + $env.data.adapter.modId + " controls=" + $controls.Count)
    foreach ($ctl in ($controls | Select-Object -First 40)) {
        Write-Report ("    " + $ctl.id + " kind=" + $ctl.kind + " value=" + $ctl.metadata.value)
    }
    $probe = $controls | Where-Object { $_.id -eq $ProbeControl } | Select -First 1
    if (-not $probe) { throw "control $ProbeControl was not described" }

    Write-Report '--- invoke ---'
    $actArgs = @{ pos = $pos; control = $ProbeControl; action = $ProbeAction }
    if ($ProbeValue -ne '') { $actArgs['value'] = $ProbeValue }
    $act = Invoke-Tool 'gui_act' $actArgs
    Write-Report ("  " + $ProbeAction + " " + $ProbeValue + " -> " + $act.content[0].text)
    Start-Sleep -Milliseconds 500
    Invoke-Rcon "tp Tester $BlockX -60 3 180 0" | Out-Null

    if ($Readback -eq 'block') {
        $check = Invoke-Rcon "execute if block $BlockX -60 0 $ReadbackExpectBlock run say BLOCK_READBACK_OK"
        Write-Report ("  readback " + $ReadbackExpectBlock + " -> " + $check)
        if ($check -notmatch 'BLOCK_READBACK_OK') { throw "block readback did not match $ReadbackExpectBlock" }
    } else {
        $snap2 = Invoke-Tool 'gui_snapshot' @{ pos = $pos; include_controls = $true; max_controls = 256 }
        $env2 = $snap2.content[0].text | ConvertFrom-Json
        $after = @($env2.data.controls) | Where-Object { $_.id -eq $ProbeControl } | Select -First 1
        if (-not $after) { throw "control $ProbeControl vanished after invoke" }
        Write-Report ("  readback " + $ProbeControl + "=" + $after.metadata.value)
        if ($ExpectValue -ne '' -and $after.metadata.value -ne $ExpectValue) {
            throw "readback reported '$($after.metadata.value)', expected '$ExpectValue'"
        }
        if ($RestoreValue -ne '') {
            $act2 = Invoke-Tool 'gui_act' @{ pos = $pos; control = $ProbeControl; action = $ProbeAction; value = $RestoreValue }
            Write-Report ("  restore " + $RestoreValue + " -> " + $act2.content[0].text)
        }
    }
} catch {
    $fail = 1
    Write-Report ("[neoforge] FAIL: " + $_.Exception.Message)
    Get-Content $latest -Tail 60 -ErrorAction SilentlyContinue | ForEach-Object { Write-Report "  $_" }
}

try { Invoke-Rcon 'stop' | Out-Null; Write-Report '[neoforge] stop sent' } catch { }
$exitBy = (Get-Date).AddSeconds(120)
while (-not $proc.HasExited -and (Get-Date) -lt $exitBy) { Start-Sleep -Milliseconds 500 }
if (-not $proc.HasExited) { & taskkill /PID $proc.Id /T /F | Out-Null }
Write-Report '[neoforge] server exited'
if ($fail -ne 0) { exit 1 }
exit 0
