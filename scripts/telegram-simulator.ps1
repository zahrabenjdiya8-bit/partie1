# Conversation avec le chatbot sans jeton Telegram. Necessite start-all.ps1 -Simulator.
param([string]$User = 'mohamed', [string]$Password = 'demo', [string]$ChatId = '1001')
[Console]::OutputEncoding = [Text.Encoding]::UTF8
function Get-Token {
    (Invoke-RestMethod -Method Post 'http://localhost:8180/realms/ebank/protocol/openid-connect/token' -Body @{
        grant_type = 'password'; client_id = 'ebank-cli'; username = $User; password = $Password }).access_token
}
Write-Host "Chat simule $ChatId. Tapez /start, ou 'exit' pour quitter."
while ($true) {
    $text = Read-Host 'Vous'
    if ($text -eq 'exit') { break }
    if (-not $text) { continue }
    $body = [Text.Encoding]::UTF8.GetBytes((@{ chatId = $ChatId; text = $text } | ConvertTo-Json))
    $r = Invoke-WebRequest -UseBasicParsing -Method Post 'http://localhost:8070/telegram-simulator' -Body $body `
        -ContentType 'application/json' -Headers @{ Authorization = "Bearer $(Get-Token)" }
    $reply = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json
    Write-Host "Bot : $($reply.text)" -ForegroundColor Cyan
    if ($reply.buttons) { Write-Host "      [$($reply.buttons -join '] [')]" -ForegroundColor DarkCyan }
}
