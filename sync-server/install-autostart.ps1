# Run once on the Windows server, in PowerShell opened "as Administrator":
#   powershell -ExecutionPolicy Bypass -File .\install-autostart.ps1
# It opens the port in the firewall (local network only) and starts the sync server
# automatically whenever Windows starts. Run it again any time; it replaces the old setup.
param([int]$Port = 8787)
$ErrorActionPreference = 'Stop'
$dir = Split-Path -Parent $MyInvocation.MyCommand.Path
$node = (Get-Command node -ErrorAction SilentlyContinue).Source
if (-not $node) { Write-Host 'Node.js is not installed. Get the LTS version from https://nodejs.org, then run this again.' -ForegroundColor Red; exit 1 }

# Firewall: allow the port only from the local network
Get-NetFirewallRule -DisplayName 'Pokedex Binder Sync' -ErrorAction SilentlyContinue | Remove-NetFirewallRule
New-NetFirewallRule -DisplayName 'Pokedex Binder Sync' -Direction Inbound -Protocol TCP -LocalPort $Port `
  -Action Allow -Profile Any -RemoteAddress LocalSubnet | Out-Null

# Background task that starts with Windows and restarts if it crashes
$name = 'Pokedex Binder Sync'
Unregister-ScheduledTask -TaskName $name -Confirm:$false -ErrorAction SilentlyContinue
$action = New-ScheduledTaskAction -Execute $node -Argument "`"$dir\server.js`"" -WorkingDirectory $dir
$trigger = New-ScheduledTaskTrigger -AtStartup
$principal = New-ScheduledTaskPrincipal -UserId 'SYSTEM' -LogonType ServiceAccount -RunLevel Highest
$settings = New-ScheduledTaskSettingsSet -ExecutionTimeLimit ([TimeSpan]::Zero) -RestartCount 999 -RestartInterval (New-TimeSpan -Minutes 1) -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries
Register-ScheduledTask -TaskName $name -Action $action -Trigger $trigger -Principal $principal -Settings $settings | Out-Null
Start-ScheduledTask -TaskName $name
$cfgFile = Join-Path $dir 'config.json'
for ($i = 0; $i -lt 30 -and -not (Test-Path $cfgFile); $i++) { Start-Sleep -Seconds 1 }
if (-not (Test-Path $cfgFile)) {
  Write-Host 'The server did not start. Run "node .\server.js" in this folder to see the error.' -ForegroundColor Red; exit 1
}

$cfg = Get-Content $cfgFile -Raw | ConvertFrom-Json
$ips = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' }).IPAddress
Write-Host ''
Write-Host 'Sync server is running and will start with Windows.' -ForegroundColor Green
Write-Host 'In the app: Settings -> Sync. Server address (use the one for your network):'
$ips | ForEach-Object { Write-Host "   http://$($_):$($cfg.port)" }
Write-Host "Sync key:  $($cfg.token)"
