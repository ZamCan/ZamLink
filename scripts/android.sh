#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
BT=${BT:-${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/36.0.0}
PLATFORM=${PLATFORM:-$ANDROID_HOME/platforms/android-36/android.jar}
SIGNING_STORE=${SIGNING_STORE:-}
BUILD=build/apk
rm -rf "$BUILD"
mkdir -p "$BUILD"/{classes,gen,dex} dist
export PATH="$BT:$PATH"
aapt2 compile --dir android/res -o "$BUILD/resources.zip"
aapt2 link -I "$PLATFORM" --manifest android/AndroidManifest.xml --java "$BUILD/gen" -A ui \
    -o "$BUILD/base.apk" "$BUILD/resources.zip"
javac --release 11 -encoding UTF-8 -cp "$PLATFORM" -d "$BUILD/classes" core/*.java android/src/*.java "$BUILD/gen/org/zamcan/zamlink/R.java"
jar cf "$BUILD/code.jar" -C "$BUILD/classes" .
d8 --release --min-api 29 --lib "$PLATFORM" --output "$BUILD/dex" "$BUILD/code.jar"
(cd "$BUILD/dex";zip -q -0 ../base.apk classes*.dex)
zipalign -f -P 16 4 "$BUILD/base.apk" "$BUILD/aligned.apk"
if [ -z "$SIGNING_STORE" ]; then
    if [ ! -f build/development.p12 ]; then
        keytool -genkeypair -keystore build/development.p12 -storetype PKCS12 -alias local -keyalg RSA \
            -keysize 3072 -validity 3650 -dname "CN=ZamLink local testing" -storepass android -noprompt
    fi
    export SIGNING_PASS=android SIGNING_STORE=build/development.p12
    target=dist/ZamLink-Android-test.apk
else
    : "${SIGNING_PASS:?Set SIGNING_PASS for a distribution build}"
    target=dist/ZamLink-Android.apk
fi
apksigner sign --ks "$SIGNING_STORE" --ks-pass env:SIGNING_PASS --out "$target" "$BUILD/aligned.apk"
apksigner verify --verbose --print-certs "$target"
aapt dump badging "$target" | head -6 || true
