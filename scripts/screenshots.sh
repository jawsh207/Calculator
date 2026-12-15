#!/usr/bin/env bash
# Store screenshots of Calculator, run on an emulator by .github/workflows/screenshots.yml:
#   bash scripts/screenshots.sh path/to/app.apk
# Types sums on each of the three keypads by tapping their keys, opens the history, turns the
# phone on its side for the two-pane layout, and saves each screen as a PNG in $RUNNER_TEMP/shots.
# The settings page isn't pictured: its About line names the typeface's maker. Steps that don't
# work are skipped with a warning.
set -u
APK=$1
OUT=${RUNNER_TEMP:-/tmp}/shots
mkdir -p "$OUT"
DUMP=/sdcard/ui.xml
N=0

# Prints the centre of an on-screen element as "x y". Ways to name it:
#   find_node TEXT                    text or description is exactly TEXT (the first one)
#   find_node containing TEXT         text contains TEXT
#   find_node last TEXT               the last element that is exactly TEXT
#   find_node below ANCHOR TEXT       the first TEXT lower on screen than ANCHOR
# A screen that is still animating can make the dump fail, so it tries three times.
find_node() {
  local try
  for try in 1 2 3; do
    if adb shell uiautomator dump "$DUMP" > /dev/null 2>&1 && adb exec-out cat "$DUMP" > "$OUT/ui.xml" 2> /dev/null; then
      python3 - "$OUT/ui.xml" "$@" <<'PY' && return 0
import re, sys, xml.etree.ElementTree as ET
args = sys.argv[2:]
mode = args[0] if args[0] in ("containing", "last", "below") and len(args) > 1 else "exact"
if mode != "exact":
    args = args[1:]
try:
    nodes = list(ET.parse(sys.argv[1]).iter("node"))
except ET.ParseError:
    sys.exit(1)
def box(n):
    m = re.findall(r"\d+", n.get("bounds", ""))
    return tuple(map(int, m)) if len(m) == 4 else None
def named(n, t):
    return t in (n.get("text"), n.get("content-desc"))
hits = []
floor = -1
if mode == "below":
    anchor = next((box(n) for n in nodes if named(n, args[0]) and box(n)), None)
    if anchor is None:
        sys.exit(1)
    floor, args = anchor[3], args[1:]
for n in nodes:
    b = box(n)
    if not b or b[1] < floor:
        continue
    if (args[0] in (n.get("text") or "")) if mode == "containing" else named(n, args[0]):
        hits.append(b)
if not hits:
    sys.exit(1)
x1, y1, x2, y2 = hits[-1] if mode == "last" else hits[0]
print((x1 + x2) // 2, (y1 + y2) // 2)
PY
    fi
    sleep 1
  done
  return 1
}

# Scrolls down until find_node's arguments are on screen (up to eight swipes).
scroll_to() {
  local i
  for i in 1 2 3 4 5 6 7 8; do
    find_node "$@" > /dev/null && return 0
    adb shell input swipe 540 1700 540 900 400
    sleep 1
  done
  echo "::warning title=Screenshots::Couldn't find \"$*\" after scrolling."
  return 1
}

# Taps what find_node finds; says so either way.
tap() {
  local at
  if at=$(find_node "$@"); then
    adb shell input tap $at
    echo "Tapped: $*"
    return 0
  fi
  echo "::warning title=Screenshots::Couldn't find \"$*\" on screen; skipped that step."
  return 1
}

# Saves the screen as the next numbered picture, named after what it shows.
shot() {
  demo_mode # again each time: once at the start doesn't always stick
  sleep 1
  N=$((N + 1))
  local file
  file=$(printf '%s/%02d-%s.png' "$OUT" "$N" "$1")
  adb exec-out screencap -p > "$file"
  echo "Saved $(basename "$file")"
}

# A tidy status bar, as in store pictures: full battery and signal, no notification icons. The
# clock is left real, so it agrees with any time the app shows.
demo_mode() {
  adb shell settings put global sysui_demo_allowed 1
  adb shell am broadcast -a com.android.systemui.demo -e command enter > /dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false > /dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 > /dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command network -e mobile show -e datatype none -e level 4 > /dev/null
  adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false > /dev/null
}

# Grants every runtime permission the app asks for, so no permission prompts get in the way.
grant_all() {
  for p in $(adb shell dumpsys package "$1" | sed -n '/requested permissions:/,/install permissions:/p' | grep -o 'android\.permission\.[A-Z_]*\|com\.android\.voicemail\.permission\.[A-Z_]*' | sort -u); do
    adb shell pm grant "$1" "$p" > /dev/null 2>&1 || true
  done
}

# Presses keys in order, each found by the label it shows (the last match, since a display above
# the keys can show the same text).
press() {
  local k
  for k in "$@"; do tap last "$k" > /dev/null || echo "::warning title=Screenshots::No key \"$k\"."; done
}
PKG=app.roll.calculator

adb install "$APK" || { echo "::error::Couldn't install the APK."; exit 1; }
adb shell am start -W -n "$PKG/.MainActivity" > /dev/null
sleep 6

# A few finished sums first, so the history has something in it.
tap Basic && sleep 1
press 0 . 1 + 0 . 2 − 0 . 3 =
press AC 1 2 × 1 2 =
press AC 2 5 0 0 × 1 5 % =
press AC
# Left unfinished: the live answer shows under it.
press 1 2 8 × 3 + 4 5 ÷ 9
sleep 1
shot basic

if tap Scientific; then
  sleep 2
  press "Clear all" √ 1 4 4 ")" + 2 ^ 1 0 − sin 3 0 ")"
  sleep 1
  shot scientific
  press =
fi

if tap Programmer; then
  sleep 2
  press "Clear all" "Switch to HEX" F F AND 3 C
  sleep 1
  shot programmer
  press =
fi

if tap "Search history"; then
  sleep 2
  adb shell input keyevent KEYCODE_BACK   # the keyboard
  sleep 1
  shot history
  adb shell input keyevent KEYCODE_BACK
  sleep 2
fi

# On its side: the display and the keys side by side.
tap Scientific && sleep 1
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
sleep 4
press "Clear all" "(" 1 + √ 5 ")" ")" ÷ 2
sleep 1
shot landscape
adb shell settings put system user_rotation 0
sleep 3

adb shell cmd uimode night yes
sleep 3
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" > /dev/null
sleep 3
tap Basic && sleep 1
press "Clear all" 4 2 0 × 1 . 0 7 5
sleep 1
shot basic-dark
adb shell cmd uimode night no

ls -la "$OUT"/*.png
