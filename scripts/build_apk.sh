#!/usr/bin/env bash
# Builds an app or an overlay of this repository on Linux, macOS or Git Bash, with the Android SDK tools only.
#   scripts/build_apk.sh home cognova-home                  -> home/build/cognova-home.apk
#   TARGET=34 scripts/build_apk.sh launcher tuntuni-home    -> launcher/build/tuntuni-home.apk
# Needs: ANDROID_HOME with build-tools and platforms/android-35, and for apps a JDK (11 or newer).
set -euo pipefail
[ $# -eq 2 ] || { echo "usage: $0 FOLDER NAME" >&2; exit 2; }
root=$(cd "$(dirname "$0")/.." && pwd)
name=$2; target=${TARGET:-28}
: "${ANDROID_HOME:?set it to the folder of the Android SDK}"
tools=$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort | tail -n 1)
platform=$ANDROID_HOME/platforms/android-35/android.jar
[ -f "$platform" ] || { echo "missing: $platform" >&2; exit 1; }
cd "$root/$1"

# The same tool ends in .exe or .bat on Windows.
sdk() {
    local tool=$1 end; shift
    for end in '' .exe .bat; do
        if [ -f "$tools/$tool$end" ]; then "$tools/$tool$end" "$@"; return; fi
    done
    echo "missing: $tools/$tool" >&2; return 1
}

rm -rf build
mkdir -p build/gen build/classes build/dex
sdk aapt2 compile --dir res -o build/res.zip
sdk aapt2 link -o build/unsigned.apk -I "$platform" --manifest AndroidManifest.xml \
    --java build/gen --min-sdk-version 28 --target-sdk-version "$target" build/res.zip
if [ -d src ]; then
    find src build/gen -name '*.java' >build/sources.txt
    javac -encoding UTF-8 -source 11 -target 11 -classpath "$platform" -d build/classes @build/sources.txt
    jar cf build/classes.jar -C build/classes .
    sdk d8 --release --min-api 28 --lib "$platform" --output build/dex build/classes.jar
    jar uf build/unsigned.apk -C build/dex classes.dex
fi
sdk zipalign -p -f 4 build/unsigned.apk build/aligned.apk

# A throwaway key for local testing. It stays out of git.
key=$root/launcher/debug.keystore
[ -f "$key" ] || keytool -genkeypair -keystore "$key" -storepass android -keypass android \
    -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=CogNova debug'
sdk apksigner sign --ks "$key" --ks-pass pass:android --out "build/$name.apk" build/aligned.apk
echo "Built $1/build/$name.apk"
