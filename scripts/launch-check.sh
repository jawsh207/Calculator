#!/usr/bin/env bash
# Launch check: installs the release APK on the emulator the runner started, opens it, and says
# whether it is still running fifteen seconds later. Test builds skip R8, so this is the only
# check that the shrunk app opens at all.
#
# The emulator action runs each line of its `script` in a fresh shell, which loses variables set
# on an earlier line, so the whole check lives in this one file and the workflow calls it once.
#
# Left for the workflow: $RUNNER_TEMP/crash.txt holds whatever the crash log had, and
# $RUNNER_TEMP/launch-failed is touched when the app does not stay open, so the trace can be
# mapped back through R8's mapping file and shown on the run page.

set -u

app=app.roll.calculator
crash="$RUNNER_TEMP/crash.txt"
marker="$RUNNER_TEMP/launch-failed"
: > "$crash"

# The release build is the one this check exists for, whatever signed it.
apk=$(ls app/build/outputs/apk/release/*.apk 2>/dev/null | head -1)
if [ -z "$apk" ]; then
  echo "::error title=Launch check::No release APK was built, so there is nothing to open."
  touch "$marker"
  exit 1
fi

adb uninstall "$app" > /dev/null 2>&1 || true
if ! adb install "$apk"; then
  echo "::error title=Launch check::The release APK did not install."
  touch "$marker"
  exit 1
fi

adb logcat -c
# A start that fails still prints why in the log, which is more useful than the exit code.
adb shell am start -W -n "$app/.MainActivity" || true
sleep 15
adb logcat -d -b crash >> "$crash" 2>/dev/null || true

if adb shell pidof "$app" > /dev/null 2>&1 && ! grep -q "Process: $app" "$crash"; then
  echo "Calculator opened and is still running."
  adb shell am force-stop "$app" || true
  exit 0
fi

echo "Calculator did not stay open."
touch "$marker"
adb logcat -d -b main,system,crash \
  | grep -iE "app\.roll\.calculator|AndroidRuntime|DEBUG|libc|FATAL" \
  | tail -60 >> "$crash" || true
adb shell am force-stop "$app" || true
exit 1
