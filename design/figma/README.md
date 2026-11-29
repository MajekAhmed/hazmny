# تصميم الواجهات — جاهز لـ Figma

هذا المجلد يحتوي **10 ملفات SVG** قابلة للاستيراد مباشرة في Figma:

| الملف | الشاشة |
|---|---|
| `00-navigation-map.svg` | خريطة التنقل بين كل الشاشات (الروابط) |
| `screens/01-dashboard.svg` | الرئيسية |
| `screens/02-month-setup.svg` | إعداد الشهر |
| `screens/03-envelopes.svg` | الأظرف |
| `screens/04-envelope-detail.svg` | تفاصيل الظرف |
| `screens/05-online.svg` | الأون لاين |
| `screens/06-installments.svg` | الأقساط |
| `screens/07-extra.svg` | مصاريف إضافية |
| `screens/08-history.svg` | التاريخ |
| `screens/09-settings.svg` | الإعدادات |

المقاسات: **390 × 844** (iPhone 14 / Pixel قياسي). الاتجاه: **عربي RTL**.
كل الألوان والنصوص مأخوذة من `PROJECT.md` و`BRAND.md`، والأرقام أمثلة توضيحية فقط.

> ملاحظة: الشاشات عندها ألوان الهوية فعليًا، لكنها **بلا تفاصيل بصرية نهائية** (لا رسومات/صور). الهدف أن تكون أساسًا تبنوا عليه، لا تصميمًا نهائيًا.

---

## 1) الاستيراد في Figma

### الطريقة الأسرع (سحب وإفلات)
1. افتح ملف Figma جديد.
2. اسحب ملفات `screens/*.svg` من مستكشف Windows إلى الـ Canvas مرة واحدة.
3. كل ملف يظهر كطبقة (Group). حددها ثم **Right click → Frame selection** (`Ctrl+Alt+G`) ليصبح إطارًا بمقاس 390×844.
4. سمّ الإطارات بنفس أسماء الشاشات أعلاه.

### طريقة أنظف (صفحة لكل شاشة)
1. في Figma: `File → New` ثم أنشئ **Pages** بأسماء: `01 Dashboard` … `09 Settings` و`00 Flow`.
2. في كل صفحة: `File → Place image` واختر الـ SVG الخاص بالشاشة.
3. ضع الإطار في (0,0) واضبط المقاس على 390×844.

### الخط
الملفات تستخدم خط **Cairo** أولًا ثم بدائل النظام.
- نزّل Cairo من Google Fonts وثبّته على ويندوز قبل الاستيراد، لتظهر النصوص بنفس الشكل.
- لو لم يكن مثبتًا، Figma سيبحث عن بديل وقد تتغيّر المسافات قليلًا (النص يبقى قابلًا للتحرير لأنه ليس صورة).

---

## 2) ربط الشاشات (Prototype)

بعد الاستيراد، حوّل كل SVG إلى Frame ثم اربط النسخ كالتالي.
حدد العنصر → `Prototype` (يمين الشاشة) → `+` بجانب **On tap** → اختر `Navigate to` → الشاشة.

| من | العنصر | إلى | الحركة |
|---|---|---|---|
| Dashboard | شريط سفلي: الأظرف | Envelopes | Smart animate / Dissolve |
| Dashboard | شريط سفلي: الأون لاين | Online | Dissolve |
| Dashboard | شريط سفلي: التاريخ | History | Dissolve |
| Dashboard | أيقونة الترس (أعلى) | Settings | Move in (من اليسار) |
| Dashboard | زر `+` العائم | Month Setup | Move in (من الأسفل) |
| Dashboard | بطاقة «المتبقي» | Extra | Dissolve *(مقترح — يحتاج تأكيد)* |
| Dashboard | بطاقة «أون لاين» | Installments | Dissolve *(مقترح — يحتاج تأكيد)* |
| Dashboard | أي صف ظرف | Envelope Detail | Push (من اليمين) |
| Envelopes | أي صف ظرف | Envelope Detail | Push |
| Envelope Detail | زر الرجوع (أعلى يسار) | Envelopes | Push (عودة) |
| Envelope Detail | زر «إضافة مصروف» | (Bottom Sheet — لاحقًا) | Move in (من الأسفل) |
| History | أي شهر مغلق | History Detail (نسخة للقراءة فقط) | Push |
| Settings | «إدارة الأظرف» | Envelopes | Dissolve |
| Settings | «الالتزامات أون لاين» | Online | Dissolve |
| Month Setup | «ابدأ الشهر» | Dashboard | Move in (من الأسفل) |

**الإعدادات المقترحة للـ Prototype:**
- Device: `iPhone 14` (390×844)
- Overflow: `Vertical scrolling` على شاشات القوائم
- Starting frame: `01 Dashboard`

---

## 3) خريطة التنقل (الصورة الكاملة)

`00-navigation-map.svg` مرسوم فيها:

- **خط متصل** = تنقّل أساسي (شريط سفلي / زر رجوع)
- **خط متقطع** = وصول ثانوي (بطاقة أو زر عائم)
- `*` = رابط **مقترح** لم يُحسم في `PROJECT.md` بعد (الوصول لشاشتي الأقساط والمصاريف الإضافية)

الروابط المعتمدة في المشروع (من `PROJECT.md` §6):
```
Dashboard → Month Setup   (FAB أو أول فتح للشهر)
Dashboard → Envelope Detail (الضغط على ظرف)
Dashboard → Online        (شريط سفلي)
Dashboard → History       (شريط سفلي)
Envelope Detail → Add Expense Sheet (FAB)
History → شهر سابق (قراءة فقط)
أي شاشة → Settings        (أيقونة الإعدادات)
```

---

## 4) إعادة التوليد

الملفات مولّدة من سكربت واحد، فأي تعديل على النصوص أو الألوان يتعمل في مكان واحد:

```powershell
cd design\figma
python generate_screens.py
```

- الألوان والخطوط: أعلى `generate_screens.py`
- محتوى كل شاشة: دالة `screen_*` الخاصة بها
- الإخراج: `screens/*.svg` + `00-navigation-map.svg`

بعد أي تعديل، أعد استيراد الملف المتغيّر فقط (Figma يستبدل الطبقة المحددة عند `Place image`).

---

## 5) علاقة التصميم بالتطبيق

شاشات الأندرويد الحالية في `app/src/main/java/com/majek/hazmny/` تعرض **هيكل التنقل فقط** (شريط سفلي + 9 مسارات + حالات «قيد التطوير»).
هذه الملفات هي المرجع البصري الذي ستُبنى عليه الشاشات الحقيقية، بنفس رموز الألوان الموجودة في `theme/Color.kt`.
