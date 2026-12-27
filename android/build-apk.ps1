# AltSvyaz - one-click signed APK rebuild (no Android Studio / IDE needed).
# Usage (in PowerShell, from this folder):
#   .\build-apk.ps1                 # rebuild both signed APKs (incremental)
#   .\build-apk.ps1 -Clean          # clean rebuild from scratch
#   .\build-apk.ps1 -Install        # rebuild + install RuStore APK on the phone via adb
#   .\build-apk.ps1 -Device 192.168.31.75:5555 -Install
param(
    [switch]$Clean,
    [switch]$Install,
    [string]$Device = ""
)

$ErrorActionPreference = "Stop"
$ProjectDir = $PSScriptRoot
$DistDir = "C:\Users\admin\Documents\altsvyaz\dist"
$Adb = "C:\Users\admin\Documents\neurocode\android\sdk\platform-tools\adb.exe"

Set-Location $ProjectDir

$gradle = Join-Path $ProjectDir "gradlew.bat"
if (-not (Test-Path $gradle)) { throw "gradlew.bat not found in $ProjectDir" }

$env:JAVA_HOME = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot" }

if ($Clean) {
    Write-Host "=== Clean ==="
    & $gradle clean
    if ($LASTEXITCODE -ne 0) { throw "Gradle clean failed (exit $LASTEXITCODE)" }
}

Write-Host "=== Building signed APKs (rustore + site) ==="
& $gradle assembleRustoreRelease assembleSiteRelease --parallel --max-workers=2
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed (exit $LASTEXITCODE)" }

$rustoreSrc = Join-Path $ProjectDir "app\build\outputs\apk\rustore\release\app-rustore-release.apk"
$siteSrc = Join-Path $ProjectDir "app\build\outputs\apk\site\release\app-site-release.apk"
if (-not (Test-Path $rustoreSrc)) { throw "APK not found: $rustoreSrc" }
if (-not (Test-Path $siteSrc)) { throw "APK not found: $siteSrc" }

New-Item -ItemType Directory -Path $DistDir -Force | Out-Null
$rustoreDst = Join-Path $DistDir "AltSvyaz_RuStore.apk"
$siteDst = Join-Path $DistDir "AltSvyaz.apk"
Copy-Item $rustoreSrc $rustoreDst -Force
Copy-Item $siteSrc $siteDst -Force
Write-Host "=== APK copied to $DistDir ==="

$ver = Select-String -Path (Join-Path $ProjectDir "app\build.gradle.kts") -Pattern 'versionName\s*=|versionCode\s*=' | ForEach-Object { $_.Line.Trim() }
Write-Host ("Version: " + ($ver -join "; "))

if ($Install) {
    if (-not (Test-Path $Adb)) { throw "adb not found: $Adb" }
    Write-Host "=== Installing AltSvyaz_RuStore.apk ==="
    if ($Device) { & $Adb -s $Device install -r $rustoreDst } else { & $Adb install -r $rustoreDst }
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Install failed. On Redmi/MIUI enable Developer options -> Install via USB and confirm the prompt on the phone screen."
        throw "adb install failed (exit $LASTEXITCODE)"
    }
    Write-Host "=== Installed ==="
}

Write-Host "=== Done ==="
