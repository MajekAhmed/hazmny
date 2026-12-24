#!/usr/bin/env bash
# Installing the new build over the one that is already on the phone.
#
# The question this answers is not "does it build": it is whether his phone, which already
# has 1.3.0 with his money in it, can take the new file and still show the same numbers.
# So: install the old release, make a month with a real salary in it, read what the
# dashboard says, then install the new release on top of it without wiping anything, and
# read the dashboard again. Every figure that is his money must still be there, the schema
# version it was stamped with is printed before and after, and the row count of every table
# is compared table by table. It also installs the same version over itself, which is how
# the build he gets from dev lands on the copy he already has.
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

# What Room actually wrote on the device: the schema version it stamped on the file and how
# many rows of his money are in it. This is what tells an upgrade apart from a fresh install:
# the same file, carried forward, with his rows still inside.
pull_db() {
  local name="$1"
  local dir="/data/data/$PKG/databases"
  adb shell am force-stop "$PKG" >/dev/null 2>&1
  rm -f "$SHOTS/db-$name.sqlite" "$SHOTS/db-$name.sqlite-wal" "$SHOTS/db-$name.sqlite-shm"
  # The release APK is not debuggable, so run-as cannot read its data directory. adb root
  # can, on the emulator image this runs on - and it has to be waited for, or the cat runs
  # against a dead adbd and writes an error message into the file.
  adb root >/dev/null 2>&1 || true
  adb wait-for-device
  sleep 3
  adb exec-out "cat $dir/hazmny_database" > "$SHOTS/db-$name.sqlite" 2>/dev/null || true
  if [ ! -s "$SHOTS/db-$name.sqlite" ] || ! head -c 15 "$SHOTS/db-$name.sqlite" | grep -q "SQLite format 3"; then
    # A non-debuggable build on an image without root: try run-as anyway before giving up.
    adb exec-out run-as "$PKG" cat databases/hazmny_database > "$SHOTS/db-$name.sqlite" 2>/dev/null || true
  fi
  if [ ! -s "$SHOTS/db-$name.sqlite" ] || ! head -c 15 "$SHOTS/db-$name.sqlite" | grep -q "SQLite format 3"; then
    echo "   أول بايتات الملف: $(head -c 80 "$SHOTS/db-$name.sqlite" | tr -d '\0' | head -1)"
    fail "الملف اللي اتسحب مش قاعدة بيانات ($name)"
  fi
  # Room writes with WAL: the newest rows can still be in the -wal file, so it travels too.
  adb exec-out "cat $dir/hazmny_database-wal" > "$SHOTS/db-$name.sqlite-wal" 2>/dev/null || true
  adb exec-out "cat $dir/hazmny_database-shm" > "$SHOTS/db-$name.sqlite-shm" 2>/dev/null || true
  python3 - "$SHOTS/db-$name.sqlite" <<'PYDB' | tee "$SHOTS/db-$name.txt"
import sqlite3, sys
db = sqlite3.connect(sys.argv[1])
print("user_version:", db.execute("PRAGMA user_version").fetchone()[0])
for table in ("Month", "MonthEnvelope", "Envelope", "EnvelopeEntry", "EnvelopeItem",
              "ExtraExpense", "MonthOnlinePayment"):
    try:
        print(table + ":", db.execute("SELECT COUNT(*) FROM " + table).fetchone()[0])
    except Exception as error:
        print(table + ": -", error)
PYDB
}

# A row count out of the dump above, or -1 when the table is not there.
row_count() {
  awk -v t="$2" '$1 == t":" { print $2 }' "$SHOTS/db-$1.txt" | head -1 | grep -E '^[0-9]+$' || echo -1
}

schema_version() {
  awk '/^user_version:/ { print $2 }' "$SHOTS/db-$1.txt" | head -1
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
  # 1.3.0 opens the month with one button, «ابدأ الشهر». 1.7.0 opens it as four steps, each
  # with «التالي» and the last one with «يلا نشوف التطبيق», so the button the old harness
  # waited for does not exist any more.
  dump /tmp/ui.xml || true
  if grep -q "خطوة" /tmp/ui.xml; then
    local stepped=0
    for _ in 1 2 3 4 5; do
      tap_visible "التالي" || break
      stepped=$((stepped + 1))
    done
    tap_visible "يلا نشوف التطبيق" || true
    [ "$stepped" -ge 1 ] || return 2
  else
    tap_visible "ابدأ الشهر" || return 2
  fi
  # The write is a database call off the main thread; on a cold emulator it lands
  # seconds later, so the dashboard is waited for instead of assumed.
  for _ in $(seq 30); do
    dump /tmp/ui.xml || true
    grep -q "المتاح للصرف\|متبقي الشهر" /tmp/ui.xml && return 0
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

say "قاعدة البيانات قبل الترقية"
pull_db before
adb shell am start -n "$ACT" >/dev/null 2>&1
sleep 4

say "تثبيت النسخة الجديدة فوق القديمة، من غير مسح"
adb install -r "$NEW" 2>&1 | tee "$SHOTS/install.txt"
grep -q "Success" "$SHOTS/install.txt" || fail "التثبيت فوق القديمة فشل: $(cat "$SHOTS/install.txt")"
launch
shot 04-new-dashboard
version_line | tee "$SHOTS/new-version.txt"

say "قاعدة البيانات بعد الترقية"
pull_db after
before_schema=$(schema_version before)
after_schema=$(schema_version after)
echo "   المخطط: $before_schema → $after_schema"
[ -n "$before_schema" ] && [ -n "$after_schema" ] || fail "مقدرتش أقرا إصدار المخطط"
[ "$after_schema" -gt "$before_schema" ] || fail "المخطط ماترقّاش: $before_schema → $after_schema (يعني ده تركيب جديد مش ترقية)"
for table in Month EnvelopeEntry MonthEnvelope Envelope MonthOnlinePayment ExtraExpense EnvelopeItem; do
  b=$(row_count before "$table"); a=$(row_count after "$table")
  echo "   $table: $b → $a"
  if [ "$b" -ge 0 ] && [ "$a" -lt "$b" ]; then
    fail "صفوف $table قلت بعد الترقية: $b → $a"
  fi
done

# The case that matters for how he works now: the same build going on top of the same
# versionCode, so he can take a new APK after every change without losing anything.
say "نفس الإصدار فوق نفسه، من غير مسح"
installed_code() {
  adb shell dumpsys package "$PKG" | awk -F= '/versionCode=/ { print $2 }' | head -1 | awk '{ print $1 }'
}
code_before=$(installed_code)
echo "   versionCode قبل: $code_before"
adb install -r "$NEW" 2>&1 | tee "$SHOTS/install-same.txt"
grep -q "Success" "$SHOTS/install-same.txt" || fail "تركيب نفس الإصدار فوق نفسه فشل: $(cat "$SHOTS/install-same.txt")"
code_after=$(installed_code)
echo "   versionCode بعد: $code_after"
[ "$code_before" = "$code_after" ] || fail "الإصدار اتغيّر: $code_before → $code_after"
launch
sleep 4
shot 05-same-version-dashboard
pull_db same
same_schema=$(schema_version same)
echo "   المخطط بعد تركيب نفس الإصدار: $same_schema"
[ "$same_schema" = "$after_schema" ] || fail "المخطط اتغيّر مع تركيب نفس الإصدار: $after_schema → $same_schema"
for table in Month EnvelopeEntry MonthEnvelope Envelope MonthOnlinePayment ExtraExpense EnvelopeItem; do
  a=$(row_count after "$table"); c=$(row_count same "$table")
  echo "   $table: $a → $c"
  [ "$a" = "$c" ] || fail "صفوف $table اتغيّرت مع تركيب نفس الإصدار: $a → $c"
done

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

# The figures that are his money, plus the year and the payday: 12,000 / 2026 / 25.
# The count of every number on the screen is not a fair test between two designs - the
# dashboard was rebuilt between 1.3.0 and 1.7.0, so its chips («٣ أشهر», «٦ أشهر») and its
# counters («1 من 5») are different by design. What must not change is the money.
money = lambda s: [n for n in dict.fromkeys(re.findall(r'\d{1,3}(?:,\d{3})+|\d{4}', s))]
payday = lambda s: re.search(r'يوم القبض\s*(\d{1,2})', s)
old_money, new_money = money(before), money(after)
missing = [n for n in old_money if n not in new_money]
print('فلوس قبل:', ', '.join(old_money) or '(مفيش)')
print('فلوس بعد:', ', '.join(new_money) or '(مفيش)')
if not old_money:
    print('FAIL: مفيش أرقام فلوس على الشاشة القديمة، الاختبار مش بيثبت حاجة')
    sys.exit(1)
if missing:
    print('FAIL: أرقام فلوس اختفت بعد الترقية:', ', '.join(missing))
    sys.exit(1)
old_pay, new_pay = payday(before), payday(after)
print('يوم القبض قبل:', old_pay.group(1) if old_pay else '(مفيش)', '— بعد:',
      new_pay.group(1) if new_pay else '(مفيش)')
if old_pay and (not new_pay or old_pay.group(1) != new_pay.group(1)):
    print('FAIL: يوم القبض اتغير بعد الترقية')
    sys.exit(1)
print('PASS: الفلوس اللي كانت على الشاشة قبل الترقية زيها بعدها، ويوم القبض ما اتغيرش')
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
