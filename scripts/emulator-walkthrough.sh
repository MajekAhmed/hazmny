#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner's script hook, on a booted AVD.
# Kept in a file rather than inline in the workflow: the action passes the script to a
# shell as one string, and a multi-line inline block lost its newlines ("expecting done").
set +e
PKG=com.majek.hazmny.debug
# The emulated volume, not /sdcard: adb could not stat /sdcard paths on this runner.
EXT=/storage/emulated/0/Android/data/$PKG/files
mkdir -p perf shots

# The app is not installed until gradle does it, so the first pass installs it and only
# the test run counts; the cold start is measured afterwards, on an installed app.
./gradlew installDebug --no-daemon
adb logcat -c

# The two import files: one copy where the instrumented test reads it straight from
# storage, one in التنزيلات where the system picker can hand it to the app.
adb shell mkdir -p "$EXT/imports" /storage/emulated/0/Download
for f in fixtures/*.json; do
  [ -f "$f" ] || continue
  adb push "$f" "$EXT/imports/" >> perf/push.txt 2>&1
  adb push "$f" /storage/emulated/0/Download/ >> perf/push.txt 2>&1
done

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

# Where the images actually are, so a failed pull is diagnosable from the artifact.
{
  adb shell ls -la /storage/emulated/0
  adb shell ls -la "$EXT"
  adb shell ls -la "$EXT/shots"
} > perf/ls.txt 2>&1

# Step images. The app writes them to its external files dir and mirrors them into its
# internal one, because adb could not read the shared volume on this runner.
rm -rf shots-ext
adb pull "$EXT/shots" shots-ext >> perf/pull.txt 2>&1
if [ -d shots-ext ] && [ -n "$(ls -A shots-ext 2>/dev/null)" ]; then
  cp -r shots-ext/. shots/
else
  adb exec-out run-as "$PKG" tar -cf - -C files shots > shots.tar 2>> perf/pull.txt
  tar -xf shots.tar >> perf/pull.txt 2>&1
  [ -d shots ] && cp -r shots/. shots/ 2>/dev/null
fi
adb pull /storage/emulated/0/walkthrough.mp4 ./walkthrough.mp4 >> perf/pull.txt 2>&1
exit $TEST_STATUS
