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

# Gradle uninstalls the app when the run ends, so its own files are gone by now. The
# tests also publish every step image to التنزيلات through MediaStore, which survives.
adb pull /storage/emulated/0/Download/hazmny-shots/. shots/ >> perf/pull.txt 2>&1
adb shell ls -la /storage/emulated/0/Download/hazmny-shots > perf/media-shots.txt 2>&1
# And the app's own copy, in case the run stopped before anything was published.
for name in $(adb shell "run-as $PKG ls files/shots" 2>/dev/null | tr -d '\r' | grep -E '\.(png|txt)$'); do
  adb exec-out run-as "$PKG" cat "files/shots/$name" > "shots/$name" 2>> perf/pull.txt
done
ls -la shots > perf/pulled.txt 2>&1

adb pull /storage/emulated/0/walkthrough.mp4 ./walkthrough.mp4 >> perf/pull.txt 2>&1

# ---------------------------------------------------------------------------------------
# الرئيسية صفحة واحدة: الجولة بتصوّر الشاشة عند كل خطوة سكرول (dashboard-page-NN.png)،
# واللحام هنا. مش بنفترض مسافة السكرول: بناخد شريط من أول الصورة اللي بعدها وبنلاقيه
# في الصورة اللي قبلها بـcompare -subimage-search، والفرق هو المسافة الحقيقية اللي
# القايمة اتحركتها. لو اللحام مااتلقاش، الصورة بتتضاف كاملة وبيتكتب تحذير في اللوج.
stitch_dashboard() {
  local pages=(shots/dashboard-page-*.png)
  if [ ${#pages[@]} -lt 2 ]; then
    echo "مفيش صفحات كفاية للحام (${#pages[@]})" > perf/stitch.txt
    return 0
  fi
  local out=shots/dashboard-full-page.png
  cp "${pages[0]}" "$out"
  local i offset strip height
  for ((i = 1; i < ${#pages[@]}; i++)); do
    local next="${pages[$i]}"
    strip=/tmp/strip.png
    convert "$next" -crop "x160+0+0" +repage "$strip" 2>>perf/stitch.txt
    offset=$(compare -metric RMSE -subimage-search "$out" "$strip" /tmp/stitch-diff.png 2>&1 |
      sed -E 's/.*@ ([0-9]+),([0-9]+).*/\2/')
    if [ -z "$offset" ]; then
      echo "لحام $i: مفيش تطابق، الصفحة اتضافت كاملة" >> perf/stitch.txt
      convert "$out" "$next" -append "$out"
      continue
    fi
    height=$(identify -format "%h" "$out")
    if [ "$offset" -le 0 ] || [ "$offset" -ge "$height" ]; then
      echo "لحام $i: إزاحة غريبة ($offset من $height)، الصفحة اتضافت كاملة" >> perf/stitch.txt
      convert "$out" "$next" -append "$out"
      continue
    fi
    echo "لحام $i: القايمة اتحركت $offset بكسل" >> perf/stitch.txt
    convert "$out" -crop "x${offset}+0+0" +repage /tmp/stitch-top.png
    convert /tmp/stitch-top.png "$next" -append "$out"
  done
  identify "$out" >> perf/stitch.txt 2>&1
}
if command -v convert >/dev/null 2>&1; then
  stitch_dashboard
else
  echo "مفيش ImageMagick على الرانر" > perf/stitch.txt
fi

exit $TEST_STATUS
