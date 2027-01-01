#!/usr/bin/env bash
# Runs inside reactivecircus/android-emulator-runner's script hook, on a booted AVD.
# Two things, both measured: prove the emulator really booted and the app really opens,
# then run one short journey on it. Everything it learns is left in perf/ and shots/
# for the workflow to upload.
set -uo pipefail
PKG=com.majek.hazmny.debug
ACTIVITY="$PKG/com.majek.hazmny.theme.HazmnyActivity"
mkdir -p perf shots
: > perf/timing.txt

T0=$(date +%s)
adb wait-for-device
for _ in $(seq 1 300); do
  [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break
  sleep 2
done
BOOT=$(date +%s)
echo "boot_ready_seconds=$((BOOT - T0))" >> perf/timing.txt
adb shell getprop ro.build.version.sdk | tr -d '\r' > perf/sdk.txt
adb shell getprop ro.product.cpu.abi | tr -d '\r' > perf/abi.txt
adb shell getprop ro.kernel.qemu | tr -d '\r' > perf/qemu.txt
# A boot that never finished still answers adb: the property is the proof, not the exit code.
grep -q '^1$' <(adb shell getprop sys.boot_completed | tr -d '\r') && echo "boot_completed=1" >> perf/timing.txt \
  || echo "boot_completed=0" >> perf/timing.txt

adb install -r -t app/build/outputs/apk/debug/app-debug.apk > perf/install.txt 2>&1
INST=$(date +%s)
echo "install_seconds=$((INST - BOOT))" >> perf/timing.txt
adb shell pm list packages | grep -a hazmny > perf/packages.txt

adb logcat -c
adb shell am start -W -n "$ACTIVITY" | tr -d '\r' > perf/launch.txt
sleep 8
PID=$(adb shell pidof "$PKG" | tr -d '\r')
echo "pid=$PID" >> perf/launch.txt
echo "launch_seconds=$(( $(date +%s) - INST ))" >> perf/timing.txt
adb exec-out screencap -p > shots/app-open.png
adb shell dumpsys window | grep -a -E "mCurrentFocus|mFocusedApp" | tr -d '\r' > perf/focus.txt
adb logcat -d -v time > perf/logcat.txt
echo "fatal_exceptions=$(grep -c 'FATAL EXCEPTION' perf/logcat.txt)" >> perf/timing.txt

J0=$(date +%s)
./gradlew connectedDebugAndroidTest --no-daemon \
  -Pandroid.testInstrumentationRunnerArguments.class=com.majek.hazmny.LiveWalkthroughTest#s_smallJourneyInstallmentAddedAndMarkedPaid \
  > perf/journey.txt 2>&1
JOURNEY=$?
echo "journey_seconds=$(( $(date +%s) - J0 ))" >> perf/timing.txt
echo "journey_exit=$JOURNEY" >> perf/timing.txt

# The test publishes every step picture to التنزيلات through MediaStore, which outlives
# the run; gradle uninstalls the app and its own files go with it.
adb pull /storage/emulated/0/Download/hazmny-shots/. shots/ >> perf/pull.txt 2>&1
ls -la shots > perf/shots-listing.txt 2>&1
adb logcat -d -v time > perf/logcat-after-journey.txt

cat perf/timing.txt
[ -n "$PID" ] || { echo "التطبيق مش شغال بعد الإقلاع" >&2; exit 1; }
[ "$(grep -c 'FATAL EXCEPTION' perf/logcat.txt)" = "0" ] || { echo "فيه crash في اللوج" >&2; exit 1; }
exit "$JOURNEY"
