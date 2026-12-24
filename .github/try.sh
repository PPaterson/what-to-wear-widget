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
# The version that people have now has to take the new one as an update
if curl -fsSL -o old.apk "https://github.com/$REPO/releases/latest/download/WhatToWear.apk"; then adb install old.apk; fi
adb install -r WhatToWear.apk || exit 1
echo "Updated over the last release"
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
# A trip: the phone is in Singapore, then London, with the app closed for the second leg
at() { adb shell cmd location providers set-test-provider-location fused --location "$1" --accuracy 1000; }
adb shell appops set com.android.shell android:mock_location allow
adb shell cmd location set-location-enabled true
adb shell cmd location providers add-test-provider fused --requiresNetwork
adb shell cmd location providers set-test-provider-enabled fused true
at 1.29,103.85
adb shell am start -W -n app.whattowear/.MainActivity
sleep 3
tap "Use my location"
sleep 3
shot 7-permission
tap "While using the app"
( for i in 1 2 3 4 5 6 7 8; do at 1.29,103.85; sleep 1; done )
sleep 4
shot 8-one-more-step
tap "Continue"
sleep 4
shot 9-all-the-time
tap "Allow all the time"
sleep 2
adb shell input keyevent KEYCODE_BACK
sleep 8
shot 10-following
adb shell dumpsys package app.whattowear | grep -E "ACCESS_(COARSE|BACKGROUND)_LOCATION: granted"
adb shell input keyevent KEYCODE_HOME
sleep 5
shot 11-home-singapore
at 51.51,-0.13
adb shell cmd alarm set-timezone Europe/London
( for i in $(seq 1 25); do at 51.51,-0.13; sleep 1; done )
sleep 6
shot 12-home-london
adb logcat -d > log.txt
if grep -A 12 "FATAL EXCEPTION" log.txt | grep -q "app.whattowear"; then
  grep -A 25 "FATAL EXCEPTION" log.txt
  exit 1
fi
grep "WhatToWear" log.txt || true
adb shell pidof app.whattowear
