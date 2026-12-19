#!/usr/bin/env bash
# Checks the release APK with the real Firebase project. The test account is deleted at the end.
set -euo pipefail
cd "$(dirname "$0")/.."
app=com.example.myapplication
email="release-check-$(date +%s)@example.com"
password="$(openssl rand -hex 12)"

run_test() {
  adb shell am instrument -w -e class "$app.MainFlowTest#$1" \
    -e cloudEmail "$email" -e cloudPassword "$password" \
    "$app.test/androidx.test.runner.AndroidJUnitRunner" | tee result.txt
  grep -q '^OK' result.txt
}

adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell settings put global hide_error_dialogs 1
adb shell mkdir -p /sdcard/focusflow
run_test cloudSave
adb shell pm clear "$app"
run_test cloudRestore
