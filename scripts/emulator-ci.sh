#!/usr/bin/env bash
# On a new hosted Linux runner, use a disposable emulator and the Android SDK supplied by the runner.
set -euo pipefail
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
image='system-images;android-35;google_apis;x86_64'
sdkmanager 'emulator' "$image" > /dev/null
echo no | avdmanager create avd --force -n zamlink-check -k "$image" -d pixel_4
if [[ ! -w /dev/kvm ]]; then
    sudo setfacl -m "u:$USER:rw" /dev/kvm
fi
adb start-server
emulator -avd zamlink-check -no-snapshot -no-window -no-audio -no-boot-anim -no-metrics -gpu swiftshader_indirect > build/emulator.log 2>&1 &
pid=$!
trap 'kill $pid 2>/dev/null || true' EXIT
for retry in $(seq 1 120);do
  if ! kill -0 "$pid";then tail -30 build/emulator.log; exit 1;fi
  if adb shell getprop sys.boot_completed 2>/dev/null |grep -q 1;then break;fi
  sleep 3
done
adb shell wm dismiss-keyguard
scripts/android-test.sh
