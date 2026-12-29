# Smoke test: enter a world in BOTH legs and report whether the client survives it.
#
#   1.20.1 (Forge 47.x) runs WITH the test modpack: the 24 jars of the pack (gitignored, in
#          mods-download\test-pack-1.20.1) plus the freshly built Cortes-combat-*-1.20.1-all.jar,
#          in a standalone Forge client (the real user setup: Connector, Opposing Force, etc.).
#          The dev runClient cannot host this pack: OctoLib jar-jars snakeyaml 2.2 while the dev
#          classpath already exposes snakeyaml 2.3 as a module, and ModLauncher dies with
#          "Module connectorextras reads more than one module named org.yaml.snakeyaml".
#   1.21.1 (NeoForge 21.1.x) runs WITHOUT the modpack: the gradle dev client of that leg
#          (`gradlew :1.21.1:runClient -Pquickplay`), just the mod (+ whatever is in its run\mods).
#
# Both game directories get: music off, render distance 2, simulation distance 3. The client is
# started with Quick Play straight into the save "New World" (no title screen, no clicks), the
# script waits until the log says a player joined the integrated server, lets it settle a few
# seconds, stops ONLY the process it launched (never killall java), and checks:
#   - the world actually loaded;
#   - no crash report / hs_err file appeared;
#   - latest.log has no FATAL / Mixin critical injection failure.
# Exit code 1 if either leg fails. Logs are copied to build\smoke-world\<ver>-latest.log.
#
# Requirements:
#   - A Forge client installation in %APPDATA%\.minecraft (versions\1.20.1, versions\1.20.1-forge-47.4.28
#     and their libraries; override with -MinecraftDir / -ForgeVersion).
#   - mods-download\test-pack-1.20.1 with the pack's jars (they are not committed).
#   - The save "New World" in versions\1.20.1\runs-1.20.1\client\saves (copied per run) and in
#     versions\1.21.1\run\saves.
#
# Usage:
#   .\test-world.ps1                 # both legs
#   .\test-world.ps1 -Versions 1.20.1
#   .\test-world.ps1 -SettleSeconds 15 -TimeoutSeconds 420
#   .\test-world.ps1 -Versions 1.20.1 -KeepOpen -RenderDistance 6   # manual demo, client stays up

param(
    [ValidateSet('1.20.1', '1.21.1')]
    [string[]]$Versions = @('1.20.1', '1.21.1'),
    [string]$World = 'New World',
    [string]$PackModsDir = 'mods-download\test-pack-1.20.1',
    [string]$PackZip = 'test modpack.zip',
    [string]$MinecraftDir = (Join-Path $env:APPDATA '.minecraft'),
    [string]$ForgeVersion = '1.20.1-forge-47.4.28',
    [string]$Java17 = '',
    [int]$SettleSeconds = 8,
    [int]$TimeoutSeconds = 420,
    # Manual demo: once the world is in, leave the client running (and its window up) instead of
    # stopping it. -RenderDistance raises the view distance for that (2 is the smoke-test value).
    [switch]$KeepOpen,
    [int]$RenderDistance = 2
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$logDir = Join-Path $root 'build\smoke-world'
New-Item -ItemType Directory -Force $logDir | Out-Null

$crashPatterns = @(
    'Preparing crash report',
    'Mixin apply failed',
    'Critical injection failure',
    'MixinTransformerError',
    'InjectionError'
)

function Resolve-Java17 {
    if ($Java17 -and (Test-Path $Java17)) { return $Java17 }
    $gradleJdk = Join-Path $env:USERPROFILE '.gradle\jdks\eclipse_adoptium-17-amd64-windows.2\bin\java.exe'
    if (Test-Path $gradleJdk) { return $gradleJdk }
    throw "Java 17 not found (looked at $gradleJdk). Pass -Java17 <path to java.exe>."
}

# Quick Play stops on the "Worlds using Experimental Settings are not supported" screen when the
# save's level.dat has not confirmed the warning yet (PrimaryLevelData#hasConfirmedExperimentalWarning
# is false). The dev save (New World) is flagged experimental in the pack's eyes, so the client sat
# on that screen instead of entering the world. Patch the one TAG_Byte
# `confirmedExperimentalSettings` from 0 to 1 -- that is exactly what the "Proceed" button writes.
function Set-ConfirmedExperimental([string]$levelDat) {
    if (-not (Test-Path $levelDat)) { return $false }
    $raw = [System.IO.File]::ReadAllBytes($levelDat)
    $in = New-Object System.IO.MemoryStream(, $raw)
    $gz = New-Object System.IO.Compression.GZipStream($in, [System.IO.Compression.CompressionMode]::Decompress)
    $out = New-Object System.IO.MemoryStream
    $gz.CopyTo($out)
    $gz.Close(); $in.Close()
    $bytes = $out.ToArray()
    $name = [System.Text.Encoding]::ASCII.GetBytes('confirmedExperimentalSettings')
    $pattern = @([byte]1, [byte]0, [byte]$name.Length) + $name
    $notFound = $true
    for ($i = 0; $i -le $bytes.Length - $pattern.Length - 1; $i++) {
        $match = $true
        for ($j = 0; $j -lt $pattern.Length; $j++) {
            if ($bytes[$i + $j] -ne $pattern[$j]) { $match = $false; break }
        }
        if ($match) {
            $valueAt = $i + $pattern.Length
            if ($bytes[$valueAt] -eq 0) {
                $bytes[$valueAt] = 1
                $notFound = $false
            } elseif ($bytes[$valueAt] -eq 1) {
                return $true
            }
        }
    }
    if ($notFound) { return $true }  # nothing to patch
    $mem = New-Object System.IO.MemoryStream
    $gzipOut = New-Object System.IO.Compression.GZipStream($mem, [System.IO.Compression.CompressionMode]::Compress)
    $gzipOut.Write($bytes, 0, $bytes.Length)
    $gzipOut.Close()
    [System.IO.File]::WriteAllBytes($levelDat, $mem.ToArray())
    return $true
}

# Reads a log that the game has open (FileShare.ReadWrite), never locking it.
function Read-TextShared([string]$path) {
    if (-not (Test-Path $path)) { return '' }
    try {
        $fs = [System.IO.File]::Open($path, [System.IO.FileMode]::Open,
            [System.IO.FileAccess]::Read, [System.IO.FileShare]::ReadWrite)
        try {
            $sr = New-Object System.IO.StreamReader($fs)
            return $sr.ReadToEnd()
        } finally {
            $fs.Close()
        }
    } catch {
        return ''
    }
}

function Set-SmokeOptions([string]$runDir, [int]$renderDistance = 2) {
    $path = Join-Path $runDir 'options.txt'
    $lines = @()
    if (Test-Path $path) {
        $lines = [System.IO.File]::ReadAllLines($path)
    }
    $wanted = [ordered]@{
        'renderDistance'       = "$renderDistance"
        'simulationDistance'   = "$([Math]::Max(3, $renderDistance))"
        'soundCategory_music'  = '0.0'
    }
    $seen = @{}
    for ($i = 0; $i -lt $lines.Count; $i++) {
        foreach ($key in $wanted.Keys) {
            if ($lines[$i] -like "$key*:*") {
                $lines[$i] = "$key`:$($wanted[$key])"
                $seen[$key] = $true
            }
        }
    }
    foreach ($key in $wanted.Keys) {
        if (-not $seen.ContainsKey($key)) {
            $lines = @($lines) + "$key`:$($wanted[$key])"
        }
    }
    [System.IO.File]::WriteAllLines($path, $lines, (New-Object System.Text.ASCIIEncoding))
}

function Get-NewCrashFiles([string]$gameDir, $beforeCrashes, $beforeHsErr) {
    $newCrashes = @()
    $crashDir = Join-Path $gameDir 'crash-reports'
    if (Test-Path $crashDir) {
        $newCrashes = @(Get-ChildItem $crashDir -File |
            Where-Object { -not $beforeCrashes.ContainsKey($_.Name) } |
            ForEach-Object { $_.Name })
    }
    $newHsErr = @(Get-ChildItem $gameDir -Filter 'hs_err_pid*.log' -ErrorAction SilentlyContinue |
        Where-Object { -not $beforeHsErr.ContainsKey($_.Name) } |
        ForEach-Object { $_.Name })
    return @($newCrashes + $newHsErr)
}

function Snapshot-CrashFiles([string]$gameDir) {
    $crashDir = Join-Path $gameDir 'crash-reports'
    $map = @{}
    if (Test-Path $crashDir) {
        Get-ChildItem $crashDir -File | ForEach-Object { $map[$_.Name] = $true }
    }
    $hs = @{}
    Get-ChildItem $gameDir -Filter 'hs_err_pid*.log' -ErrorAction SilentlyContinue |
        ForEach-Object { $hs[$_.Name] = $true }
    return @{ Crashes = $map; HsErr = $hs }
}

# Polls latest.log until "joined the game" (or a crash marker / process exit / timeout).
# A stale log (identical to $preText) is ignored. Returns @{ Entered; Crashed; Reason }.
function Wait-ForWorld([string]$clientLog, [string]$preText, $proc, [int]$timeoutSeconds) {
    $entered = $false
    $crashed = $false
    $reason = ''
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 1
        $text = Read-TextShared $clientLog
        if ($text -and $text -ne $preText) {
            foreach ($pattern in $crashPatterns) {
                if ($text -match [regex]::Escape($pattern)) {
                    $crashed = $true
                    $reason = $pattern
                }
            }
            if ($text -match '(?m)\bjoined the game\b') {
                $entered = $true
                break
            }
        }
        if ($crashed) { break }
        if ($proc.HasExited) { break }
    }
    return @{ Entered = $entered; Crashed = $crashed; Reason = $reason }
}

function Test-SettledLog([string]$clientLog, [string]$preText) {
    $text = Read-TextShared $clientLog
    if (-not $text -or $text -eq $preText) { return '' }
    foreach ($pattern in $crashPatterns) {
        if ($text -match [regex]::Escape($pattern)) { return $pattern }
    }
    return ''
}

function Resolve-RepoPath([string]$p) {
    if ([System.IO.Path]::IsPathRooted($p)) { return $p }
    return (Join-Path $root $p)
}

# =====================================================================================
# 1.21.1 -- dev client via gradle, WITHOUT the modpack
# =====================================================================================
function Test-Leg121 {
    Write-Host ""
    Write-Host "=== 1.21.1 (dev client, no modpack) ===" -ForegroundColor Cyan
    $runDir = Join-Path $root 'versions\1.21.1\run'
    if (-not (Test-Path $runDir)) {
        Write-Host "  run dir missing: $runDir" -ForegroundColor Red
        return @{ Version = '1.21.1'; Verdict = 'FAIL'; Reason = 'run dir missing' }
    }
    $save = Join-Path $runDir (Join-Path 'saves' (Join-Path $World 'level.dat'))
    if (-not (Test-Path $save)) {
        Write-Host "  world missing: $save" -ForegroundColor Red
        return @{ Version = '1.21.1'; Verdict = 'FAIL'; Reason = 'world missing' }
    }

    # Leftover dev client from an aborted run: java whose command line mentions the repo path
    # (ModDevGradle puts -Dfml.modFolders=...cortes-combat\versions\1.21.1\... there). Never the
    # Gradle daemon or wrapper, and never another project's client.
    $isOurs = {
        param($p)
        $p.CommandLine -and
        $p.CommandLine.IndexOf($root, [System.StringComparison]::OrdinalIgnoreCase) -ge 0 -and
        $p.CommandLine -notmatch 'GradleDaemon|gradle-daemon|gradle-wrapper'
    }
    foreach ($c in @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" | Where-Object { & $isOurs $_ })) {
        try { Stop-Process -Id $c.ProcessId -Force -ErrorAction SilentlyContinue } catch { }
    }

    Set-SmokeOptions $runDir $RenderDistance
    $clientLog = Join-Path $runDir 'logs\latest.log'
    $preText = Read-TextShared $clientLog
    $snap = Snapshot-CrashFiles $runDir

    $gradleOut = Join-Path $logDir '1.21.1-gradle.out.log'
    $gradleErr = Join-Path $logDir '1.21.1-gradle.err.log'
    if (Test-Path $gradleOut) { Remove-Item $gradleOut -Force }
    if (Test-Path $gradleErr) { Remove-Item $gradleErr -Force }
    Write-Host "  options: music=0 renderDistance=$RenderDistance simulationDistance=$([Math]::Max(3, $RenderDistance))"
    Write-Host "  launching gradlew :1.21.1:runClient -Pquickplay"
    $launchAt = Get-Date
    $proc = Start-Process -FilePath (Join-Path $root 'gradlew.bat') `
        -ArgumentList @(':1.21.1:runClient', '-Pquickplay', '--console=plain') `
        -WorkingDirectory $root -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput $gradleOut -RedirectStandardError $gradleErr

    $wait = Wait-ForWorld $clientLog $preText $proc $TimeoutSeconds
    $entered = $wait.Entered
    $crashed = $wait.Crashed
    $reason = $wait.Reason

    if ($entered -and -not $crashed -and $KeepOpen) {
        Write-Host "  [OK] 1.21.1 entered '$World'; client left running" -ForegroundColor Green
        return @{ Version = '1.21.1'; Verdict = 'OK'; Reason = 'left running' }
    }
    if ($entered -and -not $crashed) {
        Write-Host "  world loaded; settling $SettleSeconds s..." -ForegroundColor DarkGray
        Start-Sleep -Seconds $SettleSeconds
        $late = Test-SettledLog $clientLog $preText
        if ($late) { $crashed = $true; $reason = $late }
        # Stop only the client JVM this run spawned.
        $clients = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
            Where-Object { (& $isOurs $_) -and $_.CreationDate -ge $launchAt.AddSeconds(-5) })
        foreach ($c in $clients) {
            try { Stop-Process -Id $c.ProcessId -Force -ErrorAction SilentlyContinue } catch { }
        }
        if ($clients.Count -gt 0) {
            Start-Sleep -Seconds 2
            $left = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
                Where-Object { (& $isOurs $_) -and $_.CreationDate -ge $launchAt.AddSeconds(-5) })
            foreach ($c in $left) {
                try { Stop-Process -Id $c.ProcessId -Force -ErrorAction SilentlyContinue } catch { }
            }
        }
        Write-Host "  stopped dev client JVM(s): $($clients.Count)"
    } else {
        foreach ($c in @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
                Where-Object { (& $isOurs $_) -and $_.CreationDate -ge $launchAt.AddSeconds(-5) })) {
            try { Stop-Process -Id $c.ProcessId -Force -ErrorAction SilentlyContinue } catch { }
        }
    }

    if (-not $proc.HasExited) {
        [void]$proc.WaitForExit(20000)
        if (-not $proc.HasExited) {
            & taskkill.exe /PID $proc.Id /T /F 2>$null | Out-Null
        }
    }

    $newFiles = Get-NewCrashFiles $runDir $snap.Crashes $snap.HsErr
    $savedLog = Join-Path $logDir '1.21.1-latest.log'
    if (Test-Path $clientLog) { Copy-Item $clientLog $savedLog -Force }

    $verdict = 'OK'
    if (-not $entered) {
        $verdict = 'FAIL'
        if (-not $reason) { $reason = "world never loaded in $TimeoutSeconds s" }
    } elseif ($crashed) {
        $verdict = 'FAIL'
    } elseif ($newFiles.Count -gt 0) {
        $verdict = 'FAIL'
        $reason = "new crash files: $($newFiles -join ', ')"
    }
    if ($verdict -eq 'OK') {
        Write-Host "  [OK] 1.21.1 entered '$World' and survived $SettleSeconds s" -ForegroundColor Green
        Write-Host "  log: $savedLog" -ForegroundColor DarkGray
    } else {
        Write-Host "  [FAIL] 1.21.1 : $reason" -ForegroundColor Red
        Write-Host "  log: $savedLog" -ForegroundColor DarkGray
        if (Test-Path $savedLog) {
            Get-Content $savedLog | Select-Object -Last 12 | ForEach-Object {
                Write-Host "    $_" -ForegroundColor DarkGray
            }
        }
        if (Test-Path $gradleErr) {
            $ge = Get-Content $gradleErr -ErrorAction SilentlyContinue
            if ($ge) { $ge | Select-Object -Last 8 | ForEach-Object { Write-Host "    $_" -ForegroundColor DarkGray } }
        }
    }
    return @{ Version = '1.21.1'; Verdict = $verdict; Reason = $reason }
}

# =====================================================================================
# 1.20.1 -- standalone Forge client WITH the test modpack (the real user setup)
# =====================================================================================
function Get-MavenRelative([string]$name) {
    $parts = $name -split ':'
    $group = $parts[0].Replace('.', '\')
    $artifact = $parts[1]
    $version = $parts[2]
    $classifier = if ($parts.Count -ge 4) { '-' + $parts[3] } else { '' }
    return "$group\$artifact\$version\$artifact-$version$classifier.jar"
}

function Test-Rules($rules) {
    if (-not $rules) { return $true }
    $allowed = $false
    foreach ($r in $rules) {
        $match = $true
        if ($r.os) {
            if ($r.os.name -and $r.os.name -ne 'windows') { $match = $false }
            if ($r.os.arch -and $r.os.arch -notmatch 'x86_64|amd64') { $match = $false }
            if ($r.os.version -and $r.os.version -notmatch '10\.') { $match = $false }
        }
        if ($r.features) { $match = $false }
        if ($match) { $allowed = ($r.action -eq 'allow') }
    }
    return $allowed
}

function Expand-GameArgs($list, $subs) {
    $out = @()
    foreach ($a in $list) {
        if ($a -is [string]) {
            $s = $a
            foreach ($k in $subs.Keys) { $s = $s.Replace($k, $subs[$k]) }
            $out += $s
        } elseif (Test-Rules $a.rules) {
            foreach ($v in @($a.value)) {
                $s = $v
                foreach ($k in $subs.Keys) { $s = $s.Replace($k, $subs[$k]) }
                $out += $s
            }
        }
    }
    return $out
}

function Test-Leg120 {
    Write-Host ""
    Write-Host "=== 1.20.1 (standalone Forge, WITH the test modpack) ===" -ForegroundColor Cyan
    $gameDir = Join-Path $logDir '1.20.1-game'
    $modsDir = Join-Path $gameDir 'mods'
    $natives = Join-Path $gameDir 'natives'
    $runClientDir = Join-Path $root 'versions\1.20.1\runs-1.20.1\client'
    $saveSrc = Join-Path $runClientDir (Join-Path 'saves' $World)
    $saveDst = Join-Path $gameDir (Join-Path 'saves' $World)

    if (-not (Test-Path (Join-Path $saveSrc 'level.dat'))) {
        Write-Host "  world missing: $saveSrc\level.dat" -ForegroundColor Red
        return @{ Version = '1.20.1'; Verdict = 'FAIL'; Reason = 'world missing' }
    }
    $packDir = Resolve-RepoPath $PackModsDir
    $packJars = @(if (Test-Path $packDir) { Get-ChildItem $packDir -Filter '*.jar' -File | Where-Object { $_.Name -notmatch '^cortescombat-' } })
    if ($packJars.Count -eq 0) {
        Write-Host "  modpack jars missing in $packDir (gitignored; see test modpack.zip manifest)" -ForegroundColor Red
        return @{ Version = '1.20.1'; Verdict = 'FAIL'; Reason = 'modpack jars missing' }
    }
    $forgeJsonPath = Join-Path $MinecraftDir "versions\$ForgeVersion\$ForgeVersion.json"
    $vanillaJsonPath = Join-Path $MinecraftDir 'versions\1.20.1\1.20.1.json'
    if (-not (Test-Path $forgeJsonPath) -or -not (Test-Path $vanillaJsonPath)) {
        Write-Host "  Forge client $ForgeVersion not installed in $MinecraftDir" -ForegroundColor Red
        return @{ Version = '1.20.1'; Verdict = 'FAIL'; Reason = 'Forge client not installed' }
    }
    $java = Resolve-Java17

    # Fresh game dir (mods, config, world) but keep the world's player data optional: start clean
    # from the prepared save every run so the state does not drift.
    if (Test-Path $gameDir) { Remove-Item $gameDir -Recurse -Force }
    New-Item -ItemType Directory -Force $modsDir, $natives, (Split-Path $saveDst) | Out-Null
    Copy-Item $saveSrc $saveDst -Recurse -Force
    [void](Set-ConfirmedExperimental (Join-Path $saveDst 'level.dat'))

    # Mods: the pack's 24 jars + the freshly built -all jar of this repo (the artifact a user gets).
    foreach ($j in $packJars) { Copy-Item $j.FullName (Join-Path $modsDir $j.Name) -Force }
    Write-Host "  building 1.20.1 jar..."
    & (Join-Path $root 'gradlew.bat') ':1.20.1:build' '--no-configuration-cache' '--console=plain' |
        Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "  gradle :1.20.1:build failed" -ForegroundColor Red
        return @{ Version = '1.20.1'; Verdict = 'FAIL'; Reason = 'build failed' }
    }
    $builtJar = Get-ChildItem (Join-Path $root 'versions\1.20.1\build\libs') -Filter 'Cortes-combat-*-all.jar' |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $builtJar) {
        Write-Host "  no -all jar in versions\1.20.1\build\libs" -ForegroundColor Red
        return @{ Version = '1.20.1'; Verdict = 'FAIL'; Reason = 'jar missing' }
    }
    Copy-Item $builtJar.FullName (Join-Path $modsDir 'cortescombat-1.20.1.jar') -Force
    Write-Host "  mods: $($packJars.Count) pack jars + $($builtJar.Name)"

    # Pack overrides (config + resourcepacks) straight from the .zip, when present.
    $zipPath = Resolve-RepoPath $PackZip
    if (Test-Path $zipPath) {
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $zip = [System.IO.Compression.ZipFile]::OpenRead($zipPath)
        try {
            foreach ($entry in $zip.Entries) {
                if ($entry.FullName -match '^overrides/(config|resourcepacks)/(.+)$' -and -not $entry.FullName.EndsWith('/')) {
                    $rel = $Matches[1] + '\' + $Matches[2]
                    $dest = Join-Path $gameDir $rel
                    New-Item -ItemType Directory -Force (Split-Path $dest) | Out-Null
                    [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $dest, $true)
                }
            }
        } finally { $zip.Dispose() }
    } else {
        Write-Host "  $PackZip not found: running without the pack config overrides" -ForegroundColor Yellow
    }

    Set-SmokeOptions $gameDir $RenderDistance

    # Classpath + natives, read from the installed version JSONs (same as a launcher does).
    $forgeJson = Get-Content $forgeJsonPath -Raw | ConvertFrom-Json
    $vanillaJson = Get-Content $vanillaJsonPath -Raw | ConvertFrom-Json
    $libRoot = Join-Path $MinecraftDir 'libraries'
    $cp = @()
    foreach ($lib in ($vanillaJson.libraries + $forgeJson.libraries)) {
        if (-not (Test-Rules $lib.rules)) { continue }
        $full = Join-Path $libRoot (Get-MavenRelative $lib.name)
        if (Test-Path $full) {
            $cp += $full
            if ($full -match '-natives-windows\.jar$') {
                $z = [System.IO.Compression.ZipFile]::OpenRead($full)
                try {
                    foreach ($e in $z.Entries) {
                        $leaf = [System.IO.Path]::GetFileName($e.FullName)
                        if ($leaf -match '\.dll$') {
                            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, (Join-Path $natives $leaf), $true)
                        }
                    }
                } finally { $z.Dispose() }
            }
        }
    }
    $cp += Join-Path $MinecraftDir 'versions\1.20.1\1.20.1.jar'
    $cp += Join-Path $MinecraftDir "versions\$ForgeVersion\$ForgeVersion.jar"

    $subs = @{
        '${version_name}'      = $ForgeVersion
        '${game_directory}'    = $gameDir
        '${assets_root}'       = (Join-Path $MinecraftDir 'assets')
        '${assets_index_name}' = '5'
        '${auth_player_name}'  = 'Dev'
        '${auth_uuid}'         = '00000000000040008000000000000000'
        '${auth_access_token}' = '0'
        '${clientid}'          = '0'
        '${auth_xuid}'         = '0'
        '${user_type}'         = 'legacy'
        '${version_type}'      = 'release'
        '${launcher_name}'     = 'test-world'
        '${launcher_version}'  = '1'
        '${natives_directory}' = $natives
        '${classpath}'         = ($cp -join ';')
        '${library_directory}' = $libRoot
        '${classpath_separator}' = ';'
    }
    $jvmArgs = @('-Xmx4096m', '-Xms256m')
    $jvmArgs += Expand-GameArgs $vanillaJson.arguments.jvm $subs
    $jvmArgs += Expand-GameArgs $forgeJson.arguments.jvm $subs
    $gameArgs = Expand-GameArgs $forgeJson.arguments.game $subs
    $gameArgs += Expand-GameArgs $vanillaJson.arguments.game $subs
    $gameArgs += @('--quickPlaySingleplayer', $World)

    $outFile = Join-Path $logDir '1.20.1-stdout.log'
    $errFile = Join-Path $logDir '1.20.1-stderr.log'
    if (Test-Path $outFile) { Remove-Item $outFile -Force }
    if (Test-Path $errFile) { Remove-Item $errFile -Force }

    Write-Host "  options: music=0 renderDistance=$RenderDistance simulationDistance=$([Math]::Max(3, $RenderDistance))"
    Write-Host "  launching Forge $ForgeVersion client, quick play '$World'"
    # Start-Process joins the array with spaces and does NOT quote: "New World" would reach the
    # game as two arguments and quick play would look for a world called "New". Quote any argument
    # that has whitespace.
    $allArgs = @()
    foreach ($a in ($jvmArgs + @($forgeJson.mainClass) + $gameArgs)) {
        if ($a -match '\s' -and -not ($a.StartsWith('"') -and $a.EndsWith('"'))) {
            $allArgs += '"' + $a + '"'
        } else {
            $allArgs += $a
        }
    }
    $proc = Start-Process -FilePath $java `
        -ArgumentList ($allArgs -join ' ') `
        -WorkingDirectory $gameDir -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput $outFile -RedirectStandardError $errFile

    $snap = Snapshot-CrashFiles $gameDir
    $clientLog = Join-Path $gameDir 'logs\latest.log'
    $wait = Wait-ForWorld $clientLog '' $proc $TimeoutSeconds
    $entered = $wait.Entered
    $crashed = $wait.Crashed
    $reason = $wait.Reason

    if ($entered -and -not $crashed -and $KeepOpen) {
        Write-Host "  [OK] 1.20.1 (modpack) entered '$World'; client left running (pid $($proc.Id))" -ForegroundColor Green
        Write-Host "  game dir: $gameDir" -ForegroundColor DarkGray
        return @{ Version = '1.20.1'; Verdict = 'OK'; Reason = "left running, pid $($proc.Id)" }
    }
    if ($entered -and -not $crashed) {
        Write-Host "  world loaded; settling $SettleSeconds s..." -ForegroundColor DarkGray
        Start-Sleep -Seconds $SettleSeconds
        $late = Test-SettledLog $clientLog ''
        if ($late) { $crashed = $true; $reason = $late }
        if (-not $proc.HasExited) {
            # Exact process: the one Start-Process returned.
            try { Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue } catch { }
            $null = $proc.WaitForExit(15000)
            Write-Host "  stopped client JVM (pid $($proc.Id))"
        } else {
            Write-Host "  client JVM had already exited (exit code $($proc.ExitCode))"
        }
    } else {
        if (-not $proc.HasExited) {
            # Hung (not exited, not crashed): a thread dump says where, and is the difference
            # between "slow" and "deadlock". jstack ships with the same JDK as java.exe.
            $jstack = Join-Path (Split-Path $java -Parent) 'jstack.exe'
            $dumpFile = Join-Path $logDir '1.20.1-threads.txt'
            if (Test-Path $dumpFile) { Remove-Item $dumpFile -Force }
            if (Test-Path $jstack) {
                & $jstack $proc.Id 2>&1 | Set-Content $dumpFile -Encoding UTF8
                Write-Host "  thread dump: $dumpFile" -ForegroundColor DarkGray
            }
            try { Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue } catch { }
        }
    }

    $newFiles = Get-NewCrashFiles $gameDir $snap.Crashes $snap.HsErr
    $savedLog = Join-Path $logDir '1.20.1-latest.log'
    if (Test-Path $clientLog) { Copy-Item $clientLog $savedLog -Force }

    $verdict = 'OK'
    if (-not $entered) {
        $verdict = 'FAIL'
        $exitCode = if ($proc.HasExited) { $proc.ExitCode } else { 'hung' }
        if (-not $reason) { $reason = "world never loaded in $TimeoutSeconds s (exit $exitCode)" }
    } elseif ($crashed) {
        $verdict = 'FAIL'
    } elseif ($newFiles.Count -gt 0) {
        $verdict = 'FAIL'
        $reason = "new crash files: $($newFiles -join ', ')"
    }
    if ($verdict -eq 'OK') {
        Write-Host "  [OK] 1.20.1 (modpack) entered '$World' and survived $SettleSeconds s" -ForegroundColor Green
        Write-Host "  log: $savedLog" -ForegroundColor DarkGray
    } else {
        Write-Host "  [FAIL] 1.20.1 : $reason" -ForegroundColor Red
        Write-Host "  log: $savedLog" -ForegroundColor DarkGray
        if (Test-Path $savedLog) {
            Get-Content $savedLog | Select-Object -Last 12 | ForEach-Object { Write-Host "    $_" -ForegroundColor DarkGray }
        }
        if (Test-Path $errFile) {
            $ee = Get-Content $errFile -ErrorAction SilentlyContinue
            if ($ee) { $ee | Select-Object -Last 10 | ForEach-Object { Write-Host "    $_" -ForegroundColor DarkGray } }
        }
    }
    return @{ Version = '1.20.1'; Verdict = $verdict; Reason = $reason }
}

$results = @()
foreach ($ver in $Versions) {
    if ($ver -eq '1.20.1') { $results += Test-Leg120 }
    else { $results += Test-Leg121 }
}

Write-Host ""
Write-Host "=== summary ===" -ForegroundColor Cyan
$results | ForEach-Object {
    $colour = if ($_.Verdict -eq 'OK') { 'Green' } else { 'Red' }
    Write-Host ("  {0,-7} {1,-5} {2}" -f $_.Version, $_.Verdict, $_.Reason) -ForegroundColor $colour
}
$failed = @($results | Where-Object { $_.Verdict -ne 'OK' })
if ($failed.Count -gt 0) { exit 1 }
exit 0
