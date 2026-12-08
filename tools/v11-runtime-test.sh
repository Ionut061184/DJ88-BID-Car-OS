#!/usr/bin/env bash
set -euo pipefail
adb shell wm size 1280x720
adb shell wm density 160
mkdir -p runtime-evidence
adb shell wm size > runtime-evidence/display.txt
adb shell wm density >> runtime-evidence/display.txt
find app/build/outputs/apk -name '*.apk' > runtime-evidence/apks.txt
APP=$(find app/build/outputs/apk/labSafe/debug -name '*.apk' | head -1)
TEST=$(find app/build/outputs/apk/androidTest -name '*labSafe*apk' -o -name '*lab-safe*apk' | head -1)
if [[ -z "$TEST" ]]; then TEST=$(find app/build/outputs/apk/androidTest -name '*.apk' | head -1); fi
test -n "$APP" && test -n "$TEST"
adb install -r "$APP"
adb install -r "$TEST"
rc=0
adb shell am instrument -w -r -e class ro.dj88bid.car.NativeV11SmokeTest ro.dj88bid.car.widgetlab.test/androidx.test.runner.AndroidJUnitRunner > runtime-evidence/instrumentation.txt || rc=$?
cat runtime-evidence/instrumentation.txt
grep -q 'OK (1 test)' runtime-evidence/instrumentation.txt || rc=1
adb logcat -d -t 2000 > runtime-evidence/logcat.txt
for name in v11-clean v11-container-selected v11-content-resized v11-context-layers v11-saved-restored; do
  if adb exec-out run-as ro.dj88bid.car.widgetlab cat files/$name.png > runtime-evidence/$name.png; then
    test -s runtime-evidence/$name.png || rm -f runtime-evidence/$name.png
  else
    rm -f runtime-evidence/$name.png
  fi
done
exit "$rc"
