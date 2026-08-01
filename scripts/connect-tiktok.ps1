# Connect TikTok helper (Windows PowerShell)
#
# Automates the local setup needed for the TikTok OAuth flow:
#   1. Creates .env from .env.example (with generated secrets) if missing
#   2. Prompts for your TikTok sandbox client key/secret if not set
#   3. Installs cloudflared (via winget) if needed
#   4. Starts an HTTPS tunnel to the backend and updates TIKTOK_REDIRECT_URI
#   5. Prints the exact redirect URI to paste into the TikTok developer portal
#
# Run from the repository root:
#   powershell -ExecutionPolicy Bypass -File scripts\connect-tiktok.ps1

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot '.env'
$envExample = Join-Path $repoRoot '.env.example'

function New-RandomBase64([int]$bytes) {
    $buffer = New-Object byte[] $bytes
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($buffer)
    [Convert]::ToBase64String($buffer)
}

function Set-EnvValue([string]$key, [string]$value) {
    $content = Get-Content $envFile -Raw
    if ($content -match "(?m)^$key=") {
        $content = $content -replace "(?m)^$key=.*$", "$key=$value"
    } else {
        $content = $content.TrimEnd() + "`n$key=$value`n"
    }
    Set-Content -Path $envFile -Value $content -NoNewline
}

function Get-EnvValue([string]$key) {
    if (-not (Test-Path $envFile)) { return '' }
    $line = (Get-Content $envFile) | Where-Object { $_ -match "^$key=" } | Select-Object -First 1
    if ($line) { return $line.Substring($key.Length + 1) } else { return '' }
}

# --- 1. Ensure .env exists with generated secrets -------------------------
if (-not (Test-Path $envFile)) {
    Write-Host 'Creating .env from .env.example with generated secrets...'
    Copy-Item $envExample $envFile
    Set-EnvValue 'POSTGRES_PASSWORD' (New-RandomBase64 18)
    Set-EnvValue 'JWT_SECRET' (New-RandomBase64 48)
}

# --- 2. TikTok credentials ------------------------------------------------
if (-not (Get-EnvValue 'TIKTOK_CLIENT_KEY')) {
    $clientKey = Read-Host 'Paste your TikTok SANDBOX client key'
    Set-EnvValue 'TIKTOK_CLIENT_KEY' $clientKey.Trim()
}
if (-not (Get-EnvValue 'TIKTOK_CLIENT_SECRET')) {
    $clientSecret = Read-Host 'Paste your TikTok SANDBOX client secret'
    Set-EnvValue 'TIKTOK_CLIENT_SECRET' $clientSecret.Trim()
}

# --- 3. Ensure cloudflared is available -----------------------------------
$cloudflared = Get-Command cloudflared -ErrorAction SilentlyContinue
if (-not $cloudflared) {
    Write-Host 'cloudflared not found - installing via winget...'
    winget install --id Cloudflare.cloudflared --accept-source-agreements --accept-package-agreements
    $env:Path = [Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' +
                [Environment]::GetEnvironmentVariable('Path', 'User')
    $cloudflared = Get-Command cloudflared -ErrorAction Stop
}

# --- 4. Start the tunnel and wait for its public URL ----------------------
$log = Join-Path $env:TEMP 'cloudflared-cdash.log'
Remove-Item $log -ErrorAction SilentlyContinue
Write-Host 'Starting HTTPS tunnel to http://localhost:8080 ...'
$tunnel = Start-Process -FilePath $cloudflared.Source `
    -ArgumentList 'tunnel', '--url', 'http://localhost:8080' `
    -RedirectStandardError $log -PassThru -NoNewWindow

$tunnelUrl = $null
for ($i = 0; $i -lt 60; $i++) {
    Start-Sleep -Seconds 1
    if (Test-Path $log) {
        $match = Select-String -Path $log -Pattern 'https://[a-z0-9-]+\.trycloudflare\.com' |
                 Select-Object -First 1
        if ($match) { $tunnelUrl = $match.Matches[0].Value; break }
    }
}
if (-not $tunnelUrl) {
    Stop-Process -Id $tunnel.Id -ErrorAction SilentlyContinue
    throw "Tunnel did not start within 60s - see $log"
}

$redirectUri = "$tunnelUrl/api/v1/tiktok/callback"
Set-EnvValue 'TIKTOK_REDIRECT_URI' $redirectUri

# --- 5. Instructions ------------------------------------------------------
Write-Host ''
Write-Host '================================================================'
Write-Host ' Tunnel is running. Complete these steps:'
Write-Host ''
Write-Host ' 1. Paste this Redirect URI into the TikTok developer portal'
Write-Host '    (Sandbox -> Login Kit settings):'
Write-Host ''
Write-Host "    $redirectUri" -ForegroundColor Cyan
Write-Host ''
Write-Host ' 2. Start (or restart) the app so it picks up the new .env:'
Write-Host '    docker compose up --build'
Write-Host ''
Write-Host ' 3. Open http://localhost:3000 -> Settings -> Connect TikTok'
Write-Host ''
Write-Host ' Keep this window open during the connect flow (Ctrl+C to stop).'
Write-Host '================================================================'

Wait-Process -Id $tunnel.Id
