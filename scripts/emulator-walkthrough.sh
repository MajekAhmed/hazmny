#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner's script hook, on a booted AVD.
# Kept in a file rather than inline in the workflow: the action passes the script to a
# shell as one string, and a multi-line inline block lost its newlines ("expecting done").
set +e
PKG=com.majek.hazmny.debug
mkdir -p perf

# The app is not installed until gradle does it, so the first pass installs it and only
# the test run counts; the cold start is measured afterwards, on an installed app.
./gradlew installDebug --no-daemon
adb logcat -c

adb shell screenrecord --size 720x1280 --bit-rate 4000000 --time-limit 900 /sdcard/walkthrough.mp4 &
./gradlew connectedDebugAndroidTest --no-daemon
TEST_STATUS=$?
adb shell pkill -INT screenrecord
sleep 3

if adb shell pm list packages | grep -q "$PKG"; then
  for i in 1 2 3; do
    adb shell am force-stop "$PKG"
    sleep 1
    adb shell am start -W -n "$PKG/com.majek.hazmny.theme.HazmnyActivity" | tr -d '\r' >> perf/cold-start.txt
    sleep 1
  done
fi
adb shell dumpsys gfxinfo "$PKG" > perf/gfxinfo.txt
adb logcat -d -v time > perf/logcat.txt
adb pull /sdcard/Android/data/$PKG/files/shots ./shots
adb pull /sdcard/walkthrough.mp4 ./walkthrough.mp4
exit $TEST_STATUS
