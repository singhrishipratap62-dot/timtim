#!/usr/bin/env bash
# Boots an emulator, installs the debug and test APKs, runs the end-to-end test, pulls screenshots.
# usage: emulator-test.sh <api> <WxH> <density> <folder with the two APKs> <output folder>
set -euo pipefail
API=$1 SIZE=$2 DENSITY=$3 APKS=$4 OUT=$5
S="$ANDROID_HOME/cmdline-tools/latest/bin"
IMG="system-images;android-$API;google_apis;x86_64"
mkdir -p "$OUT"
"$S/sdkmanager" --install "$IMG" emulator platform-tools > "$OUT/sdk.log" < /dev/null
echo no | "$S/avdmanager" create avd -n t -k "$IMG" --force > /dev/null
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
emulator -avd t -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 -cores 3 > "$OUT/emulator.log" 2>&1 &
timeout 420 adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell wm size "$SIZE"; adb shell wm density "$DENSITY"
for x in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $x 0; done
sleep 15
PKG=$(grep '^applicationId=' branding.properties | cut -d= -f2).debug
for a in $(find "$APKS" -name '*.apk'); do adb install -r -t "$a"; done
adb logcat -c
timeout 900 adb shell am instrument -w "$PKG.test/androidx.test.runner.AndroidJUnitRunner" | tee "$OUT/result.txt"
adb logcat -d > "$OUT/logcat.txt"
adb pull "/sdcard/Android/data/$PKG/files/shots" "$OUT/" || true
adb emu kill || true
grep -q '^OK (' "$OUT/result.txt"
