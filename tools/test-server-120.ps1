$ErrorActionPreference = 'Stop'
$root = 'D:\Modding\Neoforge\cortes-combat'
$port = if ($env:CC_TEST_PORT) { $env:CC_TEST_PORT } else { '25566' }
$server = Join-Path $root 'test-server-1.20.1'
$mods = Join-Path $server 'mods'
$jar = Join-Path $root 'versions\1.20.1\build\libs\Cortes-combat-1.7.0-1.20.1-all.jar'

# 1. Solo el jar viejo del mod: los mundos, las configs y los datos del usuario no se tocan.
Get-ChildItem $mods -Filter 'Cortes-combat-*.jar' | Remove-Item -Force
Copy-Item $jar (Join-Path $mods (Split-Path $jar -Leaf)) -Force

$java = Get-ChildItem (Join-Path $env:USERPROFILE '.gradle\jdks') -Directory |
    Where-Object { $_.Name -like 'eclipse_adoptium-17*' } |
    Select-Object -First 1
$javaExe = Join-Path $java.FullName 'bin\java.exe'
Write-Output "java: $javaExe"

# 2. Borrar el log viejo para no leer el de la corrida anterior.
$log = Join-Path $server 'logs\latest.log'
if (Test-Path $log) { Remove-Item $log -Force }

# 3. Arrancar. El marcador de fin es la linea "Done".
Push-Location $server
$p = Start-Process -FilePath $javaExe -ArgumentList '@user_jvm_args.txt', '@libraries/net/minecraftforge/forge/1.20.1-47.4.28/win_args.txt', 'nogui', '--port', $port -PassThru -RedirectStandardOutput 'logs\stdout.log' -RedirectStandardError 'logs\stderr.log'
Pop-Location

$deadline = (Get-Date).AddSeconds(180)
$done = $false
while ((Get-Date) -lt $deadline) {
    if (Test-Path $log) {
        $text = Get-Content -Raw $log
        if ($text -match 'Done \(') { $done = $true; break }
        if ($text -match 'Failed to start the server') { break }
    }
    Start-Sleep -Seconds 2
}
Start-Sleep -Seconds 3

# 4. Matar SOLO este proceso (nunca killall java).
if (-not $p.HasExited) {
    Stop-Process -Id $p.Id -Force -ErrorAction SilentlyContinue
}

$text = Get-Content -Raw $log
$doneLine = ([regex]::Matches($text, 'Done \([^\)]*\)') | Select-Object -Last 1).Value
$caused = ([regex]::Matches($text, 'Caused by:')).Count
$errors = ([regex]::Matches($text, '(?m)^\[.*?ERROR\]')).Count
Write-Output "done: $doneLine"
Write-Output "Caused by: $caused"
Write-Output "ERROR en el log: $errors"
Write-Output '--- las ultimas lineas ---'
Get-Content $log -Tail 15
if (-not $done) {
    Write-Output '--- stderr ---'
    Get-Content (Join-Path $server 'logs\stderr.log') -Tail 40 -ErrorAction SilentlyContinue
    exit 1
}
