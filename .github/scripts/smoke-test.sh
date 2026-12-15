#!/usr/bin/env bash
set -euo pipefail

package=app.focusswitch.android
service="$package/$package.FocusService"
target=$(adb shell pm list packages | tr -d '\r' | cut -d: -f2 |
    awk '/^com\.(google\.)?android\.(deskclock|calendar|calculator2|calculator)$/ && !found++ {print}')
if [[ -z "$target" ]]; then
    echo "No Clock, Calendar, or Calculator app is available for the blocking test." >&2
    exit 1
fi

trap 'adb logcat -b crash -d' EXIT
adb install "${APK_PATH:-app/build/outputs/apk/debug/app-debug.apk}"
adb logcat -c
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

# Seed a selected app in the debug build, then exercise actual UI and service behavior.
adb shell "run-as $package mkdir -p shared_prefs"
adb shell "run-as $package tee shared_prefs/focus.xml" >/dev/null <<PREFS
<?xml version="1.0" encoding="utf-8"?>
<map><set name="blocked"><string>$target</string></set></map>
PREFS
adb shell am start -W -n "$package/.MainActivity"

dump_screen() {
    adb shell uiautomator dump /sdcard/focus.xml >/dev/null
    adb pull /sdcard/focus.xml "$RUNNER_TEMP/focus.xml" >/dev/null
}

wait_for_text() {
    local value=$1
    for attempt in {1..8}; do
        if dump_screen && grep -F "text=\"$value\"" "$RUNNER_TEMP/focus.xml" >/dev/null; then
            return 0
        fi
        sleep 1
    done
    echo "Did not find screen text: $value" >&2
    return 1
}

record_switch_position() {
    local point
    point=$(python3 - "$RUNNER_TEMP/focus.xml" <<'PY'
import re
import sys
import xml.etree.ElementTree as ET

nodes = ET.parse(sys.argv[1]).iter("node")
switch = next(node for node in nodes
              if node.get("class") == "android.widget.Switch" and node.get("content-desc") == "Work Mode")
left, top, right, bottom = map(int, re.findall(r"\d+", switch.attrib["bounds"]))
print((left + right) // 2, (top + bottom) // 2)
PY
)
    read -r switch_x switch_y <<< "$point"
}

check_mode() {
    local expected=$1
    for attempt in {1..8}; do
        local prefs
        prefs=$(adb shell run-as "$package" cat shared_prefs/focus.xml)
        if grep -F "name=\"work\" value=\"$expected\"" <<< "$prefs" >/dev/null; then
            return 0
        fi
        sleep 1
    done
    echo "The switch did not set Work Mode to $expected" >&2
    return 1
}

has_blocker() {
    local windows
    windows=$(adb shell dumpsys window windows)
    grep -F 'Focus Switch blocker' <<< "$windows" >/dev/null
}

wait_for_text "Focus Switch"
wait_for_text "Free Time"
record_switch_position
echo "Cold launch passed with Accessibility disabled"

adb shell settings put secure enabled_accessibility_services "$service"
adb shell settings put secure accessibility_enabled 1
# UI Automator can suspend other accessibility services during a dump.
sleep 2
adb shell input tap "$switch_x" "$switch_y"
check_mode true
adb shell monkey -p "$target" -c android.intent.category.LAUNCHER 1
blocked=false
for attempt in {1..15}; do
    if has_blocker; then
        blocked=true
        break
    fi
    sleep 1
done
if [[ "$blocked" != true ]]; then
    echo "Work Mode did not block the selected app: $target" >&2
    adb shell dumpsys accessibility | grep -iE 'focusswitch|bound services|binding services' || true
    adb shell dumpsys window windows | grep -E 'mCurrentFocus|mFocusedApp|Focus Switch blocker' || true
    exit 1
fi
echo "Work Mode blocked $target"

adb shell am start -W -n "$package/.MainActivity"
main_has_focus() {
    local windows
    windows=$(adb shell dumpsys window)
    grep 'mCurrentFocus=' <<< "$windows" | grep -E "$package/(\\.|$package\\.)MainActivity" >/dev/null
}
for attempt in {1..20}; do
    if main_has_focus && ! has_blocker; then
        break
    fi
    sleep 0.5
done
if ! main_has_focus || has_blocker; then
    echo "Focus Switch did not regain input focus after leaving the blocked app" >&2
    adb shell dumpsys window | grep -E 'mCurrentFocus|Focus Switch blocker' || true
    exit 1
fi
# Wait for the returned task to finish its input transition before tapping.
sleep 1
adb shell input tap "$switch_x" "$switch_y"
check_mode false
adb shell monkey -p "$target" -c android.intent.category.LAUNCHER 1
sleep 2
if has_blocker; then
    echo "Free Time left the blocker visible" >&2
    exit 1
fi
echo "Free Time let $target open"
