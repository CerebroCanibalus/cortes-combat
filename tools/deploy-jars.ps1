$ErrorActionPreference = 'Stop'
$root = 'D:\Modding\Neoforge\cortes-combat'

$targets = @(
    @{ dir = Join-Path $env:APPDATA '.minecraft\mods'; jar = Join-Path $root 'versions\1.21.1\build\libs\Cortes-combat-1.7.0-1.21.1.jar' },
    @{ dir = Join-Path $root 'test-server\mods'; jar = Join-Path $root 'versions\1.21.1\build\libs\Cortes-combat-1.7.0-1.21.1.jar' },
    @{ dir = Join-Path $root 'test-server-1.20.1\mods'; jar = Join-Path $root 'versions\1.20.1\build\libs\Cortes-combat-1.7.0-1.20.1-all.jar' }
)

foreach ($t in $targets) {
    if (-not (Test-Path $t.dir)) { New-Item -ItemType Directory -Force $t.dir | Out-Null }
    # SOLO los jars viejos del mod: el resto de los mods, los mundos y las configs no se tocan.
    Get-ChildItem $t.dir -Filter 'Cortes-combat-*.jar' | Remove-Item -Force
    Copy-Item $t.jar $t.dir -Force
    $copied = Join-Path $t.dir (Split-Path $t.jar -Leaf)
    $a = (Get-FileHash $t.jar -Algorithm SHA256).Hash
    $b = (Get-FileHash $copied -Algorithm SHA256).Hash
    Write-Output "$($t.dir)"
    Write-Output "  $((Split-Path $t.jar -Leaf))  build=$a  copiado=$b  iguales=$($a -eq $b)"
}
