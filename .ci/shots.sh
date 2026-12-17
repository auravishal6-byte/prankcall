#!/usr/bin/env bash
# Runs on an already booted emulator (the emulator action provides it).
set -uo pipefail
APK=app/build/outputs/apk/debug/app-debug.apk
mkdir -p docs/screens

adb install -r "$APK" || { echo "install failed"; exit 1; }
adb shell am start -n com.vishal.prankcall/.MainActivity >/dev/null
sleep 8
adb exec-out screencap -p > docs/screens/1-start.png
echo "shot 1 done"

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
echo "shot 2 done"
tap_for "Answer"
sleep 5
adb exec-out screencap -p > docs/screens/3-incall.png
echo "shot 3 done"

git config user.name "PrankCall Bot"
git config user.email "actions@users.noreply.github.com"
git checkout -B shots
git add -f docs/screens
git commit -m "Emulator screenshots" || true
git push -f origin shots || true
echo "SHOTS_OK"
