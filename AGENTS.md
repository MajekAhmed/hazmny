# AGENTS.md — Binding rules for every AI agent working on Hazmny (حزمنى)

> This is the **only** rules file for Hazmny. Any agent working on this repository reads this file first.
> Do not create `.clinerules`, `CLAUDE.md`, `.cursorrules`, `.windsurfrules` or any other rules file.
> The owner is building a **free, offline-first Android app** and relies on AI for code. Be careful, explicit, and incremental. Never assume the owner will catch a mistake.

## 0. Read order (every session, before doing anything)
1. `STATUS.md` — what is done, in progress, next, and who touched what last.
2. `PROJECT.md` — product definition (source of truth). Read sections relevant to the task.
3. For **any UI work**: also `DESIGN.md` and `BRAND.md`.
4. Run `git status`. **If the working tree is not clean, STOP** and tell the owner. Never continue on top of uncommitted changes.

If `PROJECT.md` does not say something, **ask the owner. Do not invent requirements, names, prices, limits, or texts.**

---

## 1. Work protocol (single writer at a time)

1. **One writer at a time.** Only one agent may edit files at any moment. Other agents are read-only unless the owner says otherwise.
2. **Hand-off ritual.** Before a session ends: finish task → commit → update `STATUS.md` → tell owner it is safe to switch.
3. **Do not start, stop, or restart long-running processes** (Gradle builds, Android Emulator, ADB servers) unless asked.
4. **Dependencies:** Only **free, open-source** libraries. Adding a dependency needs a one-line justification and owner's OK. No paid SDKs.
5. **Formatting:** Follow Kotlin/Android conventions (4 spaces). Do **not** reformat files you were not asked to change.
6. **Protected files — do not modify unless explicitly asked:** `AGENTS.md`, `PROJECT.md`, `BRAND.md`, `DESIGN.md`, `ROADMAP.md`, `STATUS.md`, `CHANGELOG.md`, `build.gradle*` files, `AndroidManifest.xml`, `res/values/*`.
7. **Git:** Work on feature branch; **never commit to `main`** directly. Allowed: `git status`, `diff`, `add`, `commit`, `log`, `switch`, `checkout -b`. Forbidden without permission: `push --force`, `reset --hard`, `clean -fd`, `stash`, `rebase`, `commit --amend`. Small commits, Conventional style: `feat:`, `fix:`, `chore:`, `docs:`, `refactor:`.
8. **Secrets:** Never commit API keys, passwords, or secrets. Hazmny is offline-first; no cloud credentials in code.
9. **No self-modifying instructions.** Do not edit `AGENTS.md` or other rules without owner approval.
10. **No new skills, MCP servers, plugins, extensions** without explicit owner approval.
11. **Destructive commands need approval:** `rm -rf` outside build folders, dropping Room tables, `DELETE`/`UPDATE` without `WHERE`.

## 2. AI Infrastructure & Tools (بنية تحتية للذكاء الاصطناعي والأدوات)

### 2.1 Floorplan — خريطة الكود التفاعلية
- قبل بدء أي ميزة كبيرة، يجب إنشاء خريطة تفاعلية للكود باستخدام **Floorplan** (راجع `/floorplan/` إذا وجد)
- Floorplan يرسم خريطة بلغة عادية لجميع الملفات والعلاقات بينها
- تُستخدم لفهم بنية المشروع قبل إجراء أي تغييرات كبيرة
- لا تُعدل ملفات الكود، فقط تنشئ مجلد `floorplan/` للتوثيق المرئي

### 2.2 TokenEconomizer — خفض تكلفة رموز LLM
- يجب استخدام **TokenEconomizer** في كل جلسة لتقليل استهلاك الرموز (tokens) بنسبة 18–30%
- قبل طلب أي عملية، اسأل: "هل يمكن إنجاز هذا بعدد رموز أقل؟"
- تجنب تكرار السياق نفسه في رسائل متعددة
- استخدم الملخصات بدلاً من إعادة شرح التفاصيل الكاملة

### 2.3 Context7 — توثيق محدث للمكتبات
- قبل كتابة كود لأي مكتبة خارجية ( Room, Compose, Navigation, إلخ)، يجب الاستعانة بـ **Context7** لجلب توثيق محدّث ومحدد بالإصدار
- لا تعتمد على بيانات التدريب القديمة فقط
- استخدم أداة `resolve-library-id` لتحديد المكتبة بدقة ثم `query-docs` لجلب التوثيق
- هذا يمنع الهلوسة في APIs ويضمن توافق الكود مع الإصدار المستخدم

### 2.4 Android Studio MCP Server — ربط الاستديو بالذكاء الاصطناعي
- يمكن استخدام **Android Studio MCP Server** لربط أندرويد استديو بواجهات الدردشة بالذكاء الاصطناعي
- يسمح للوكلاء بقراءة وتعديل كود أندرويد مباشرة عبر MCP
- يجب تثبيت إضافة "MCP Server" في أندرويد استديو (plugin ID: 26071)
- يُستخدم لطلب تعديل الكود، تصحيح الأخطاء، وتوليد مكونات جديدة من داخل الاستديو

### 2.5 cc-skills-golang — مرجع لإنشاء مهارات مخصصة
-尽管 هذا الأداة لمشاريع Golang، يمكن الاستلهام منها لإنشاء **مهارات مخصصة لـ Kotlin/Android**
- المهارات هي مجموعات تعليمات قابلة لإعادة الاستخدام تُتحمّل عند الطلب
- لا تُثقل السياق إلا عندما تكون ذات صلة بالمهمة الحالية
- يمكن إنشاء مهارات لـ: Room DB، Jetpack Compose، Navigation، Testing، إلخ


## 2. How to work

1. **One feature per request.** If bigger, propose a breakdown and do the first part only.
2. **Plan first:** reply with a short plan (what you'll build, files to create/edit, database changes) → then code.
3. **Touch only what is needed.** Never delete files without saying so. Give **complete files** when creating or substantially changing one (no "rest of code here" placeholders).
4. **Finish every answer with:** (a) plain-language summary, (b) **how to test it** (exact steps in Android Studio), (c) a suggested **commit message**, (d) the updated **STATUS.md** entry.
5. Explain errors in simple language.

## 3. Stack (do not change without asking)

| Layer | Choice | Notes |
|-------|--------|-------|
| Language | **Kotlin** | Idiomatic Kotlin, coroutines |
| UI | **Jetpack Compose** (Material 3) | Native Android UI |
| Database | **Room** (SQLite local) | Offline-first, self-hosted on device |
| Architecture | **MVVM** | UI → ViewModel → Repository → Room DAO → SQLite |
| Navigation | `androidx.navigation:navigation-compose` | Bottom nav + routes |
| Async | `kotlinx-coroutines-android` | ViewModel scoped |
| Minimum SDK | **API 26** (Android 8.0) | As per Hazmny doc |
| Package name | `com.majek.hazmny` | Do not change without asking |
| Build | Gradle (Kotlin DSL) | Android Studio |
| Version control | Git + GitHub (free) | Private or public repo |
| CI/CD | GitHub Actions (free, optional) | For APK releases later |

---


## 2.6 أدوات جودة الكود والتنظيم (Clean Code Tools)

### kotlinter و detekt
- **Ktlint:** لفرض تنسيق كود ك틀ين موحد (4 مسافات، فواصل سطر، إلخ)
- **Detekt:** لاكتشاف الأخطاء الشائعة في ك틀ين (دوال طويلة، متغيرات غير مستخدمة، إلخ)
- يُضاف كلاهما كإضافات Gradle في `build.gradle.kts`
- يُشغل كوت لينت ودتيكت قبل كل commit

### spotless (تنسيق تلقائي)
- **Spotless (Gradle plugin):** ينظم الكود تلقائياً قبل كل commit
- يُضبط لتنسيق ك틀ين وXML وGradle
- لا يُعدل يدوياً، يعمل تلقائياً عبر سكريبت Gradle

## 2.7 أدوات الاختبار (Testing Tools)

| النوع | الأداة | الغرض |
|------|-------|-------|
| اختبار وحدات | **JUnit 5 + MockK** | اختبار الدوال والمنطق بدون واجهة |
| اختبار واجهة | **Espresso** | اختبار التفاعل مع الشاشات |
| اختبار قاعدة البيانات | **Room Testing + Instrumented Tests** | اختبار DAOs والهجرات |
| تغطية الكود | **Jacoco** | عرض نسبة الكود المغطى بالاختبارات |
| فحص أمان المكتبات | **OWASP Dependency-Check** | فحص المكتبات الضعيفة أو القديمة |

### قواعد الاختبار
- كل ميزة جديدة يجب أن تأتي مع اختبار وحدة على الأقل
- اختبار واجهة للشاشات الرئيسية (Dashboard, Month Setup, Envelope Detail)
- لا تُنشر أي ميزة دون نجاح جميع الاختبارات
- تغطية الكود المستهدفة: ≥ 70% للمنطق الأساسي

## 2.8 CI/CD (التكامل والنشر المستمر)

| الأداة | الغرض |
|-------|-------|
| **GitHub Actions** | بناء الـ APK تلقائياً عند كل push، تشغيل الاختبارات |
| **GitHub Releases** | رفع ملف الـ APK النهائي للتحميل |
| **GitHub Issues** | تتبع المهام والمشاكل |
| **GitHub Projects** | لوحات كانبان لمراحل التطوير |

### قواعد GitHub Actions

## 2.9 أدوات التصميم والواجهة (Design & UI Tools)

| الأداة | الغرض | التكلفة |
|-------|-------|-------|
| **Figma (free tier)** | تصميم شاشات التطبيق قبل الكود | مجاني مع قيود |
| **Penpot** | بديل مفتوح المصدر لـ Figma | مجاني ومفتوح المصدر |
| **Draw.io / diagrams.net** | رسم هيكل قاعدة البيانات وسير العمل | مجاني |

### قواعد التصميم
- يجب تصميم شاشات التطبيق في Figma أو Penpot قبل كتابة الكود
- تصميم أولي للشاشات التسع: Dashboard, Month Setup, Envelopes, Envelope Detail, Online, Installments, Extra, History, Settings
- مراجعة التصميم من المالك قبل البدء في التنفيذ

- يُشغل `ktlint` و `detekt` في كل push
- يُشغل جميع الاختبارات قبل دمج أي فرع في `main`
- يُبنى الـ APK فقط إذا نجحت جميع الفحوصات

## 4. Database rules (Room / SQLite)


## 2.10 الحماية والأمان (Security)

| الأداة | الغرض |
|-------|-------|
| **OWASP Dependency-Check** | فحص المكتبات الضعيفة أو القديمة في الاعتمادات |

### قواعد الأمان
- لا تُCommit أي أسرار أو Keys في الكود
- všechny المفاتيح تُوضع في `local.properties` أو متغيرات البيئة
- فحص الاعتمادات باستخدام OWASP Dependency-Check قبل كل إصدار
- لا تُجمع أي بيانات شخصية دون إذن صريح من المستخدم

- Schema changes only via Room **migrations**; document every migration file.
- `snake_case` column names, AutoIncrement or UUID IDs.
- `created_at` / `updated_at` on relevant tables.
- **Never hard-delete** user financial data. Use `deleted_at` or `status` column.
- Money amounts stored as **Integer** (smallest currency unit, e.g. piastres) to avoid floating-point errors. Never use Float/Double for money.
- All business logic lives in **Repository** layer, not scattered in Composable UI.
- Room database must work **100% offline**. No network required for core features.

## 9. Session template (owner can paste)

```
Follow /AGENTS.md. Read STATUS.md, then PROJECT.md (sections: …) [and DESIGN.md + BRAND.md for UI].
Today's task (ONE feature): …
AI Infrastructure to use: Floorplan | TokenEconomizer | Context7 | MCP Server | (select applicable)
Role: builder | reviewer (read-only)

Pre-task checklist:
- [ ] Read STATUS.md
- [ ] Read relevant PROJECT.md sections
- [ ] If UI work: read DESIGN.md + BRAND.md
- [ ] Check git status (must be clean)
- [ ] If new library: query Context7 for up-to-date docs
- [ ] If large feature: create Floorplan map first
- [ ] Apply TokenEconomizer principles (minimize token usage)
12. **Reviewer mode:** When asked to "review", do not change files. Output a report: problems (severity), file and line, suggested fix.
13. If two instructions conflict, say so and ask before acting.

## 5. Internationalization & RTL

- Every screen works in **Arabic (RTL)** and **English (LTR)**.
- Use Android `values-ar` and `values-en` string resources.
- `android:supportsRtl="true"` in `AndroidManifest.xml`.
- Use `start`/`end` instead of `left`/`right` in Compose modifiers.
- Format money/numbers/dates with `Locale` (Arabic locale for Arabic, default for English).
- All user-facing text in `strings.xml`; **no hardcoded strings** in Composable functions.

## 6. UI / UX (Hazmny design system)

- **Colors** (from `BRAND.md`): Navy Primary `#1B3F72`, Blue Accent `#2A7BE4`, Emerald Green `#27B87A`, Amber `#F0A500`, Red Alert `#E84040`.
- **Meaning:** Green = Cash / Envelopes / Success; Blue = Online obligations; Amber = Remaining balance / Warnings; Red = Overspent / Errors / Unpaid.
- Mobile-first, tap targets ≥ 48dp.
- Every screen has **loading, empty, and error** states (translated).
- Bottom sheets for forms; FAB for primary actions; progress bars for envelopes.
- **Never use color alone** for meaning; always pair with icon + text.

## 7. Code style

- Kotlin idiomatic, small single-purpose functions and classes.
- File names: `kebab-case`; Classes/Composables: `PascalCase`.
- Package structure: `data/` (database, dao, repository), `ui/` (screens, viewmodels, components), `domain/` (models, use cases).
- Comments explain **why**, in English.
- ViewModels expose `StateFlow` or Compose `State`.
- Type-safe Kotlin; avoid unnecessary `Any` or unchecked casts.

## 8. Must NOT do

- Build anything out of scope (`PROJECT.md` §12 or flagged "later").
- Add analytics, trackers, or collect personal data without approval.
- Hardcode user-facing strings, colors, or limits inside Composable functions.
- Change package name `com.majek.hazmny` without asking.
- Add paid libraries or SDKs (budget is zero).
- Rename database tables/columns casually.
- Commit to `main` directly.
- Hard-delete user content.

## 9. Session template (owner can paste)

```
Follow /AGENTS.md. Read STATUS.md, then PROJECT.md (sections: …) [and DESIGN.md + BRAND.md for UI].
Today's task (ONE feature): …
Role: builder | reviewer (read-only)
```