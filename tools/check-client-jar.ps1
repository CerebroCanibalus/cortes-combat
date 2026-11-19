$client = Join-Path $env:APPDATA '.minecraft\mods\Cortes-combat-1.6.1-1.21.1.jar'
Write-Output '--- payloads en el jar del CLIENTE ---'
& jar tf $client | Select-String -Pattern 'com/cortes/combat/net/(Balance|Offhand|ServerSettings)'
Write-Output '--- SHA-256 ---'
(Get-FileHash $client -Algorithm SHA256).Hash
$new = 'D:\Modding\Neoforge\cortes-combat\versions\1.21.1\build\libs\Cortes-combat-1.6.1-1.21.1.jar'
Write-Output '--- SHA-256 del jar NUEVO ---'
(Get-FileHash $new -Algorithm SHA256).Hash
