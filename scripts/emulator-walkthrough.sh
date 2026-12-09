#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner's script hook, on a booted AVD.
# Kept in a file rather than inline in the workflow: the action passes the script to a
# shell as one string, and a multi-line inline block lost its newlines ("expecting done").
set +e
PKG=com.majek.hazmny.debug
mkdir -p perf shots

# The app is not installed until gradle does it, so the first pass installs it and only
# the test run counts; the cold start is measured afterwards, on an installed app.
./gradlew installDebug --no-daemon
adb logcat -c

# The two import files. One copy goes into the app's own private storage through
# run-as (adb cannot write Android/data on API 30), one into التنزيلات where the
# system picker can hand it to the app.
adb shell "run-as $PKG mkdir -p files/imports" >> perf/push.txt 2>&1
for f in fixtures/*.json; do
  [ -f "$f" ] || continue
  adb shell "run-as $PKG sh -c 'cat > files/imports/$(basename "$f")'" < "$f" >> perf/push.txt 2>&1
  adb push "$f" /storage/emulated/0/Download/ >> perf/push.txt 2>&1
done
adb shell "run-as $PKG ls -la files/imports" >> perf/push.txt 2>&1
adb shell ls -la /storage/emulated/0/Download >> perf/push.txt 2>&1

adb shell screenrecord --size 720x1280 --bit-rate 4000000 --time-limit 900 /storage/emulated/0/walkthrough.mp4 &
./gradlew connectedDebugAndroidTest --no-daemon
TEST_STATUS=$?
adb shell pkill -INT screenrecord
sleep 3

# Cold start, measured on an installed app.
adb shell pm list packages | grep -a "$PKG" > perf/packages.txt
for i in 1 2 3; do
  adb shell am force-stop "$PKG"
  sleep 1
  adb shell am start -W -n "$PKG/com.majek.hazmny.theme.HazmnyActivity" | tr -d '\r' >> perf/cold-start.txt
  sleep 1
done
adb shell dumpsys gfxinfo "$PKG" > perf/gfxinfo.txt
adb logcat -d -v time > perf/logcat.txt
adb shell "run-as $PKG ls -la files/shots" > perf/shots-listing.txt 2>&1

# Step images live in the app's private storage: one file at a time through run-as,
# because tar through the adb shell came back as garbage on this runner.
for name in $(adb shell "run-as $PKG ls files/shots" 2>/dev/null | tr -d '\r' | grep -E '\.(png|txt)$'); do
  adb exec-out run-as "$PKG" cat "files/shots/$name" > "shots/$name" 2>> perf/pull.txt
done
ls -la shots > perf/pulled.txt 2>&1

adb pull /storage/emulated/0/walkthrough.mp4 ./walkthrough.mp4 >> perf/pull.txt 2>&1
exit $TEST_STATUS
