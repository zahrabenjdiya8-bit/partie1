# Lance l'infrastructure, les microservices et Angular. Exemple : .\scripts\start-all.ps1 -Simulator
param(
    [switch]$Build,       # recompile les services avant de les lancer
    [switch]$Simulator,   # active le simulateur Telegram (demonstration locale sans jeton)
    [switch]$SkipFrontend
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root

if (-not $env:JAVA_HOME) {
    $jbr = Get-ChildItem 'C:\Program Files\JetBrains\IntelliJ IDEA*\jbr' -Directory -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1
    if (-not $jbr) { throw 'Definissez JAVA_HOME sur un JDK 21 ou superieur.' }
    $env:JAVA_HOME = $jbr.FullName
}
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
$services = @(
    @{ Name = 'discovery-service'; Port = 8761 }, @{ Name = 'config-service'; Port = 8889 },
    @{ Name = 'ebank-service'; Port = 8057 }, @{ Name = 'customer-service'; Port = 8056 },
    @{ Name = 'credit-service'; Port = 8058 }, @{ Name = 'data-analytics-service'; Port = 8059 },
    @{ Name = 'statement-service'; Port = 8060 }, @{ Name = 'ai-agent'; Port = 8070 },
    @{ Name = 'gateway-service'; Port = 8888 }
)

function Wait-Http([string]$Url, [string]$Label, [int]$Seconds = 240) {
    $limit = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $limit) {
        try { Invoke-WebRequest $Url -UseBasicParsing -TimeoutSec 3 | Out-Null; Write-Host "  $Label pret"; return } catch { Start-Sleep 2 }
    }
    throw "$Label ne repond pas ($Url). Consultez le dossier logs."
}

$pidFile = Join-Path $root 'logs\pids.txt'
if (Test-Path $pidFile) { throw 'Des services semblent deja lances : executez d''abord .\scripts\stop-all.ps1' }

$missing = $services | Where-Object { -not (Test-Path "$($_.Name)\target\$($_.Name)-0.0.1-SNAPSHOT.jar") }
$frontMissing = -not $SkipFrontend -and -not (Test-Path 'frontend\node_modules\@angular\cli')
if ($Build -or $missing -or $frontMissing) {
    & .\mvnw.cmd -q -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw 'La compilation a echoue.' }
}

# Docker ecrit sa progression sur la sortie d'erreur : ce n'est pas un echec
$ErrorActionPreference = 'Continue'
docker compose up -d
$ErrorActionPreference = 'Stop'
if ($LASTEXITCODE -ne 0) { throw 'Docker Desktop doit etre demarre.' }
Wait-Http 'http://localhost:8180/realms/ebank' 'Keycloak' 180

New-Item -ItemType Directory -Force logs | Out-Null
$env:TELEGRAM_SIMULATOR = "$($Simulator.IsPresent)".ToLower()

function Start-Microservice($s) {
    $p = Start-Process $java -ArgumentList '-Xmx256m', '-XX:+UseSerialGC', '-jar', "$($s.Name)\target\$($s.Name)-0.0.1-SNAPSHOT.jar" `
        -WorkingDirectory $root -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput "logs\$($s.Name).log" -RedirectStandardError "logs\$($s.Name).err.log"
    Add-Content $pidFile $p.Id
}
# L'annuaire et la configuration d'abord, puis le reste par petits groupes
foreach ($group in @(@(0, 1), @(2, 3, 4), @(5, 6), @(7, 8))) {
    $group | ForEach-Object { Start-Microservice $services[$_] }
    $group | ForEach-Object { Wait-Http "http://localhost:$($services[$_].Port)/actuator/health" $services[$_].Name }
}

if (-not $SkipFrontend) {
    $node = Join-Path $root 'frontend\node\node.exe'
    $p = Start-Process $node -ArgumentList 'node_modules\@angular\cli\bin\ng.js', 'serve' -WorkingDirectory "$root\frontend" `
        -WindowStyle Hidden -PassThru -RedirectStandardOutput 'logs\frontend.log' -RedirectStandardError 'logs\frontend.err.log'
    Add-Content $pidFile $p.Id
    Wait-Http 'http://localhost:4200' 'Angular'
}
Write-Host 'E-Bank est disponible sur http://localhost:4200'
