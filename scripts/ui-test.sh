#!/usr/bin/env bash
# Runs the UI tests on a connected emulator against the local Firebase emulator.
# Results: build/ui-test/*.png, demo.mp4
set -uo pipefail
cd "$(dirname "$0")/.."
out=build/ui-test
app=com.example.myapplication
mkdir -p "$out"

# Keeps the summary next to the results.
exec > >(tee "$out/summary.txt") 2>&1

run_test() {
  adb shell am instrument -w -e class "$app.MainFlowTest#$1" \
    "$app.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/$1.txt"
  grep -q '^OK' "$out/$1.txt"
}

adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell mkdir -p /sdcard/focusflow
adb shell settings put global hide_error_dialogs 1
adb logcat -c

adb shell screenrecord --time-limit 180 --bit-rate 4000000 --size 720x1600 /sdcard/focusflow/demo.mp4 &
recorder=$!
status=0
run_test mainFlow || status=1
adb shell pkill -INT screenrecord
wait "$recorder"

# The task created in airplane mode must be on the server.
curl -s -H 'Authorization: Bearer owner' -X POST -H 'Content-Type: application/json' \
  'http://127.0.0.1:8080/v1/projects/demo-focusflow/databases/(default)/documents:runQuery' \
  -d '{"structuredQuery":{"from":[{"collectionId":"focusTasks","allDescendants":true}]}}' > "$out/firestore.json"
grep -q 'Added without internet' "$out/firestore.json" && echo 'Offline task synced: OK' || { echo 'Offline task synced: FAILED'; status=1; }

# Security rules: a signed-in stranger and an anonymous client get 403.
docs='http://127.0.0.1:8080/v1/projects/demo-focusflow/databases/(default)/documents'
token=$(curl -s -X POST -H 'Content-Type: application/json' -d '{"returnSecureToken":true,"email":"stranger@kbtu.kz","password":"demo-123456"}' \
  'http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=any' | python3 -c 'import json,sys; print(json.load(sys.stdin)["idToken"])')
owner=$(grep -o 'users/[^/]*' "$out/firestore.json" | head -1)
for header in "Authorization: Bearer $token" 'X-None: 1'; do
  code=$(curl -s -o /dev/null -w '%{http_code}' -H "$header" "$docs/$owner/focusTasks")
  [ "$code" = 403 ] && echo 'Rules deny another user: OK' || { echo "Rules: FAILED ($code)"; status=1; }
done

run_test reminderComesWhenTheAppIsInBackground || status=1

# The process is killed: the session and the saved tasks must still be there.
adb shell am force-stop "$app"
adb shell am start -n "$app/.presentation.MainActivity"
sleep 10
adb shell uiautomator dump /sdcard/focusflow/restart.xml
adb shell cat /sdcard/focusflow/restart.xml | grep -q 'One minute' \
  && echo 'Session kept after a restart: OK' || { echo 'Session after a restart: FAILED'; status=1; }

adb logcat -d -v time 'AndroidRuntime:E' '*:S' > "$out/crashes.txt"
adb pull /sdcard/focusflow/. "$out/"
exit "$status"
