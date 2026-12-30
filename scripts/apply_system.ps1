# Puts CogNova on a device that already runs a clean Android 9 system with `adb root` (such as phhusson treble v123).
#   scripts\apply_system.ps1 -Framework framework-res.apk [-Animation bootanimation.zip]
# -Framework is the device's own: adb pull /system/framework/framework-res.apk
# Make a verified backup first (docs/BACKUP.md). This writes to the system partition.
param([Parameter(Mandatory)][string]$Framework, [string]$Animation)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$Framework = (Resolve-Path $Framework).Path
if ($Animation) { $Animation = (Resolve-Path $Animation).Path }
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = "$sdk\platform-tools\adb.exe"
$tools = (Get-ChildItem "$sdk\build-tools" | Sort-Object Name | Select-Object -Last 1).FullName

function Invoke-Step($exe) {
    $ErrorActionPreference = 'Continue'
    & $exe @args
    if ($LASTEXITCODE -ne 0) { throw "$exe failed with exit code $LASTEXITCODE" }
}

& "$PSScriptRoot\build_apk.ps1" home cognova-home
Set-Location $root
$out = Join-Path $root 'theme\build'
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory $out | Out-Null
$parts = (Get-ChildItem theme -Directory | Where-Object { Test-Path "$($_.FullName)\AndroidManifest.xml" }).Name
# min-sdk 21 keeps "-v26" on the icons; with 28 aapt2 drops it and an icon in an app's own -v21 folder wins
foreach ($part in $parts) {
    Invoke-Step "$tools\aapt2.exe" compile --dir "theme\$part\res" -o "$out\$part.zip"
    Invoke-Step "$tools\aapt2.exe" link -o "$out\$part.raw" -I $Framework --manifest "theme\$part\AndroidManifest.xml" `
        --min-sdk-version 21 --target-sdk-version 28 --no-resource-deduping "$out\$part.zip"
    Invoke-Step "$tools\zipalign.exe" -p -f 4 "$out\$part.raw" "$out\$part.aligned"
    Invoke-Step "$tools\apksigner.bat" sign --ks launcher\debug.keystore --ks-pass pass:android --out "$out\theme-$part.apk" "$out\$part.aligned"
}

$there = '/data/local/tmp/cognova'
Invoke-Step $adb root
Invoke-Step $adb wait-for-device
Invoke-Step $adb shell "rm -rf $there; mkdir -p $there"
$files = @('home\build\cognova-home.apk') + ($parts | ForEach-Object { "theme\build\theme-$_.apk" }) +
    'system\apply.sh', 'system\cognova.rc', 'system\cognova-facts'
Invoke-Step $adb push @files "$there/"
if ($Animation) { Invoke-Step $adb push $Animation "$there/bootanimation.zip" }
Invoke-Step $adb shell "sh $there/apply.sh $there; code=`$?; rm -rf $there; exit `$code"
