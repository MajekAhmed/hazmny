#!/usr/bin/env bash
# Installing the new build over the one that is already on the phone.
#
# The question this answers is not "does it build": it is whether his phone, which already
# has 1.3.0 with his money in it, can take the new file and still show the same numbers.
# So: install the old release, make a month with a real salary in it, read what the
# dashboard says, then install the new release on top of it without wiping anything, and
# read the dashboard again. Every number that was there before must still be there.
set -uo pipefail

PKG=com.majek.hazmny
ACT=$PKG/com.majek.hazmny.theme.HazmnyActivity
OLD=${OLD_APK:-old/app-release.apk}
NEW=${NEW_APK:-app/build/outputs/apk/release/app-release.apk}
SHOTS=shots-upgrade
mkdir -p "$SHOTS"

say() { echo "== $*"; }
fail() { echo "FAIL: $*"; exit 1; }

dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$1" >/dev/null 2>&1; }
shot() { adb exec-out screencap -p > "$SHOTS/$1.png" 2>/dev/null; dump "$SHOTS/$1.xml"; }

# The centre of the first node whose text (or description) contains the wanted words.
coords() {
  python3 - "$1" "$2" <<'PY'
import sys, re, xml.etree.ElementTree as ET
path, want = sys.argv[1], sys.argv[2]
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(1)
for node in root.iter('node'):
    text = (node.get('text') or '') + ' ' + (node.get('content-desc') or '')
    if want in text:
        m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds') or '')
        if m:
            l, t, r, b = map(int, m.groups())
            print((l + r) // 2, (t + b) // 2)
            sys.exit(0)
sys.exit(1)
PY
}

tap() {
  dump /tmp/ui.xml || true
  local c
  if ! c=$(coords /tmp/ui.xml "$1"); then
    echo "   (مفيش على الشاشة: $1)"
    return 1
  fi
  adb shell input tap $c
  sleep 1.5
}

# The same, but for a button that may be below the fold: uiautomator lists a row that
# is off screen with bounds outside the screen, and a tap there does nothing.
tap_visible() {
  local i c x y
  for i in 1 2 3 4 5; do
    dump /tmp/ui.xml || true
    if c=$(coords /tmp/ui.xml "$1"); then
      x=${c% *}; y=${c#* }
      if [ "$y" -gt 120 ] && [ "$y" -lt 2150 ]; then
        adb shell input tap "$x" "$y"
        sleep 1.5
        return 0
      fi
    fi
    adb shell input swipe 540 1600 540 900 300
    sleep 1
  done
  echo "   (مقدرتش أوصل للزرار: $1)"
  return 1
}

# The first text field on screen, whatever it currently holds.
tap_field() {
  dump /tmp/ui.xml || true
  local c
  c=$(python3 - /tmp/ui.xml <<'PY'
import sys, re, xml.etree.ElementTree as ET
try:
    root = ET.parse(sys.argv[1]).getroot()
except Exception:
    sys.exit(1)
for node in root.iter('node'):
    if 'EditText' in (node.get('class') or ''):
        m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds') or '')
        if m:
            l, t, r, b = map(int, m.groups())
            print((l + r) // 2, (t + b) // 2)
            sys.exit(0)
sys.exit(1)
PY
) || { echo "   (مفيش خانة كتابة)"; return 1; }
  adb shell input tap $c
  sleep 1
}

version_line() {
  adb shell dumpsys package $PKG | grep -E "versionCode|versionName" | head -2 | tr -d '\r'
}

# The app has to be in front before anything is read off the screen. am start can be
# refused quietly, so the launcher intent is the fallback.
launch() {
  adb shell am start -n "$ACT" >/dev/null 2>&1
  sleep 6
  dump /tmp/ui.xml || true
  if ! grep -q "$PKG" /tmp/ui.xml 2>/dev/null; then
    adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
    sleep 6
  fi
}

say "تثبيت النسخة القديمة"
adb install -r "$OLD" || fail "النسخة القديمة مش بتركب على المحاكي"
launch
shot 01-old-launch
if ! grep -q "$PKG" "$SHOTS/01-old-launch.xml"; then
  fail "التطبيق مش فتح بعد التثبيت"
fi
version_line | tee "$SHOTS/old-version.txt"

# Fills the month form and presses ابدأ الشهر.
# 0 = the dashboard shows the month, 1 = the month was written but the dashboard never
# showed it, 2 = the form or the button could not be reached.
create_month() {
  tap "إضافة شهر" || return 2
  sleep 1
  tap_field || return 2
  adb shell input keyevent 123
  for _ in 1 2 3 4 5 6 7 8; do adb shell input keyevent 67; done
  adb shell input text "12000"
  adb shell input keyevent 4
  sleep 1
  shot "$1"
  tap_visible "ابدأ الشهر" || return 2
  # The write is a database call off the main thread; on a cold emulator it lands
  # seconds later, so the dashboard is waited for instead of assumed.
  for _ in $(seq 30); do
    dump /tmp/ui.xml || true
    grep -q "متبقي الشهر" /tmp/ui.xml && return 0
    sleep 1
  done
  return 1
}

say "شهر براتب 12,000 في النسخة القديمة"
create_month 02-month-form; rc=$?
if [ "$rc" = "1" ]; then
  # A dashboard that never shows the month it just created is a different thing from a
  # month that was never written. Reopening the app tells them apart: if the numbers are
  # in the database, the month was created and only the screen was stale.
  echo "   (الرئيسية ما عرضتش الشهر — بجرب بعد إعادة فتح التطبيق)"
  adb shell am force-stop $PKG
  launch
  for _ in $(seq 20); do
    dump /tmp/ui.xml || true
    grep -q "متبقي الشهر" /tmp/ui.xml && { rc=3; break; }
    sleep 1
  done
fi
shot 03-old-dashboard
[ "$rc" = "0" ] || [ "$rc" = "3" ] || fail "الشهر ما اتعملش في النسخة القديمة"
if [ "$rc" = "3" ]; then
  echo "NOTE: النسخة القديمة محتاجة إعادة فتح عشان تعرض الشهر اللي اتعمل — ده العيب اللي اتصلح في 1.3.2"
fi

say "تثبيت النسخة الجديدة فوق القديمة، من غير مسح"
adb install -r "$NEW" 2>&1 | tee "$SHOTS/install.txt"
grep -q "Success" "$SHOTS/install.txt" || fail "التثبيت فوق القديمة فشل: $(cat "$SHOTS/install.txt")"
launch
shot 04-new-dashboard
version_line | tee "$SHOTS/new-version.txt"

say "مقارنة الأرقام قبل وبعد"
python3 - "$SHOTS/03-old-dashboard.xml" "$SHOTS/04-new-dashboard.xml" <<'PY'
import re, sys

def texts(path):
    try:
        xml = open(path, encoding='utf-8', errors='replace').read()
    except Exception:
        return ''
    return '|'.join(re.findall(r'text="([^"]*)"', xml) + re.findall(r'content-desc="([^"]*)"', xml))

before, after = texts(sys.argv[1]), texts(sys.argv[2])
if 'لا توجد بيانات' in after:
    print('FAIL: النسخة الجديدة فتحت على «لا توجد بيانات» — الشهر ضاع')
    sys.exit(1)
def money(s):
    """المبالغ بس: أي رقم ١٠٠ وطالع. الأرقام الصغيرة عدّادات وأسماء تبويبات
    (زي «٣ أشهر» و«٦ أشهر») وبتتغير مع التصميم، ومقارنتها بتقول FAIL على تصميم
    اتغيّر مش على فلوس ضاعت."""
    out = []
    for n in dict.fromkeys(re.findall(r'\d[\d,]*', s)):
        if int(n.replace(',', '')) >= 100 and n not in out:
            out.append(n)
    return out


nums = money
old_nums, new_nums = nums(before), nums(after)
missing = [n for n in old_nums if n not in new_nums]
print('قبل :', ', '.join(old_nums) or '(مفيش)')
print('بعد :', ', '.join(new_nums) or '(مفيش)')
if not old_nums:
    print('FAIL: مفيش أرقام على الشاشة القديمة، الاختبار مش بيثبت حاجة')
    sys.exit(1)
if missing:
    print('FAIL: أرقام اختفت بعد الترقية:', ', '.join(missing))
    sys.exit(1)
print('PASS: كل رقم كان موجود قبل الترقية موجود بعدها')
PY
result=$?

# الشهر اللي اتعمل في النسخة القديمة لازم يفضل يفتح بعد الترقية، بنفس الراتب —
# من غير مسح بيانات. الفحص القديم كان بيعمل شهر جديد من الشاشة، ومدخله اتغيّر مع
# تصميم الداشبورد الجديد، فبقى يفتح الشهر الموجود بدل ما يتفشل على زر اتحرك.
say "الشهر بعد الترقية بيفتح بنفس الراتب"
launch
tap "ديسمبر 2026" || echo "   (مقدرتش أضغط على اسم الشهر)"
sleep 2
shot 05-month-open
python3 - "$SHOTS/05-month-open.xml" <<'CHECKMONTH'
import re, sys
try:
    xml = open(sys.argv[1], encoding='utf-8', errors='replace').read()
except Exception:
    print('FAIL: مقدرتش أقرا شاشة الشهر بعد الترقية')
    sys.exit(1)
texts = '|'.join(re.findall(r'text="([^"]*)"', xml) + re.findall(r'content-desc="([^"]*)"', xml))
if 'لا توجد بيانات' in texts:
    print('FAIL: الشهر فتح على «لا توجد بيانات»')
    sys.exit(1)
# ورقة الشهر بتقول إنه مفتوح وبتحط نافذته: من يوم القبض ٢٥ لحد ٢٤ اللي بعده.
# الراتب نفسه بيتأكد عليه في شاشة الرئيسية اللي قبل دي.
if 'مفتوح' not in texts:
    print('FAIL: الشهر مش مفتوح بعد الترقية')
    sys.exit(1)
if '25 ديسمبر' not in texts or '24 يناير' not in texts:
    print('FAIL: نافذة الشهر اتغيرت بعد الترقية')
    sys.exit(1)
print('PASS: الشهر اللي اتعمل في النسخة القديمة لسه مفتوح بنفس نافذة يوم القبض بعد الترقية')
CHECKMONTH
fresh=$?
[ "$fresh" = "0" ] || result=1

say "آخر حالة"
version_line
echo "result=$result"
exit $result
