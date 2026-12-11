#!/usr/bin/env bash
# Installs the APK on the running emulator, adds a note with the capture bar, turns the screen, and
# checks the note is still shown. Not for a phone you use: it deletes the app and its data first.
#   .github/scripts/emulator-smoke.sh <apk>
set -euo pipefail

apk="$1"
out="$(mktemp -d)"
pkg=com.geekinasuit.waxnotes

fail() {
  echo "FAILED: $1" >&2
  cat "$out/ui.xml" >&2 || true
  adb shell dumpsys window displays | grep -A 70 '^ *DisplayRotation$' >&2 || true
  adb logcat -d -s AndroidRuntime:E DEBUG:F WindowManager:V ActivityManager:W >&2
  exit 1
}

# Reads the screen until it shows a node matching the pattern $1, for up to 30 seconds. uiautomator
# fails while the screen is still moving, so a failed read is tried again.
await() {
  local deadline=$((SECONDS + 30))
  while ((SECONDS < deadline)); do
    if adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 &&
      adb pull /sdcard/ui.xml "$out/ui.xml" >/dev/null 2>&1 &&
      grep -qE "$1" "$out/ui.xml"; then
      return 0
    fi
    sleep 1
  done
  fail "nothing on screen matched: $1"
}

# Taps the middle of the first node on screen matching the pattern $1.
tap() {
  await "$1"
  local node x1 y1 x2 y2
  node=$(grep -oE "<node [^>]*>" "$out/ui.xml" | grep -E "$1" | head -1)
  read -r x1 y1 x2 y2 < <(sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/' <<<"$node")
  adb shell input tap $(((x1 + x2) / 2)) $(((y1 + y2) / 2))
}

adb uninstall "$pkg" >/dev/null 2>&1 || true
adb install "$apk"
adb logcat -c
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0
adb shell am start -W -n "$pkg/.android.MainActivity"

tap 'class="android.widget.EditText"'
adb shell input text milk
await 'class="android.widget.EditText"[^>]*text="milk"|text="milk"[^>]*class="android.widget.EditText"'
tap 'text="Add"'
card='text="milk"[^>]*class="android.widget.TextView"'
await "$card"

adb shell settings put system user_rotation 1
await "<hierarchy[^>]*rotation=\"1\".*$card"
adb shell settings put system user_rotation 0

# Not grep -q: it would stop reading early, adb would fail, and pipefail would hide the crash.
if adb logcat -d -s AndroidRuntime:E | grep "Process: $pkg"; then fail "the app crashed"; fi
echo "PASSED"
