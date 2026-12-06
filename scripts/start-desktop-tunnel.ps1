param(
    [string]$MachineName = 'podman-machine-default',
    [string]$ConfigPath = (Join-Path $env:USERPROFILE '.cloudflared\multumescu.yml'),
    [string]$ClientPath = (Join-Path $env:LOCALAPPDATA 'Multumescu\tools\cloudflared.exe'),
    [string]$PodmanPath = (Join-Path $env:LOCALAPPDATA 'Programs\Podman\podman.exe'),
    [string]$LogPath = (Join-Path $env:LOCALAPPDATA 'Multumescu\deployment\cloudflared.log')
)

$ErrorActionPreference = 'Stop'
foreach ($path in @($ConfigPath, $ClientPath, $PodmanPath)) {
    if (-not (Test-Path -LiteralPath $path)) {
        throw "Required desktop tunnel file is missing: $path"
    }
}

$state = & $PodmanPath machine inspect $MachineName --format '{{.State}}'
if ($LASTEXITCODE -ne 0) { throw 'Could not inspect the Podman machine.' }
if (($state -join '').Trim() -ne 'running') {
    & $PodmanPath machine start $MachineName
    if ($LASTEXITCODE -ne 0) { throw 'Could not start the Podman machine.' }
}

# Explicit starts cover this standalone deployment even if restart integration fails.
foreach ($container in @('multumescu-postgres', 'multumescu-chat-local')) {
    & $PodmanPath start $container
    if ($LASTEXITCODE -ne 0) { throw "Could not start $container." }
}

$ready = $false
for ($attempt = 0; $attempt -lt 30; $attempt++) {
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:18082/' -TimeoutSec 5
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    } catch {
        Start-Sleep -Seconds 2
    }
}
if (-not $ready) { throw 'The local application did not become ready.' }

$existing = Get-CimInstance Win32_Process -Filter "Name = 'cloudflared.exe'" |
    Where-Object { $_.CommandLine -and $_.CommandLine.Contains($ConfigPath) }
if ($existing) {
    Write-Output 'The named tunnel connector is already running.'
    exit 0
}

New-Item -ItemType Directory -Force -Path (Split-Path -Parent $LogPath) | Out-Null
# Bound the previous log on each connector start.
if ((Test-Path -LiteralPath $LogPath) -and (Get-Item -LiteralPath $LogPath).Length -gt 10MB) {
    Move-Item -LiteralPath $LogPath -Destination ($LogPath + '.previous') -Force
}
& $ClientPath tunnel --config $ConfigPath --loglevel info --logfile $LogPath run
exit $LASTEXITCODE
