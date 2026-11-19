$jar = 'D:\Modding\Neoforge\cortes-combat\versions\1.21.1\build\libs\Cortes-combat-1.7.0-1.21.1.jar'
$tmp = Join-Path $env:TEMP 'opencode\jarguantes'
Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $tmp | Out-Null
Push-Location $tmp
& jar tf $jar | Select-String -Pattern 'GloveItem|GloveCombo|WardenCoreDrops|GloveRecipes|textures/item/(copper|warden)_guantes|textures/item/warden_core'
Pop-Location
Write-Output '--- el item de los guanteletes dentro del jar ---'
& javap -p (Join-Path $tmp 'com\cortes\combat\item\GloveItem.class') 2>$null | Select-String -Pattern 'isEnchantable|getEnchantmentValue|class' | ForEach-Object { $_.Line.Trim() }
Write-Output '--- el motor: el turno de las manos ---'
Push-Location $tmp
& jar xf $jar com/cortes/combat/attack/CombatEngine.class com/cortes/combat/hands/Gloves.class
Pop-Location
& javap -p -c (Join-Path $tmp 'com\cortes\combat\hands\Gloves.class') | Select-String -Pattern 'strikeHand|cooldownHand|isFinisher|onHitLanded' | ForEach-Object { $_.Line.Trim() }
