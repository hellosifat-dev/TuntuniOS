# Builds an app or an overlay of this repository with the Android SDK command-line tools only.
#   scripts\build_apk.ps1 home cognova-home        -> home\build\cognova-home.apk
# Needs: an Android SDK with build-tools and a platform (API 34 or newer), and for apps a JDK (11 or newer).
param([Parameter(Mandatory)][string]$Folder, [Parameter(Mandatory)][string]$Name)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
Set-Location (Join-Path $root $Folder)

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$tools = (Get-ChildItem "$sdk\build-tools" | Sort-Object Name | Select-Object -Last 1).FullName
$androidJar = Join-Path "$sdk\platforms\android-35" 'android.jar'
$jdk = Split-Path (Get-Command javac).Source

function Invoke-Step($exe) {
    # A warning on stderr is not a failure; the exit code decides.
    $ErrorActionPreference = 'Continue'
    & $exe @args
    if ($LASTEXITCODE -ne 0) { throw "$exe failed with exit code $LASTEXITCODE" }
}

if (Test-Path build) { Remove-Item build -Recurse -Force }
New-Item -ItemType Directory -Force build\gen, build\classes, build\dex | Out-Null
Invoke-Step "$tools\aapt2.exe" compile --dir res -o build\res.zip
Invoke-Step "$tools\aapt2.exe" link -o build\unsigned.apk -I $androidJar --manifest AndroidManifest.xml `
    --java build\gen --min-sdk-version 28 --target-sdk-version 28 build\res.zip
if (Test-Path src) {
    $sources = Get-ChildItem src, build\gen -Recurse -Filter *.java | ForEach-Object FullName
    Invoke-Step "$jdk\javac.exe" -encoding UTF-8 -source 11 -target 11 -classpath $androidJar -d build\classes @sources
    $classes = Get-ChildItem build\classes -Recurse -Filter *.class | ForEach-Object FullName
    Invoke-Step "$tools\d8.bat" --release --min-api 28 --lib $androidJar --output build\dex @classes
    Invoke-Step "$jdk\jar.exe" uf build\unsigned.apk -C build\dex classes.dex
}
Invoke-Step "$tools\zipalign.exe" -p -f 4 build\unsigned.apk build\aligned.apk

# A throwaway key for local testing. It stays out of git.
$key = Join-Path $root 'launcher\debug.keystore'
if (-not (Test-Path $key)) {
    Invoke-Step "$jdk\keytool.exe" -genkeypair -keystore $key -storepass android -keypass android `
        -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=CogNova debug'
}
Invoke-Step "$tools\apksigner.bat" sign --ks $key --ks-pass pass:android --out "build\$Name.apk" build\aligned.apk
"Built $Folder\build\$Name.apk"
