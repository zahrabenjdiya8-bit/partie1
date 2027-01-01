# Arrete uniquement les processus lances par start-all.ps1. Ajoutez -Infra pour arreter aussi Keycloak et Kafka.
param([switch]$Infra)
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$pidFile = Join-Path $root 'logs\pids.txt'
if (Test-Path $pidFile) {
    foreach ($id in Get-Content $pidFile) {
        $p = Get-Process -Id $id -ErrorAction SilentlyContinue
        if ($p -and $p.ProcessName -in 'java', 'node') { Stop-Process -Id $id -Force }
    }
    Remove-Item $pidFile
}
if ($Infra) { docker compose stop }
Write-Host 'Services arretes.'
