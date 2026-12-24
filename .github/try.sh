#!/usr/bin/env bash
# Installs the app on an emulated phone, opens it, adds the widget and takes pictures. Fails if the app crashes.
set -u
mkdir -p screens
shot() { adb exec-out screencap -p > "screens/$1.png"; }
tap() { # taps the first thing on the screen whose text is $1
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml screens/ui.xml >/dev/null 2>&1
  at=$(python3 - "$1" <<'P'
import re, sys
for n in re.findall(r"<node [^>]*>", open("screens/ui.xml", encoding="utf-8").read()):
    if re.search(r'text="%s"' % sys.argv[1], n, re.I):
        a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
        print((a + c) // 2, (b + d) // 2)
        break
P
)
  [ -n "$at" ] && adb shell input tap $at
}
adb install WhatToWear.apk || exit 1
adb logcat -c
adb shell am start -W -n app.whattowear/.MainActivity
sleep 12
shot 1-app
tap "Add to home screen" && sleep 4
shot 2-ask
tap "Add automatically|Add to home screen|Add" && sleep 4
adb shell input keyevent KEYCODE_HOME
sleep 12
shot 3-home
echo "Widgets on the home screen: $(adb shell dumpsys appwidget | grep -A 400 "^Widgets" | grep -c "whattowear")"
adb shell am start -W -n app.whattowear/.MainActivity
sleep 3
# Another town: type it, search, pick it
tap "Nothing" # only gets the list of what is on the screen
at=$(python3 -c '
import re
n = re.search(r"<node [^>]*android.widget.EditText[^>]*>", open("screens/ui.xml", encoding="utf-8").read()).group(0)
a, b, c, d = map(int, re.search(r"bounds=.\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n).groups())
print((a + c) // 2, (b + d) // 2)')
adb shell input tap $at
sleep 2
adb shell input text Newcastle
adb shell input keyevent KEYCODE_ENTER
sleep 8
shot 4-search
tap "Newcastle,[^\"]*New South Wales" || { echo "The search found no Newcastle"; exit 1; }
sleep 10
shot 5-newcastle
adb shell input keyevent KEYCODE_HOME
sleep 5
shot 6-home
adb logcat -d > log.txt
if grep -A 12 "FATAL EXCEPTION" log.txt | grep -q "app.whattowear"; then
  grep -A 25 "FATAL EXCEPTION" log.txt
  exit 1
fi
grep "WhatToWear" log.txt || true
adb shell pidof app.whattowear
