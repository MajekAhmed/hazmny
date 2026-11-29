# Floorplan — خريطة بنية مشروع حزمنى (Hazmny)

> هذه الخريطة تُراجع قبل أي تغيير كبير في الكود، وفقًا لـ AGENTS.md §2.1.

## جذر المستودع
```
Hazmny/                          # جذر مشروع Android Studio
├── .gitignore                   # تجاهل ملفات البناء والس secrets
├── .editorconfig                # إعدادات التنسيق (مسافات، ترميز)
├── AGENTS.md                    # قواعد وكلاء الذكاء الاصطناعي (ملزم)
├── BRAND.md                     # الهوية البصرية (ألوان، لوجو، خطوط)
├── CHANGELOG.md                 # سجل إصدارات التطبيق
├── DESIGN.md                    # مواصفات واجهة المستخدم وتجربة المستخدم
├── PROJECT.md                   # مصدر الحقيقة للمنتج (قاعدة بيانات، شاشات، سيناريوهات)
├── ROADMAP.md                   # خارطة الطريق (10 مراحل)
├── STATUS.md                    # سجل التقدم الحي (يُحدث في كل جلسة)
├── build.gradle.kts             # إعدادات البناء على مستوى المشروع
├── settings.gradle.kts          # تعريف الوحدات (modules)
├── gradle.properties            # خصائص Gradle (ذاكرة، ترميز)
├── detekt.yml                   # إعدادات أداة Detekt لجودة الكود
├── gradle/
│   ├── libs.versions.toml       # إصدارات المكتبات (Version Catalog)
│   └── wrapper/
│       └── gradle-wrapper.properties
├── .github/
│   └── workflows/
│       └── ci.yml               # مسار التكامل والنشر المستمر (GitHub Actions)
├── floorplan/
│   └── map.md                   # هذا الملف — خريطة المشروع
├── images/                      # صور التوثيق والشعارات
└── app/                         # وحدة التطبيق الرئيسية
```

## وحدة التطبيق (app/)
```
app/
├── build.gradle.kts               # إعدادات بناء التطبيق (Compose، Room، اختبار)
├── proguard-rules.pro             # إعدادات تقليل حجم الكود
└── src/
    ├── main/
│   ├── AndroidManifest.xml        #manifest التطبيق (صلاحيات، شاشات، دعم RTL)
│   ├── java/com/majek/hazmny/
│   │   ├── data/
│   │   │   ├── database/
│   │   │   │   ├── AppDatabase.kt              # غرفة قاعدة البيانات + TypeConverters
│   │   │   │   ├── entities/                   # كيانات Room (7 جداول)
│   │   │   │   │   ├── Month.kt
│   │   │   │   │   ├── OnlineObligation.kt
│   │   │   │   │   ├── MonthOnlinePayment.kt
│   │   │   │   │   ├── Envelope.kt
│   │   │   │   │   ├── MonthEnvelope.kt
│   │   │   │   │   ├── EnvelopeEntry.kt
│   │   │   │   │   └── ExtraExpense.kt
│   │   │   │   └── dao/                        # واجهات الوصول للبيانات (7 DAOs)
│   │   │   │       ├── MonthDao.kt
│   │   │   │       ├── OnlineObligationDao.kt
│   │   │   │       ├── MonthOnlinePaymentDao.kt
│   │   │   │       ├── EnvelopeDao.kt
│   │   │   │       ├── MonthEnvelopeDao.kt
│   │   │   │       ├── EnvelopeEntryDao.kt
│   │   │   │       └── ExtraExpenseDao.kt
│   │   │   └── repository/
│   │   │       └── HazmnyRepository.kt         # مصدر الحقيقة الواحدة (Single Source of Truth)
│   │   ├── domain/                             # نماذج وحالات الاستخدام (للاستخدام المستقبلي)
│   │   ├── ui/
│   │   │   ├── dashboard/                      # شاشة الرئيسية
│   │   │   ├── envelope/                       # الظروف + تفاصيل الظرف
│   │   │   ├── online/                         # الأون لاين + الأقساط
│   │   │   ├── installments/
│   │   │   ├── extra/                          # المصاريف الإضافية
│   │   │   ├── history/                        # سجل الشهور السابقة
│   │   │   ├── setup/                          # إعداد الشهر
│   │   │   └── settings/                       # الإعدادات
│   │   ├── navigation/                         # NavGraph ومسارات التنقل
│   │   └── theme/                              # ثيم Compose (ألوان، خطوط، نمط)
│   │       ├── HazmnyActivity.kt               # النشاط الرئيسي
│   │       ├── Theme.kt
│   │       ├── Color.kt
│   │       └── Type.kt
│   └── res/
│       ├── values/
│       │   ├── strings.xml (عربي + إنجليزي افتراضي)
│       │   ├── colors.xml (لوحة الألوان من BRAND.md)
│       │   └── themes.xml (ثيم النظام)
│       ├── values-ar/                          # ترجمات عربية (RTL)
│       │   └── strings.xml
│       └── drawable/                           # أيقونات وصور
    └── test/
        └── java/com/majek/hazmny/
            └── data/database/
                └── MonthDaoTest.kt             # اختبار وحدة واحد على الأقل
```

## فروع Git
- **main**: فرع النشر (production) — يُدمج إليه فقط بعد نجاح الاختبارات وجودة الكود.
- **div**: فرع التطوير (development) — كل العمل اليومي يحدث هنا.

## تدفق العمل (Workflow)
1. إنشاء فرع فرعي من `div` لكل ميزة (مثال: `feature/room-database`).
2. تطوير الميزة + كتابة اختبار وحدة.
3. تشغيل `./gradlew test detekt spotlessCheck`.
4. دمج الفرع في `div` عبر Pull Request.
5. عندما تكون المرحلة جاهزة للنشر، دمج `div` في `main`.
6. تحديث `STATUS.md` و `CHANGELOG.md` بعد كل دمج.

## أدوات الجودة المفعلة
- **ktlint + detekt**: فحص نمط الكود والأخطاء الشائعة.
- **Spotless**: تنسيق تلقائي للكود قبل الكوميت.
- **JUnit 4 + MockK**: اختبار وحدات للمنطق وقاعدة البيانات.
- **Espresso + Compose Test**: اختبار واجهة المستخدم (للشاشات المستقبلية).
- **Jacoco**: تغطية الكود (مُعدّ في البناء).
- **GitHub Actions (CI)**: بناء واختبار عند كل push.
- **OWASP Dependency-Check**: فحص أمان المكتبات (لإصدارات الإطلاق).