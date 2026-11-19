$ErrorActionPreference = 'Stop'
$root = 'D:\Modding\Neoforge\cortes-combat'
$tmp = Join-Path $env:TEMP 'opencode\jarcheck'
Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $tmp | Out-Null

$jar121 = Join-Path $root 'versions\1.21.1\build\libs\Cortes-combat-1.6.1-1.21.1.jar'
$jar120 = Join-Path $root 'versions\1.20.1\build\libs\Cortes-combat-1.6.1-1.20.1.jar'

Push-Location $tmp
& jar xf $jar121 com/cortes/combat/net/ModNetworking.class com/cortes/combat/platform/CombatPackets.class
Pop-Location
Write-Output '--- 1.21.1 ModNetworking: llamadas de registro ---'
& javap -p -c (Join-Path $tmp 'com\cortes\combat\net\ModNetworking.class') |
    Select-String -Pattern 'PayloadRegistrar.optional|playToServer|playToClient' |
    ForEach-Object { $_.Line.Trim() }

Write-Output '--- 1.21.1 CombatPackets: hasChannel ---'
& javap -p (Join-Path $tmp 'com\cortes\combat\platform\CombatPackets.class') |
    Select-String -Pattern 'hasChannel' | ForEach-Object { $_.Line.Trim() }

Push-Location $tmp
& jar xf $jar120 com/cortes/combat/platform/CombatPackets.class com/cortes/combat/client/BalanceAsk.class
Pop-Location
Write-Output '--- 1.20.1 CombatPackets: hasChannel ---'
& javap -p (Join-Path $tmp 'com\cortes\combat\platform\CombatPackets.class') |
    Select-String -Pattern 'hasChannel' | ForEach-Object { $_.Line.Trim() }
Write-Output '--- 1.20.1 BalanceAsk: orden de las llamadas ---'
& javap -p -c (Join-Path $tmp 'com\cortes\combat\client\BalanceAsk.class') |
    Select-String -Pattern 'hasChannel|markPending|sendToServer' | ForEach-Object { $_.Line.Trim() }
