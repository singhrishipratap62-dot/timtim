#!/usr/bin/env bash
# Boots an emulator, installs the debug and test APKs, runs the end-to-end test, pulls screenshots.
# usage: emulator-test.sh <api> <WxH> <density> <folder with the two APKs> <output folder>
set -euo pipefail
API=$1 SIZE=$2 DENSITY=$3 APKS=$4 OUT=$5
S="$ANDROID_HOME/cmdline-tools/latest/bin"
IMG="system-images;android-$API;google_apis;x86_64"
mkdir -p "$OUT"
export ANDROID_AVD_HOME="${ANDROID_AVD_HOME:-$HOME/.android/avd}"; mkdir -p "$ANDROID_AVD_HOME"
say() { echo "[$(date +%T)] $*"; }
trap 'code=$?; [ $code = 0 ] || { say "stopped with $code"; tail -n 25 "$OUT/sdk.log" "$OUT/emulator.log" 2>/dev/null; }' EXIT
say "getting the system image"
"$S/sdkmanager" --install "$IMG" emulator platform-tools > "$OUT/sdk.log" < /dev/null
echo no | "$S/avdmanager" create avd -n t -k "$IMG" --force > /dev/null
# A real screen of this size. "wm size" would only stretch the default one.
CFG="$ANDROID_AVD_HOME/t.avd/config.ini"
sed -i '/^hw\.lcd\./d;/^skin\./d' "$CFG"
printf 'hw.lcd.width=%s\nhw.lcd.height=%s\nhw.lcd.density=%s\n' "${SIZE%x*}" "${SIZE#*x}" "$DENSITY" >> "$CFG"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
emulator -avd t -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 -cores 3 > "$OUT/emulator.log" 2>&1 &
EMU=$!
say "starting"
for i in $(seq 1 150); do
  kill -0 $EMU 2>/dev/null || { say "the emulator quit"; exit 1; }
  [ "$(timeout 5 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break
  [ "$i" = 150 ] && { say "did not start in time"; exit 1; }
  sleep 2
done
say "started"
adb shell wm size; adb shell wm density
adb shell wm size | grep -q "$SIZE" || { say "wrong screen size"; exit 1; }
for x in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $x 0; done
sleep 15
PKG=$(grep '^applicationId=' branding.properties | cut -d= -f2).debug
for a in $(find "$APKS" -name '*.apk'); do adb install -r -t "$a"; done
adb logcat -c || true
say "testing"
timeout 900 adb shell am instrument -w "$PKG.test/androidx.test.runner.AndroidJUnitRunner" | tee "$OUT/result.txt"
adb logcat -d > "$OUT/logcat.txt"
grep -E " (EndToEnd|Feeds|Guard|BlockOverlay) *:" "$OUT/logcat.txt" > "$OUT/ours.txt" || true
adb pull "/sdcard/Android/data/$PKG/files/shots" "$OUT/" || true
adb emu kill || true
grep -q '^OK (' "$OUT/result.txt"
