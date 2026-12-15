#!/usr/bin/env bash
set -euo pipefail
package=app.focusswitch.android
trap 'adb logcat -b crash -d' EXIT
adb install app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell am start -W -n "$package/.MainActivity"
for attempt in {1..8}; do
    adb shell uiautomator dump /sdcard/focus.xml >/dev/null
    if adb shell cat /sdcard/focus.xml | grep -F 'text="Focus Switch"' >/dev/null; then
        echo "Focus Switch main screen is visible"
        exit 0
    fi
    sleep 2
done
echo "Focus Switch main screen did not render" >&2
adb shell dumpsys activity activities | grep 'ResumedActivity' || true
exit 1
