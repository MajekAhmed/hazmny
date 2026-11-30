# Floorplan — خريطة بنية مشروع حزمنى (Hazmny)

> هذه الخريطة تُراجع قبل أي تغيير كبير في الكود، وفقًا لـ `AGENTS.md §2.1`.
> آخر تحديث: 2026-11-30 (بعد تثبيت سكيما Room v1 ومحرّك الشهر).

## جذر المستودع
```
Hazmny/                          # جذر مشروع Android Studio
├── .gitignore                   # تجاهل ملفات البناء والأسرار
├── .gitattributes               # توحيد نهايات السطور (LF / CRLF للـ .bat)
├── .editorconfig                # إعدادات التنسيق (4 مسافات، UTF-8، قواعد ktlint)
├── AGENTS.md                    # قواعد وكلاء الذكاء الاصطناعي (ملزم)
├── BRAND.md                     # الهوية البصرية (ألوان، لوجو، خطوط)
├── CHANGELOG.md                 # سجل إصدارات التطبيق
├── DESIGN.md                    # مواصفات واجهة المستخدم وتجربة المستخدم
├── PROJECT.md                   # مصدر الحقيقة للمنتج (قاعدة بيانات، شاشات، سيناريوهات)
├── ROADMAP.md                   # خارطة الطريق (10 مراحل حزمنى الحقيقية)
├── STATUS.md                    # سجل التقدم الحي (يُحدث في كل جلسة)
├── build.gradle.kts             # إعدادات البناء على مستوى المشروع
├── settings.gradle.kts          # تعريف الوحدات (modules)
├── gradle.properties            # خصائص Gradle (ذاكرة، ترميز)
├── detekt.yml                   # إعدادات أداة Detekt لجودة الكود
├── gradle/
│   ├── libs.versions.toml       # إصدارات المكتبات والإضافات (Version Catalog)
│   └── wrapper/
│       └── gradle-wrapper.properties
├── .github/
│   └── workflows/
│       └── ci.yml               # مسار التكامل المستمر (Spotless + Detekt + Unit Tests + APK)
├── design/
│   └── figma/                   # خريطة التنقل + 9 شاشات SVG + سكربت التوليد ودليل Figma
├── floorplan/
│   └── map.md                   # هذا الملف — خريطة المشروع وقاعدة البيانات
├── images/                      # صور التوثيق والشعارات
└── app/                         # وحدة التطبيق الرئيسية
```

## وحدة التطبيق (`app/`)
```
app/
├── build.gradle.kts               # إعدادات بناء التطبيق (Compose، Room، Spotless، Detekt، اختبار)
├── proguard-rules.pro             # إعدادات تقليل حجم الكود
├── schemas/
│   └── com.majek.hazmny.data.database.AppDatabase/
│       └── 1.json                 # سكيما Room v1 المصدرة للمراجعة والهجرات
└── src/
    ├── main/
    │   ├── AndroidManifest.xml    # مانيفست التطبيق (HazmnyApp، دعم RTL، الثيم)
    │   ├── java/com/majek/hazmny/
    │   │   ├── HazmnyApp.kt       # نقطة دخول التطبيق (زرع DemoData في debug فقط)
    │   │   ├── data/
    │   │   │   ├── database/
    │   │   │   │   ├── AppDatabase.kt              # قاعدة بيانات Room v1 + TypeConverters
    │   │   │   │   ├── entities/                   # كيانات Room (7 جداول + HazmnyTypeConverters)
    │   │   │   │   │   ├── Month.kt
    │   │   │   │   │   ├── OnlineObligation.kt
    │   │   │   │   │   ├── MonthOnlinePayment.kt
    │   │   │   │   │   ├── Envelope.kt
    │   │   │   │   │   ├── MonthEnvelope.kt
    │   │   │   │   │   ├── EnvelopeEntry.kt
    │   │   │   │   │   └── ExtraExpense.kt
    │   │   │   │   └── dao/                        # واجهات الوصول للبيانات (7 DAOs)
    │   │   │   │       ├── MonthDao.kt
    │   │   │       ├── OnlineObligationDao.kt
    │   │   │       ├── MonthOnlinePaymentDao.kt
    │   │   │       ├── EnvelopeDao.kt
    │   │   │       ├── MonthEnvelopeDao.kt
    │   │   │       ├── EnvelopeEntryDao.kt
    │   │   │       └── ExtraExpenseDao.kt
    │   │   │   ├── demo/
    │   │   │   │   └── DemoData.kt                 # بيانات تجريبية من شيت المالك (debug فقط)
    │   │   │   └── repository/
    │   │   │       └── HazmnyRepository.kt         # مصدر الحقيقة الواحدة ومحرّك الشهر
    │   │   ├── domain/                             # نماذج وحالات الاستخدام (للمراحل القادمة)
    │   │   ├── ui/                                 # شاشات التطبيق (9 شاشات، مراحل 5–10)
    │   │   ├── navigation/
    │   │   │   └── NavGraph.kt                     # 9 مسارات + شريط التنقل السفلي
    │   │   └── theme/                              # ثيم Compose Material 3
    │   │       ├── HazmnyActivity.kt               # النشاط الرئيسي
    │   │       ├── Theme.kt
    │   │       ├── Color.kt
    │   │       └── Type.kt
    │   └── res/
    │       ├── values/                             # strings.xml (إنجليزي) + colors + themes
    │       ├── values-ar/                          # strings.xml (عربي RTL)
    │       └── values-night/                       # ألوان الوضع الداكن
    ├── test/
    │   └── java/com/majek/hazmny/data/
    │       ├── database/MonthDaoTest.kt            # اختبارات JVM لقواعد التاريخ والمال
    │       ├── demo/DemoDataTest.kt                # اختبارات أرقام شيت المالك التجريبية
    │       └── repository/HazmnyRepositoryTest.kt  # اختبارات وحدة MockK لمنطق Repository
    └── androidTest/
        └── java/com/majek/hazmny/data/
            └── HazmnyDatabaseTest.kt               # اختبارات تكامل Room + محرّك الشهر على SQLite
```

## قاعدة البيانات (Room v1 — `app/schemas/.../1.json`)

### العلاقات (ERD)
```
Month ──(1:N, CASCADE)──► MonthOnlinePayment ◄──(N:1, CASCADE)── OnlineObligation
Month ──(1:N, CASCADE)──► MonthEnvelope      ◄──(N:1, CASCADE)── Envelope
MonthEnvelope ──(1:N, CASCADE)──► EnvelopeEntry
Month ──(1:N, CASCADE)──► ExtraExpense
```

### الجداول والأعمدة (`snake_case`)، المفاتيح الأجنبية، والفهارس

| الجدول | الأعمدة (`snake_case`) | المفاتيح الأجنبية (FK) | الفهارس (Indices) |
|--------|------------------------|------------------------|-------------------|
| `Month` | `id` (PK), `month`, `year`, `salary_amount`, `salary_day`, `is_closed`, `created_at`, `updated_at` | — | `UNIQUE(month, year)` |
| `OnlineObligation` | `id` (PK), `name`, `amount`, `category`, `payment_tool`, `start_date`, `end_date`, `priority`, `is_active`, `created_at`, `updated_at`, `deleted_at` | — | `INDEX(is_active)`, `INDEX(deleted_at)` |
| `MonthOnlinePayment` | `id` (PK), `month_id`, `obligation_id`, `amount_paid`, `is_paid`, `paid_date`, `created_at`, `updated_at` | `month_id → Month(id)` CASCADE<br>`obligation_id → OnlineObligation(id)` CASCADE | `INDEX(month_id)`, `INDEX(obligation_id)`, `UNIQUE(month_id, obligation_id)` |
| `Envelope` | `id` (PK), `name`, `sort_order`, `is_active`, `created_at`, `updated_at`, `deleted_at` | — | — |
| `MonthEnvelope` | `id` (PK), `month_id`, `envelope_id`, `allocated_amount`, `created_at`, `updated_at` | `month_id → Month(id)` CASCADE<br>`envelope_id → Envelope(id)` CASCADE | `INDEX(month_id)`, `INDEX(envelope_id)`, `UNIQUE(month_id, envelope_id)` |
| `EnvelopeEntry` | `id` (PK), `month_envelope_id`, `description`, `amount`, `date`, `created_at`, `updated_at`, `deleted_at` | `month_envelope_id → MonthEnvelope(id)` CASCADE | `INDEX(month_envelope_id)`, `INDEX(date)` |
| `ExtraExpense` | `id` (PK), `month_id`, `description`, `amount`, `date`, `created_at`, `updated_at`, `deleted_at` | `month_id → Month(id)` CASCADE | `INDEX(month_id)`, `INDEX(date)` |

### قواعد البيانات والأعمال (Data & Business Rules)
- **المبالغ النقدية:** كل المبالغ تُخزن كـ `Long` بأصغر وحدة نقدية (القرش: 1 جنيه = 100 قرش) — ممنوع `Float`/`Double`.
- **الحذف الناعم (Soft Delete):** `Envelope`، `OnlineObligation`، `EnvelopeEntry`، و`ExtraExpense` لا تُحذف فعليًا؛ تُعلّم عبر `deleted_at`.
- **حماية الشهور المقفولة:** عندما `Month.is_closed = 1`، يرفض `HazmnyRepository` كل عمليات التعديل (إضافة/حذف مصروف، تعديل مخصص ظرف، تبديل دفع أون لاين، أو تعديل الراتب).
- **نسخ الشهر الجديد:** `createMonth()` ينشئ صف `Month`، ينسخ مخصصات الأظرف النشطة من الشهر السابق، ويولّد `MonthOnlinePayment` غير مدفوعة لكل التزام نشط لم ينتهِ قبل بداية الشهر (`end_date == null || end_date >= monthStart`).
- **التوثيق والهجرات:** أي تعديل مستقبلي على السكيما يتم عبر `Migration` موثقة مع تحديث `app/schemas`.

## فروع Git وتدفق العمل
- **`main`**: فرع النشر (production) — يُدمج إليه فقط بعد نجاح الاختبارات وجودة الكود (ممنوع الكوميت المباشر).
- **`div`**: فرع التطوير (development) — العمل اليومي أو الدمج من فروع `feature/*`.
- **قبل كل كوميت:** `./gradlew spotlessCheck detekt testDebugUnitTest --no-daemon`.
- **أدوات الجودة المفعلة:** Spotless (ktlint) + Detekt + JUnit 4 + MockK + Room `androidTest` + GitHub Actions CI.
