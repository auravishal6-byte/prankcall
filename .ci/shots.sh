#!/usr/bin/env bash
# Best effort: boot an emulator, install the APK, tap through the three screens and keep the
# screenshots on a branch. Never fails the build.
set -uo pipefail

APK=app/build/outputs/apk/debug/app-debug.apk
IMG="system-images;android-34;google_apis;x86_64"

yes | sdkmanager --licenses >/dev/null 2>&1 || true
sdkmanager --install "platform-tools" "emulator" "$IMG" >/dev/null 2>&1 || { echo "sdk install failed"; exit 1; }
echo no | avdmanager create avd -n pc -k "$IMG" -d pixel_5 --force >/dev/null 2>&1 || { echo "avd failed"; exit 1; }
nohup emulator -avd pc -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel auto >/tmp/emu.log 2>&1 &
adb wait-for-device
for _ in $(seq 1 100); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 3
done
if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" != "1" ]; then
  echo "emulator did not boot"; tail -20 /tmp/emu.log; exit 1
fi
adb install -r "$APK" || { echo "install failed"; exit 1; }
mkdir -p docs/screens
adb shell am start -n com.vishal.prankcall/.MainActivity >/dev/null
sleep 7
adb exec-out screencap -p > docs/screens/1-start.png

tap_for() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local coords
  coords=$(python3 - "$1" <<'PY'
import re, sys
needle = sys.argv[1]
try:
    data = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
except Exception:
    sys.exit(0)
for m in re.finditer(r'<node[^>]*>', data):
    node = m.group(0)
    if needle in node:
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node)
        if b:
            x1, y1, x2, y2 = map(int, b.groups())
            print((x1 + x2) // 2, (y1 + y2) // 2)
            break
PY
)
  if [ -n "$coords" ]; then
    adb shell input tap $coords
    echo "tapped '$1' at $coords"
  else
    echo "could not find '$1'"
  fi
}

tap_for "Start Prank Call"
sleep 4
adb exec-out screencap -p > docs/screens/2-incoming.png
tap_for "Answer"
sleep 5
adb exec-out screencap -p > docs/screens/3-incall.png

git config user.name "PrankCall Bot"
git config user.email "actions@users.noreply.github.com"
git checkout -B shots
git add docs/screens
git commit -m "Emulator screenshots" || true
git push -f origin shots || true
echo "SHOTS_OK"
