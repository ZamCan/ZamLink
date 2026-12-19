#!/usr/bin/env bash
# Only for the disposable, development-signed APK and a test emulator.
set -euo pipefail
cd "$(dirname "$0")/.."
BT=${BT:-$ANDROID_HOME/build-tools/36.0.0}
PLATFORM=${PLATFORM:-$ANDROID_HOME/platforms/android-36/android.jar}
export PATH="$BT:$ANDROID_HOME/platform-tools:$PATH"
d=build/instrumentation
mkdir -p "$d/classes" "$d/dex"
aapt2 link -I "$PLATFORM" --manifest tests/android/AndroidManifest.xml -o "$d/test.apk"
javac --release 11 -encoding UTF-8 -cp "$PLATFORM:build/apk/classes" -d "$d/classes" tests/android/*.java
jar cf "$d/test.jar" -C "$d/classes" .
d8 --min-api 29 --lib "$PLATFORM" --classpath build/apk/code.jar --output "$d/dex" "$d/test.jar"
(cd "$d/dex"; zip -q -0 ../test.apk classes*.dex)
zipalign -f 4 "$d/test.apk" "$d/aligned.apk"
apksigner sign --ks build/development.p12 --ks-pass pass:android --out "$d/check.apk" "$d/aligned.apk"
if [ "${1:-run}" = "compile" ]; then exit 0; fi
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
adb install --no-incremental -r dist/ZamLink-Android-test.apk
adb install --no-incremental -r "$d/check.apk"
adb shell am instrument -w org.zamcan.zamlink.tests/org.zamcan.zamlink.Smoke | tee "$d/report.txt"
grep -q ZAMLINK_ANDROID_OK "$d/report.txt"
