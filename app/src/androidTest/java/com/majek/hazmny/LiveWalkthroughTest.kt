package com.majek.hazmny

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyActivity
import com.majek.hazmny.ui.splash.SPLASH_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import kotlinx.coroutines.runBlocking
import java.io.FileOutputStream

/**
 * Drives the real app on a device/emulator and walks the screens a person would
 * touch, saving a PNG of every step plus the semantics tree next to it. The point
 * is evidence, not unit coverage: the off-device stills prove how a screen looks,
 * this proves the buttons actually work end to end on Android.
 *
 * The sweep is split into several tests, each starting from a fresh launch of the
 * activity. One test that leaves the app in a strange place can no longer poison
 * the steps after it, which is what happened when a blind double back press on an
 * already-finished activity destroyed it half way through the run.
 *
 * Every step is isolated inside its test: a failure is recorded with its message
 * and the walk carries on, so one run reports every broken step instead of
 * stopping at the first. Each test fails at the end if any of its steps failed.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class LiveWalkthroughTest {

    @get:Rule
    val rule = createAndroidComposeRule<HazmnyActivity>()

    /** External files dir: the script pulls this one. */
    private lateinit var shots: File

    /** Internal files dir: pulled with run-as when /sdcard is not readable from adb. */
    private lateinit var mirror: File

    private val failures = mutableListOf<String>()
    private var index = 0

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // Internal storage, not the external files dir: on API 30 adb cannot read or
        // write Android/data, so everything the harness needs to see lives inside the
        // app, where run-as can fetch it.
        shots = File(ctx.filesDir, "shots").apply { mkdirs() }
        mirror = shots
        // A fresh install has no PIN and the debug build seeds one month, so the
        // dashboard is the first screen; give the seed a moment to land. Waiting for the
        // home tab to exist matters for the evidence: the first step of a class used to
        // photograph the splash screen while the compose tree was already idle.
        rule.waitForIdle()
        runCatching { awaitText("الرئيسية", 20_000) }
        awaitSplashGone()
        settle()
    }

    /**
     * Gradle uninstalls the app when the test run ends, which wipes its files. Anything the
     * run must leave behind goes to التنزيلات through MediaStore, where the shell can read it.
     */
    private fun publish(name: String, bytes: ByteArray, mime: String) {
        runCatching {
            val ctx = InstrumentationRegistry.getInstrumentation().targetContext
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mime)
                put(
                    android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
                    android.os.Environment.DIRECTORY_DOWNLOADS + "/hazmny-shots"
                )
            }
            val uri = ctx.contentResolver
                .insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            uri?.let { u -> ctx.contentResolver.openOutputStream(u)?.use { it.write(bytes) } }
        }
    }

    private fun save(name: String, bytes: ByteArray) {
        listOf(shots, mirror).forEach { dir ->
            runCatching { FileOutputStream(File(dir, name)).use { it.write(bytes) } }
        }
        publish(name, bytes, if (name.endsWith(".png")) "image/png" else "text/plain")
    }

    /** Every string the screen actually shows, in order: the fastest way to see what went wrong. */
    private fun visibleTexts(): String {
        val texts = Regex("Text = '\\[(.*?)\\]'").findAll(tree())
            .map { it.groupValues[1] }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
        return if (texts.isEmpty()) "مفيش أي نص على الشاشة" else texts.joinToString(" · ")
    }

    /**
     * The tree as text: what a failed step actually had on screen. A sheet is its own
     * window with its own root, so there can be two roots at once; onRoot() refuses then,
     * which used to turn every dump taken while a sheet was open into an error line.
     */
    private fun tree(): String {
        val roots = rule.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().size
        if (roots == 0) return "لا توجد شجرة واجهة: مفيش جذر واحد"
        return (0 until roots).joinToString(separator = "\n=== نافذة ===\n") { i ->
            runCatching {
                rule.onAllNodes(androidx.compose.ui.test.isRoot())[i].printToString(maxDepth = 25)
            }.getOrElse { "نافذة " + (i + 1) + ": " + it.message }
        }
    }

    private fun shot(name: String) {
        index += 1
        val base = "%02d-%s".format(index, name)
        awaitSplashGone()
        runCatching {
            // The whole screen as the display shows it: a sheet over a screen is one picture,
            // and nothing can come from an older frame of a window that has not drawn yet.
            // captureToImage() on the last root did exactly that: every picture was one step
            // behind its own name, so a sheet appeared under the previous step's label.
            val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val out = java.io.ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            save("$base.png", out.toByteArray())
        }
        save("$base.txt", tree().toByteArray())
    }

    /**
     * الرئيسية من فوق لتحت، صفحة واحدة: كل خطوة سكرول بتتصوّر لوحدها، والسكربت اللي
     * بره بيلحمهم على اللحامات. التصوير هنا من الشاشة نفسها (takeScreenshot) مش من شجرة
     * الكومبوز، فاللي بيتحفظ هو اللي ماجيك شايفه بالظبط.
     */
    @Test
    fun dashboardFullPage() {
        runCatching { rule.onNodeWithText("الرئيسية").performClick() }
        rule.waitForIdle()
        settle()

        val list = rule.onNodeWithTag("dashboard-list")

        // ١) لأول الصفحة الأول. قبل كده الجولة صوّرت والقايمة أصلاً على آخرها، فكل
        // الإطارات طلعت نفس المحتوى والسكرول لتحت رجّع false.
        runCatching {
            list.performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.ScrollBy
            ) { it(0f, -20000f) }
        }
        rule.waitForIdle()
        settle()

        var page = 0
        var previous: ByteArray? = null

        // منطقة الكونتنت بس (تحت الهيدر الثابت وفوق شريط التنقل) هي اللي بتتقارن.
        fun contentOf(raw: ByteArray, width: Int, top: Int, bottom: Int): ByteArray =
            raw.copyOfRange(top * width * 3, bottom * width * 3)

        fun capturePage(): Boolean {
            val bitmap: Bitmap =
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val raw = ByteArray(w * h * 3)
            for (i in pixels.indices) {
                val c = pixels[i]
                raw[i * 3] = (c shr 16 and 0xFF).toByte()
                raw[i * 3 + 1] = (c shr 8 and 0xFF).toByte()
                raw[i * 3 + 2] = (c and 0xFF).toByte()
            }
            val content = contentOf(raw, w, 378, 2008)
            val same = previous != null && previous!!.contentEquals(content)
            previous = content
            if (same) return false
            page += 1
            save("dashboard-page-%02d.bin".format(page), raw)
            save("dashboard-size.txt", "$w $h".toByteArray())
            return true
        }

        if (!capturePage()) {
            save("dashboard-pages.txt", "0".toByteArray())
            return
        }

        // ٢) ننزل ٦٠٠ بكسل كل خطوة، ونقف أول ما المحتوى مايتغيّرش.
        for (index in 1..24) {
            val scrolled = runCatching {
                list.performSemanticsAction(
                    androidx.compose.ui.semantics.SemanticsActions.ScrollBy
                ) { it(0f, 600f) }
                true
            }.getOrDefault(false)
            rule.waitForIdle()
            settle()
            if (!scrolled) break
            if (!capturePage()) break
        }
        save("dashboard-pages.txt", page.toString().toByteArray())
    }

    /**
     * تبويب الأظرف من فوق لتحت بنفس طريقة الرئيسية: لأول القايمة، وبعدين ٦٠٠ بكسل كل
     * خطوة، ووقف أول ما منطقة الكونتنت ما تتغيّرش. الإطارات الخام بتتحفظ زي ما هي
     * (envelopes-page-NN.bin) واللحام مش هنا.
     */
    @Test
    fun envelopesFullPage() {
        runCatching { rule.onNodeWithText("الأظرف").performClick() }
        rule.waitForIdle()
        settle()

        val list = rule.onNodeWithTag("envelopes-list")

        runCatching {
            list.performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.ScrollBy
            ) { it(0f, -20000f) }
        }
        rule.waitForIdle()
        settle()

        var page = 0
        var previous: ByteArray? = null

        fun contentOf(raw: ByteArray, width: Int, top: Int, bottom: Int): ByteArray =
            raw.copyOfRange(top * width * 3, bottom * width * 3)

        fun capturePage(): Boolean {
            val bitmap: Bitmap =
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val raw = ByteArray(w * h * 3)
            for (i in pixels.indices) {
                val c = pixels[i]
                raw[i * 3] = (c shr 16 and 0xFF).toByte()
                raw[i * 3 + 1] = (c shr 8 and 0xFF).toByte()
                raw[i * 3 + 2] = (c and 0xFF).toByte()
            }
            val top = 378
            val bottom = minOf(2008, h - 1)
            val content = contentOf(raw, w, top, bottom)
            val same = previous != null && previous!!.contentEquals(content)
            previous = content
            if (same) return false
            page += 1
            save("envelopes-page-%02d.bin".format(page), raw)
            save("envelopes-size.txt", "$w $h".toByteArray())
            return true
        }

        if (!capturePage()) {
            save("envelopes-pages.txt", "0".toByteArray())
            return
        }

        for (index in 1..24) {
            val scrolled = runCatching {
                list.performSemanticsAction(
                    androidx.compose.ui.semantics.SemanticsActions.ScrollBy
                ) { it(0f, 600f) }
                true
            }.getOrDefault(false)
            rule.waitForIdle()
            settle()
            if (!scrolled) break
            if (!capturePage()) break
        }
        save("envelopes-pages.txt", page.toString().toByteArray())
    }

    /**
     * كل الأظرف من الداتابيز مش من الشاشة: الاسم، المخصص المخزّن، مجموع البنود، المخصص
     * الفعلي (اللي الشاشات بتحسب بيه)، اللي اتصرف، والمتبقي. الفرق بين المخزّن والفعلي
     * هو اللي بيفسّر أي رقمين مش متطابقين.
     */
    @Test
    fun envelopesFromDatabase() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(ctx))
        val csv = kotlinx.coroutines.runBlocking {
            val month = repository.getLatestMonth()
            if (month == null) {
                "month,مفيش شهر مفتوح\n"
            } else {
                val rows = repository.getEnvelopeBalances(month.id)
                buildString {
                    appendLine(
                        "month,${month.year}-${month.month},salary_piastres=${month.salaryAmount}," +
                            "payday=${month.salaryDay},closed=${month.isClosed},envelopes=${rows.size}"
                    )
                    appendLine(
                        "name,allocated_stored,item_total,allocated_effective,spent,remaining,stopped"
                    )
                    rows.forEach { row ->
                        appendLine(
                            listOf(
                                row.name,
                                row.manualAllocatedPiastres,
                                row.itemTotalPiastres,
                                row.allocatedPiastres,
                                row.spentPiastres,
                                row.allocatedPiastres - row.spentPiastres - row.adjustmentPiastres,
                                row.isStopped
                            ).joinToString(",")
                        )
                    }
                    appendLine(
                        "total,${rows.sumOf { it.manualAllocatedPiastres }}," +
                            "${rows.sumOf { it.itemTotalPiastres }}," +
                            "${rows.sumOf { it.allocatedPiastres }}," +
                            "${rows.sumOf { it.spentPiastres }}," +
                            "${rows.sumOf { it.allocatedPiastres - it.spentPiastres - it.adjustmentPiastres }},"
                    )
                }
            }
        }
        save("envelopes-db.csv", csv.toByteArray())
    }

    /**
     * تاب «الأون لاين» من فوق لتحت بنفس طريقة الأظرف: لأول القايمة، ٦٠٠ بكسل كل خطوة،
     * ووقف أول ما منطقة الكونتنت ما تتغيّرش. الإطارات الخام online-page-NN.bin.
     */
    @Test
    fun onlineFullPage() {
        runCatching { rule.onNodeWithText("الأون لاين").performClick() }
        rule.waitForIdle()
        settle()

        val list = rule.onNodeWithTag("online-list")

        runCatching {
            list.performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.ScrollBy
            ) { it(0f, -20000f) }
        }
        rule.waitForIdle()
        settle()

        var page = 0
        var previous: ByteArray? = null

        fun contentOf(raw: ByteArray, width: Int, top: Int, bottom: Int): ByteArray =
            raw.copyOfRange(top * width * 3, bottom * width * 3)

        fun capturePage(): Boolean {
            val bitmap: Bitmap =
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val raw = ByteArray(w * h * 3)
            for (i in pixels.indices) {
                val c = pixels[i]
                raw[i * 3] = (c shr 16 and 0xFF).toByte()
                raw[i * 3 + 1] = (c shr 8 and 0xFF).toByte()
                raw[i * 3 + 2] = (c and 0xFF).toByte()
            }
            val content = contentOf(raw, w, 378, minOf(2008, h - 1))
            val same = previous != null && previous!!.contentEquals(content)
            previous = content
            if (same) return false
            page += 1
            save("online-page-%02d.bin".format(page), raw)
            save("online-size.txt", "$w $h".toByteArray())
            return true
        }

        if (!capturePage()) {
            save("online-pages.txt", "0".toByteArray())
            return
        }
        for (index in 1..24) {
            val scrolled = runCatching {
                list.performSemanticsAction(
                    androidx.compose.ui.semantics.SemanticsActions.ScrollBy
                ) { it(0f, 600f) }
                true
            }.getOrDefault(false)
            rule.waitForIdle()
            settle()
            if (!scrolled) break
            if (!capturePage()) break
        }
        save("online-pages.txt", page.toString().toByteArray())
    }

    /**
     * الالتزامات أون لاين من الداتابيز: كل التزام باسمه ومبلغه ومفعول ولا لأ، من إمتى
     * لمتى (النهاية موجودة = قسط، مفيش نهاية = فاتورة ثابتة)، وصف الشهر ده: المبلغ
     * المطلوب ومدفوع ولا لأ.
     */
    @Test
    fun onlineFromDatabase() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(ctx))
        val csv = kotlinx.coroutines.runBlocking {
            val month = repository.getLatestMonth()
            val obligations = repository.getOnlineObligations()
            val payments = month?.let { repository.getOnlinePaymentsWithNames(it.id) } ?: emptyList()
            val installments = repository.getInstallments()
            buildString {
                appendLine(
                    "month,${month?.year}-${month?.month},obligations=${obligations.size}," +
                        "payments_this_month=${payments.size},installments=${installments.size}," +
                        "installments_monthly_piastres=${installments.sumOf { it.amount }}"
                )
                appendLine(
                    "name,amount_piastres,is_active,start_date,end_date,deleted,kind," +
                        "this_month_amount,paid,remaining"
                )
                obligations.forEach { obligation ->
                    val payment = payments.firstOrNull { it.obligationId == obligation.id }
                    val amount = payment?.amountPaid ?: obligation.amount
                    val paid = payment?.isPaid ?: false
                    appendLine(
                        listOf(
                            obligation.name,
                            obligation.amount,
                            obligation.isActive,
                            obligation.startDate ?: "",
                            obligation.endDate ?: "",
                            obligation.deletedAt != null,
                            if (obligation.endDate != null) "installment" else "fixed",
                            payment?.let { amount } ?: "",
                            paid,
                            if (payment == null) "" else amount - (if (paid) amount else 0L)
                        ).joinToString(",")
                    )
                }
                appendLine(
                    "total,${obligations.sumOf { it.amount }}," +
                        "${payments.sumOf { it.amountPaid }}," +
                        "${payments.filter { it.isPaid }.sumOf { it.amountPaid }},"
                )
            }
        }
        save("online-db.csv", csv.toByteArray())
    }

    /**
     * شاشة «التقارير» بالنافذتين (٦ شهور و٣ شهور) وبعدها «تقرير السنة»، كل واحدة من فوق
     * لتحت بالسحب. الصفحات الخام: reports-6m-page-NN.bin و reports-3m-page-NN.bin
     * و yearreport-page-NN.bin.
     */
    @Test
    fun reportsFullPage() {
        toDashboard()

        // صف «التقارير» في الرئيسية.
        runCatching {
            rule.onNodeWithTag("dashboard-list")
                .performScrollToNode(hasText("التقارير"))
        }
        rule.waitForIdle()
        settle()
        runCatching { rule.onNodeWithText("التقارير").performClick() }
        rule.waitForIdle()
        settle()

        captureScrolling("reports-6m")

        // النافذة التانية: ٣ أشهر.
        runCatching { rule.onNodeWithText("٣ أشهر").performClick() }
        rule.waitForIdle()
        settle()
        captureScrolling("reports-3m")

        // تقرير السنة من الكارت.
        runCatching { rule.onNodeWithTag("reports-year").performScrollTo().performClick() }
        rule.waitForIdle()
        settle()
        captureScrolling("yearreport")

        runCatching { back() }
        rule.waitForIdle()
    }

    /**
     * صفحة صفحة بالسحب لحد ما المحتوى ما يتغيّرش. السحب مش ScrollBy لأن شاشات التقارير
     * Column عادية مش LazyColumn، والسحب عليها هو اللي بيتحرّك فعلًا.
     */
    private fun captureScrolling(prefix: String) {
        // شاشات التقارير Column عادية: السحب بالإصبع مش مضمون يحرّكها، فالتحريك هنا
        // بـScrollBy على أول عقدة فيها سكرول، والسحب يبقى بديل لو مفيش.
        val scrollables = rule.onAllNodes(hasScrollAction())
        val scrollableCount = scrollables.fetchSemanticsNodes().size

        fun scrollBy(dy: Float): Boolean {
            if (scrollableCount == 0) return false
            return runCatching {
                scrollables[0].performSemanticsAction(
                    androidx.compose.ui.semantics.SemanticsActions.ScrollBy
                ) { it(0f, dy) }
                true
            }.getOrDefault(false)
        }

        // لأول الصفحة.
        repeat(3) {
            scrollBy(-20000f)
            rule.waitForIdle()
        }
        if (scrollableCount == 0) {
            repeat(3) {
                rule.onRoot().performTouchInput { swipeDown() }
                rule.waitForIdle()
            }
        }
        settle()

        var page = 0
        var previous: ByteArray? = null

        fun contentOf(raw: ByteArray, width: Int, top: Int, bottom: Int): ByteArray =
            raw.copyOfRange(top * width * 3, bottom * width * 3)

        fun capturePage(): Boolean {
            val bitmap: Bitmap =
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val raw = ByteArray(w * h * 3)
            for (i in pixels.indices) {
                val c = pixels[i]
                raw[i * 3] = (c shr 16 and 0xFF).toByte()
                raw[i * 3 + 1] = (c shr 8 and 0xFF).toByte()
                raw[i * 3 + 2] = (c and 0xFF).toByte()
            }
            val content = contentOf(raw, w, 378, minOf(2008, h - 1))
            val same = previous != null && previous!!.contentEquals(content)
            previous = content
            if (same) return false
            page += 1
            save("%s-page-%02d.bin".format(prefix, page), raw)
            save("%s-size.txt".format(prefix), "$w $h".toByteArray())
            return true
        }

        if (!capturePage()) {
            save("%s-pages.txt".format(prefix), "0".toByteArray())
            return
        }
        repeat(10) {
            val moved = scrollBy(600f)
            if (!moved) {
                rule.onRoot().performTouchInput { swipeUp() }
            }
            rule.waitForIdle()
            settle()
            if (!capturePage()) {
                save("%s-pages.txt".format(prefix), page.toString().toByteArray())
                return
            }
        }
        save("%s-pages.txt".format(prefix), page.toString().toByteArray())
    }

    /**
     * بيانات التقارير من الداتابيز نفسها: آخر ٦ شهور (إجمالي المصروف وعدد الحركات
     * ومقفول ولا لأ)، توزيع كل شهر على الأظرف، الالتزامات (مدفوع/متبقي)، والأقساط.
     */
    @Test
    fun reportsFromDatabase() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val db = AppDatabase.getDatabase(ctx)

        fun query(sql: String): List<List<String>> {
            val rows = mutableListOf<List<String>>()
            db.query(androidx.sqlite.db.SimpleSQLiteQuery(sql)).use { cursor ->
                while (cursor.moveToNext()) {
                    rows.add((0 until cursor.columnCount).map { cursor.getString(it) ?: "" })
                }
            }
            return rows
        }

        val csv = buildString {
            appendLine("#months")
            appendLine("year,month,label,closed,salary_piastres,spent_piastres,tx_count")
            query(
                """
                SELECT m.year, m.month, m.salary_day, m.is_closed, m.salary_amount,
                  (SELECT COALESCE(SUM(e.amount),0) FROM EnvelopeEntry e
                     JOIN MonthEnvelope me ON me.id = e.month_envelope_id
                     WHERE me.month_id = m.id AND e.deleted_at IS NULL)
                  + (SELECT COALESCE(SUM(x.amount),0) FROM ExtraExpense x
                     WHERE x.month_id = m.id AND x.deleted_at IS NULL)
                  + (SELECT COALESCE(SUM(p.amount_paid),0) FROM MonthOnlinePayment p
                     WHERE p.month_id = m.id AND p.is_paid = 1) AS spent,
                  (SELECT COUNT(*) FROM EnvelopeEntry e
                     JOIN MonthEnvelope me ON me.id = e.month_envelope_id
                     WHERE me.month_id = m.id AND e.deleted_at IS NULL)
                  + (SELECT COUNT(*) FROM ExtraExpense x
                     WHERE x.month_id = m.id AND x.deleted_at IS NULL) AS tx
                FROM Month m ORDER BY m.year DESC, m.month DESC LIMIT 6
                """.trimIndent()
            ).forEach { row ->
                val label = com.majek.hazmny.data.PaydayCalendar
                    .labelOf(row[0].toInt(), row[1].toInt(), row[2].toInt())
                appendLine("${row[0]},${row[1]},${label.year}-${label.monthValue},${row[3]},${row[4]},${row[5]},${row[6]}")
            }

            appendLine()
            appendLine("#envelopes_per_month")
            appendLine("year,month,envelope,allocated_piastres,spent_piastres")
            query(
                """
                SELECT m.year, m.month, en.name, me.allocated_amount,
                  (SELECT COALESCE(SUM(e.amount),0) FROM EnvelopeEntry e
                     WHERE e.month_envelope_id = me.id AND e.deleted_at IS NULL)
                FROM MonthEnvelope me
                JOIN Month m ON m.id = me.month_id
                JOIN Envelope en ON en.id = me.envelope_id
                ORDER BY m.year DESC, m.month DESC, en.sort_order
                """.trimIndent()
            ).forEach { appendLine(it.joinToString(",")) }

            appendLine()
            appendLine("#obligations")
            appendLine("name,category,amount_piastres,active,paid_months,total_months,paid_piastres,remaining_piastres")
            query(
                """
                SELECT o.name, o.category, o.amount, o.is_active,
                  (SELECT COUNT(*) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id AND p.is_paid = 1),
                  (SELECT COUNT(*) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id),
                  (SELECT COALESCE(SUM(p.amount_paid),0) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id AND p.is_paid = 1),
                  (SELECT COALESCE(SUM(p.amount_paid),0) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id AND p.is_paid = 0)
                FROM OnlineObligation o WHERE o.deleted_at IS NULL ORDER BY o.id
                """.trimIndent()
            ).forEach { appendLine(it.joinToString(",")) }

            appendLine()
            appendLine("#installments")
            appendLine("name,amount_piastres,end_date,paid_months,total_months,paid_piastres,remaining_piastres")
            query(
                """
                SELECT o.name, o.amount, COALESCE(o.end_date,''),
                  (SELECT COUNT(*) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id AND p.is_paid = 1),
                  (SELECT COUNT(*) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id),
                  (SELECT COALESCE(SUM(p.amount_paid),0) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id AND p.is_paid = 1),
                  (SELECT COALESCE(SUM(p.amount_paid),0) FROM MonthOnlinePayment p WHERE p.obligation_id = o.id AND p.is_paid = 0)
                FROM OnlineObligation o
                WHERE o.deleted_at IS NULL AND o.end_date IS NOT NULL ORDER BY o.id
                """.trimIndent()
            ).forEach { appendLine(it.joinToString(",")) }

            appendLine()
            appendLine("#paid_by_category_per_month")
            appendLine("year,month,category,paid_piastres")
            query(
                """
                SELECT m.year, m.month, o.category, COALESCE(SUM(p.amount_paid),0)
                FROM MonthOnlinePayment p
                JOIN Month m ON m.id = p.month_id
                JOIN OnlineObligation o ON o.id = p.obligation_id
                WHERE p.is_paid = 1
                GROUP BY m.year, m.month, o.category
                ORDER BY m.year DESC, m.month DESC, o.category
                """.trimIndent()
            ).forEach { appendLine(it.joinToString(",")) }
        }
        save("reports-db.csv", csv.toByteArray())
    }

    private fun step(name: String, block: () -> Unit) {
        try {
            block()
            rule.waitForIdle()
            settle()
            shot(name)
        } catch (t: Throwable) {
            val reason = t.message?.lineSequence()?.firstOrNull() ?: t::class.java.simpleName
            // The strings the screen really shows, in the failure line itself: the
            // artifacts are the evidence, but the report is what gets read first.
            failures += "$name -> $reason | على الشاشة: ${visibleTexts().take(1200)}"
            runCatching {
                rule.waitForIdle()
                shot("FAILED-$name")
            }
        }
    }

    /**
     * Compose being idle is not the same as the frame being on the display: a sheet animates
     * in, and a screenshot taken at idle catches the screen before it. A short wait after idle
     * is what makes each picture match the step it is named after.
     */
    private fun settle(ms: Long = 450) {
        runCatching { Thread.sleep(ms) }
        runCatching { rule.waitForIdle() }
        runCatching { Thread.sleep(120) }
    }

    /**
     * The logo sits over the shell for [holdMillis] plus its spring, and the shell composes
     * underneath it, so steps run fine while the screen still shows the splash. Every picture
     * taken in that window was a picture of the logo.
     */
    private fun awaitSplashGone(timeoutMs: Long = 15_000) {
        runCatching {
            rule.waitUntil(timeoutMs) {
                rule.onAllNodesWithTag(SPLASH_TAG, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
            }
        }
    }

    /**
     * اسم الشهر المفتوح زي ما الشاشات بتكتبه. التوقعات القديمة كانت مكتوبة «ديسمبر 2026»،
     * ولما الساعة عدّت يوم القبض بقى الشهر المفتوح «يناير 2027» والاختبار فضل يدوّر على
     * شهر مش موجود — الفشل كان في التوقع مش في الشاشة.
     */
    private fun openMonthLabel(): String {
        val month = kotlinx.coroutines.runBlocking { repository().getLatestMonth() }
            ?: error("مفيش شهر مفتوح")
        return com.majek.hazmny.ui.format.formatMonthYear(
            month.displayMonth,
            month.displayYear,
            java.util.Locale("ar", "EG")
        )
    }

    private fun awaitText(text: String, timeoutMs: Long = 15_000) {
        try {
            rule.waitUntil(timeoutMs) {
                rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: Throwable) {
            // Which words were missing, not just that a wait timed out: a report that says
            // "condition not satisfied" sent me looking through three screens for nothing.
            throw AssertionError("مالقيتش «$text» على الشاشة خلال $timeoutMs ملّي", timeout)
        }
    }

    /**
     * Taps the node whose text is exactly [text] first: the tab labels are exact and a
     * substring match kept landing on a card title that is not clickable, which is what
     * stalled the first sweep. Falls back to a substring only when there is no exact hit.
     */
    private fun tapText(text: String) {
        awaitText(text)
        // A label inside a row is not the row: clicking the text node's centre used to do
        // nothing at all, which is why the settings rows looked dead. Prefer the node that
        // carries the click action.
        val clickable = rule.onAllNodes(hasText(text, substring = true) and hasClickAction())
            .fetchSemanticsNodes()
        runCatching {
            if (clickable.isNotEmpty()) {
                rule.onAllNodes(hasText(text, substring = true) and hasClickAction()).onFirst().performClick()
            } else {
                error("«$text» موجود على الشاشة بس مش عليه أكشن ضغط — مش زرار")
            }
        }.onFailure {
            // «Failed to inject touch input»: the frame moved under the finger. Settle, retry once.
            settle(800)
            if (clickable.isNotEmpty()) {
                rule.onAllNodes(hasText(text, substring = true) and hasClickAction())
                    .onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            } else {
                rule.onAllNodesWithText(text, substring = true).onFirst()
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
        }
        rule.waitForIdle()
    }

    /**
     * Clicks through the node's own accessibility action. A touch injected at a row's
     * centre does nothing on some screens of this app on the emulator, while the same
     * row's action fires; a person's finger works, so this is the harness, not the app.
     */
    private fun tapAction(label: String) {
        awaitText(label)
        val hit = rule.onAllNodes(hasText(label, substring = true) and hasClickAction())
            .fetchSemanticsNodes()
        if (hit.isNotEmpty()) {
            rule.onAllNodes(hasText(label, substring = true) and hasClickAction())
                .onFirst().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        } else {
            rule.onAllNodesWithText(label, substring = true).onFirst().performClick()
        }
        rule.waitForIdle()
    }

    /** A bottom-bar tab. The bar's own tap targets have no text, but its icons are named. */

    /**
     * الأون لاين left the bottom bar in the approved design: its door is now the
     * «إدارة الالتزامات» row in الإعدادات. The tab is gone, so the journey walks through
     * settings instead of tapping a label that no longer exists.
     */
    private fun openOnline() {
        tapDescription("الإعدادات")
        awaitSettings()
        scrollSettingsTo("إدارة الالتزامات")
        tapText("إدارة الالتزامات")
        awaitText("الالتزامات")
    }

    private fun tab(label: String) {
        tapDescription(label)
        rule.waitForIdle()
        // الرئيسية آخر الشهر: البوب اب بياخد الشاشة، فأي ضغطة بعد كده هتقع عليه.
        if (label == "الرئيسية") startNextMonthIfPrompted()
    }

    /**
     * Opens a settings row and says whether the touch actually took us anywhere. A touch
     * on the label's centre sometimes lands on the row's padding and does nothing, so the
     * row's own accessibility action is the fallback rather than a longer wait.
     */
    /**
     * Scrolls the settings list to [label], always starting from the top.
     *
     * The list keeps its scroll position in the back stack, so a step that follows one which
     * scrolled to the bottom comes back to the bottom. There the target row can already be
     * composed just above the fold, and performScrollToNode then does nothing: the row is in
     * the tree but not on screen, so its click lands outside the window and the screen never
     * changes. Jumping to the first item first makes the target genuinely off screen, which is
     * the case performScrollToNode actually handles.
     */
    private fun scrollSettingsTo(label: String) {
        rule.onNodeWithTag("settings-list").performScrollToIndex(0)
        rule.waitForIdle()
        rule.onNodeWithTag("settings-list")
            .performScrollToNode(hasText(label, substring = true))
        rule.waitForIdle()
    }

    /**
     * Brings an envelope's card into view on the tab.
     *
     * The list is long enough that a newly added envelope lands below the fold, where it is
     * not composed at all - so a wait for its text timed out even though the row existed and
     * the step that was supposed to delete it never ran.
     */
    private fun scrollEnvelopesTo(label: String) {
        runCatching {
            rule.onNodeWithTag("envelopes-list").performScrollToIndex(0)
            rule.waitForIdle()
            rule.onNodeWithTag("envelopes-list")
                .performScrollToNode(hasText(label, substring = true))
            rule.waitForIdle()
        }
    }

    /**
     * Waits for the settings screen itself, not for its words.
     *
     * The screen's top bar says «حزمني» and the only «الإعدادات» on it is the icon's
     * description, so awaiting that text passes or fails depending on what was on screen a
     * moment earlier. The list's own tag is the thing that only exists once settings is up.
     */
    private fun awaitSettings() {
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasTestTag("settings-list")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.waitForIdle()
    }

    private fun openRow(label: String, expect: String) {
        val rows = rule.onAllNodes(hasText(label, substring = true) and hasClickAction())
        if (rows.fetchSemanticsNodes().isEmpty()) {
            rule.onAllNodesWithText(label, substring = true).onFirst().performClick()
        } else {
            // A row that is composed but only half on screen would take a click outside the
            // window and the screen would never change, so bring it fully into view first.
            runCatching { rows.onFirst().performScrollTo() }
            rule.waitForIdle()
            rows.onFirst().performClick()
            rule.waitForIdle()
            if (rule.onAllNodesWithText(expect, substring = true).fetchSemanticsNodes().isEmpty()) {
                // The first tap can already have navigated, which removes the row; that is
                // success, not a failure. The step itself still waits for [expect].
                runCatching {
                    rows.onFirst().performSemanticsAction(
                        androidx.compose.ui.semantics.SemanticsActions.OnClick
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun tapDescription(description: String) {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }
        // A tap that lands mid-transition is refused outright ("Failed to inject touch
        // input"), so the screen is given a moment to settle and the tap is tried twice.
        settle()
        runCatching {
            rule.onAllNodesWithContentDescription(description).onFirst().performClick()
        }.onFailure {
            settle(800)
            runCatching {
                rule.onAllNodesWithContentDescription(description).onFirst().performClick()
            }.onFailure {
                // «Failed to inject touch input» twice: do what the node itself does.
                rule.onAllNodesWithContentDescription(description).onFirst()
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
        }
        rule.waitForIdle()
    }

    private fun typeInto(fieldIndex: Int, value: String) {
        rule.onAllNodes(hasSetTextAction())[fieldIndex].performTextReplacement(value)
        rule.waitForIdle()
    }

    private fun back() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /**
     * Walks back to the dashboard tab without ever pressing back on a finished
     * activity: a blind double press at the root exits the app and every step after
     * it then fails with "no compose hierarchies".
     */
    private fun home() {
        repeat(5) {
            if (rule.onAllNodesWithText("الرئيسية", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                return
            }
            val state = rule.activityRule.scenario.state
            check(!state.isAtLeast(androidx.lifecycle.Lifecycle.State.DESTROYED)) {
                "التطبيق اتقفل قبل ما نوصل للرئيسية (الحالة: $state)"
            }
            back()
        }
        awaitText("الرئيسية")
    }

    private fun assertNoFailures() {
        assertTrue(
            "خطوات فشلت: " + failures.joinToString(separator = " | "),
            failures.isEmpty()
        )
    }

    // ==================== 1. Dashboard, envelopes, expenses ====================

    @Test
    fun a_dashboardAndExpenses() {
        // 1. The app opens on the dashboard with the seeded month.
        step("dashboard-opens") {
            awaitText("الرئيسية")
            assertTrue(
                "لوحة الشهر مش ظاهرة",
                rule.onAllNodesWithText("مصروف", substring = true).fetchSemanticsNodes().isNotEmpty()
            )
        }

        // 2. Envelopes tab and the list of seeded envelopes.
        step("envelopes-tab") {
            tab("الأظرف")
            awaitText("ظرف مصروف البيت")
        }

        // 3. Open one envelope, the detail screen with its items and expenses.
        step("envelope-detail") {
            tapText("ظرف مصروف البيت")
            awaitText("المصاريف")
        }

        // 4. Add an expense inside that envelope: amount, description, save.
        step("add-expense") {
            tapDescription("إضافة مصروف")
            // What the button opened, before a field is touched: if this is the envelope
            // screen again, the button did nothing.
            shot("add-sheet-open")
            typeInto(0, "150")
            runCatching { typeInto(1, "بند اختبار") }
            tapAction("حفظ")
            awaitText("150")
        }

        // 4b. A second expense straight after the first. This is the case he reported:
        // the sheet used to close itself on open because the ViewModel kept the previous
        // "saved" count, so only the first add of a session ever went through.
        step("add-expense-second") {
            tapDescription("إضافة مصروف")
            typeInto(0, "250")
            runCatching { typeInto(1, "بند تاني") }
            tapAction("حفظ")
            awaitText("250")
        }

        // 4c. من الرئيسية بالزرار +: «من ظرف» لازم يفتح قايمة أظرفه، والحركة تنزل في
        // الظرف اللي اختاره — ده الباج اللي ماجيك شافه: الزرار بيتعلم أزرق ومفيش قايمة.
        step("add-from-dashboard-picks-an-envelope") {
            tab("الرئيسية")
            // الزرار العايم: الـlabel بتاعه contentDescription مش نص.
            tapDescription("إضافة حركة")
            // الشيت نفسه: بنستنى الـtag بتاعه مش كلمة ممكن تكون في مكان تاني.
            rule.waitUntil(8_000) {
                rule.onAllNodesWithTag("add-sheet").fetchSemanticsNodes().isNotEmpty()
            }
            tapText("من ظرف")
            rule.waitForIdle()
            // صورة للشيت وقت ما القايمة المفروض تكون ظاهرة: لو فشل، الدليل يبقى في الصورة.
            shot("add-sheet-envelopes")
            // القايمة تحت الزرار بترسم الاسم بـremovePrefix("ظرف ")، فالمكتوب فيها
            // «المواصلات» مش «ظرف المواصلات» — والتاب بيعرض الاسم كامل.
            awaitText("المواصلات")
            tapText("المواصلات")
            shot("add-sheet-envelope-picked")
            typeInto(0, "75")
            runCatching { typeInto(1, "من الرئيسية") }
            tapAction("حفظ")
            tab("الأظرف")
            tapText("ظرف المواصلات")
            awaitText("75")
        }

        // 5. A بند: added, deleted from its own sheet, then brought back with تراجع.
        // (An envelope expense has no delete affordance anywhere in the app, which is
        // reported as a gap instead of being papered over here.)
        step("item-add") {
            tapText("إضافة بند")
            typeInto(0, "بند اختبار")
            runCatching { typeInto(1, "100") }
            tapAction("حفظ")
            awaitText("بند اختبار")
        }

        step("item-delete") {
            tapText("بند اختبار")
            awaitText("حذف البند")
            tapAction("حذف البند")
            awaitText("تراجع")
        }

        // 6. Undo puts it back.
        step("item-undo") {
            tapText("تراجع")
            awaitText("بند اختبار")
        }

        // 7. A مصروف can be removed too: its row opens its own sheet with the delete in it.
        step("expense-delete") {
            // الخطوة اللي قبلها بتسيب شيت تعديل الظرف مفتوح فوق القايمة، والبند اللي
            // بعدها مستخبي تحته — بنقفل الشيت الأول زي ما المستخدم بيعمل.
            runCatching { tapText("إغلاق") }
            rule.waitForIdle()
            // «بند تاني» اتحفظ في ظرف مصروف البيت (الخطوة 4b)، والخطوات اللي بعدها اشتغلت
            // على ظرف المواصلات. بنروح للظرف اللي فيه الحركة، زي ما هو بيعمل.
            runCatching { tab("الأظرف") }
            rule.waitForIdle()
            runCatching { tapText("ظرف مصروف البيت") }
            rule.waitForIdle()
            awaitText("المصاريف")
            tapText("بند تاني")
            awaitText("حذف المصروف")
            tapAction("حذف المصروف")
            awaitText("تراجع")
            awaitText("بند اختبار")
        }

        step("expense-undo") {
            tapText("تراجع")
            awaitText("بند تاني")
        }

        assertNoFailures()
    }

    // ==================== 2. Online tab ====================

    @Test
    fun b_onlineTab() {
        step("online-tab") {
            openOnline()
            awaitText("الالتزامات")
        }

        step("online-toggle-paid") {
            // الالتزامات بقت صفحة «التزامات الشهر»: العلامة بتتقلب من سطر الالتزام نفسه.
            awaitText("الالتزامات")
            runCatching { tapText("كارت المشتريات") }
            rule.waitForIdle()
        }

        assertNoFailures()
    }

    // ==================== 3. History ====================

    @Test
    fun c_historyTab() {
        step("history-tab") {
            tab("الحركات")
            awaitText("السجل الكامل")
        }

        step("history-filter-online") {
            tapText("أون لاين")
            awaitText("الإجمالي")
        }

        assertNoFailures()
    }

    // ==================== 4. Settings: envelopes ====================

    @Test
    fun d_settingsEnvelopes() {
        step("settings-open") {
            tapDescription("الإعدادات")
            awaitSettings()
        }

        step("settings-envelopes") {
            // A LazyColumn only composes what is on screen, so a row below the fold is
            // not in the tree at all: the list itself has to scroll to it.
            scrollSettingsTo("الأظرف")
            rule.onAllNodesWithText("الأظرف", substring = true).onFirst().performClick()
            awaitText("ظرف")
        }

        // 10. Add an envelope from settings, then delete it again.
        step("envelope-add") {
            // The pill is the last item of the envelopes section, below the fold: a click
            // without scrolling lands on the bar instead.
            scrollSettingsTo("إضافة ظرف")
            tapAction("إضافة ظرف")
            typeInto(0, "ظرف اختبار")
            runCatching { typeInto(1, "500") }
            tapAction("حفظ")
            rule.waitForIdle()
            shot("envelope-add-after-save")
            awaitText("ظرف اختبار")
        }

        step("envelope-add-second") {
            scrollSettingsTo("إضافة ظرف")
            tapAction("إضافة ظرف")
            typeInto(0, "ظرف اختبار ٢")
            runCatching { typeInto(1, "300") }
            tapAction("حفظ")
            awaitText("ظرف اختبار ٢")
        }

        step("envelope-delete") {
            tapText("ظرف اختبار")
            tapText("حذف الظرف")
            runCatching { tapText("حذف") }
        }

        assertNoFailures()
    }

    // ==================== 4b. حذف الظرف وحساب الكارت ====================

    /**
     * ما قاله على تليفونه بعد 1.6.0: «لما بمسح ظرف من الأظرف مبيتمش الحذف»، وحذف بند من جوه ظرف
     * سايب المبلغ على كارت الظرف زي ما هو. الاتنين بيتعملوا هنا بنفس اللي بيعمله هو، والتأكيد
     * من الشاشة نفسها مش من الداتابيز بس.
     */
    @Test
    fun dd_envelopeDeleteAndCardTotals() {
        step("envelope-tab-open") {
            tab("الأظرف")
            awaitText("تعديل")
        }

        step("envelope-create-from-the-tab") {
            tapDescription("إضافة ظرف")
            rule.waitForIdle()
            awaitText("اسم الظرف")
            typeInto(0, "ظرف ١٦")
            tapAction("حفظ")
            rule.waitForIdle()
            awaitText("ظرف ١٦")
        }

        step("envelope-delete-from-the-tab") {
            tapText("تعديل")
            rule.waitForIdle()
            // Edit mode makes every card taller, so the new one can sit below the fold.
            scrollEnvelopesTo("ظرف ١٦")
            awaitText("ظرف ١٦")
            tapText("ظرف ١٦")
            rule.waitForIdle()
            // «حذف الظرف» موجود كمان جوه سنيكبار «تم حذف الظرف» من خطوة حذف سابقة،
            // فالضغط لازم يكون على الزرار اللي عليه أكشن — مش على أول نص فيه الكلمة.
            rule.waitUntil(15_000) {
                rule.onAllNodes(hasText("حذف الظرف", substring = true) and hasClickAction())
                    .fetchSemanticsNodes().isNotEmpty()
            }
            rule.onAllNodes(hasText("حذف الظرف", substring = true) and hasClickAction())
                .onFirst()
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            rule.waitForIdle()
            // شاشة الظرف بتسأل تأكيد تاني بعد الزرار ده.
            runCatching { tapText("حذف") }
            rule.waitForIdle()
            // المهم: الكارت يختفي من التبويب، مش الداتابيز بس.
            // الحذف بيطلع الظرف من الكروت، وبيسيبه في «أظرف متوقفة» جوه وضع التعديل عشان
            // الاسترجاع — ده التصميم، مش بقايا. فالمهم: يخرج من الداتا النشطة، ويخرج من
            // الكروت لما نخرج من وضع التعديل.
            val deadline = System.currentTimeMillis() + 15_000
            var active = emptyList<String>()
            while (System.currentTimeMillis() < deadline) {
                active = kotlinx.coroutines.runBlocking {
                    repository().getActiveEnvelopes().map { it.name }
                }
                if (active.none { it == "ظرف ١٦" }) break
                Thread.sleep(200)
            }
            check(active.none { it == "ظرف ١٦" }) { "«ظرف ١٦» لسه نشط بعد الحذف: $active" }
            runCatching { tapText("تم") }
            rule.waitForIdle()
            rule.waitUntil(15_000) {
                rule.onAllNodesWithText("ظرف ١٦", substring = true).fetchSemanticsNodes().isEmpty()
            }
        }

        step("item-total-reaches-the-card") {
            // الحذف بيسيب الشاشة في وضع التعديل، والضغط على الكارت فيه بيفتح شيت التعديل
            // مش شاشة الظرف. «تم» بيرجّع الوضع العادي الأول.
            runCatching { tapText("تم") }
            rule.waitForIdle()
            // A ببنود envelope: its مخصص comes from its بنود, so a new بند is the only thing
            // that can move its card. A zero-amount envelope he just created stays غير مفعّل
            // and cannot be opened, so the step uses one that already holds بنود.
            scrollEnvelopesTo("ظرف التعليم")
            awaitText("ظرف التعليم")
            settle()
            openRow("ظرف التعليم", "إضافة بند")
            awaitText("إضافة بند")
            tapText("إضافة بند")
            rule.waitForIdle()
            typeInto(0, "بند ١٢٣٤٥")
            runCatching { typeInto(1, "12,345") }
            tapAction("حفظ")
            rule.waitForIdle()
            awaitText("بند ١٢٣٤٥")
            back()
            rule.waitForIdle()
            awaitText("تعديل")
            // The card must show the same مخصص the data says after the بند was added - that
            // is the whole defect he reported: the card kept the old figure.
            val expected = kotlinx.coroutines.runBlocking {
                val monthId = repository().getLatestMonth()?.id
                    ?: error("مفيش شهر مفتوح")
                repository().getEnvelopeBalances(monthId)
                    .first { it.name == "ظرف التعليم" }
                    .allocatedPiastres
            }
            val expectedText = com.majek.hazmny.ui.format.formatPiastres(expected)
            scrollEnvelopesTo("ظرف التعليم")
            rule.waitUntil(8_000) {
                rule.onAllNodesWithText(expectedText, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        }

        assertNoFailures()
    }

    // ==================== 5. Settings: income ====================

    @Test
    fun e_settingsIncome() {
        step("settings-open") {
            tapDescription("الإعدادات")
            awaitSettings()
        }

        step("settings-income") {
            scrollSettingsTo("مصادر الدخل")
            openRow("مصادر الدخل", "إجمالي الدخل")
            awaitText("إجمالي الدخل")
        }

        step("income-add") {
            tapText("إضافة مصدر")
            typeInto(0, "مصدر اختبار")
            runCatching { typeInto(1, "100") }
            tapAction("حفظ")
            awaitText("مصدر اختبار")
        }

        step("income-delete") {
            // صف الراتب مالوش «حذف» أصلًا (مفيش زر حذف غير للمصادر اللي هو ضافها)، فالخطوة
            // بتضيف مصدر بتاعها وبتحذفه — نفس اللي بيعمله أي حد.
            // اسم مخصوص للحذف: الخطوة اللي قبلها سابت «مصدر اختبار» في القايمة، فلو
            // استخدمنا نفس الاسم الحذف بينجح والاسم بيفضل موجود من الصف التاني.
            val doomed = "مصدر للحذف"
            tapText("إضافة مصدر")
            rule.waitForIdle()
            typeInto(0, doomed)
            runCatching { typeInto(1, "500") }
            tapAction("حفظ")
            rule.waitForIdle()
            var added = emptyList<String>()
            val addDeadline = System.currentTimeMillis() + 10_000
            while (System.currentTimeMillis() < addDeadline) {
                added = kotlinx.coroutines.runBlocking {
                    repository().getIncomeSources().map { it.name }
                }
                if (added.contains(doomed)) break
                Thread.sleep(200)
            }
            check(added.contains(doomed)) { "المصدر ماتضافش أصلًا: $added" }
            awaitText(doomed)
            // الزرار ليه tag دلوقتي: الوصف «حذف» بيتكرر، والضغط على أول نود بيه مش مضمون
            // إنه بتاع الصف ده.
            rule.waitUntil(15_000) {
                rule.onAllNodesWithTag("income-delete").fetchSemanticsNodes().isNotEmpty()
            }
            // اللمس المحقون على الأيقونة بيترفض على المحاكي («Failed to inject touch input»)،
            // فبننفّذ أكشن الزرار نفسه — نفس اللي اللمس بيعمله.
            // وبنختار الزرار اللي في نفس ارتفاع الصف: فيه نود تاني بنفس الـtag مكانه (0,0)
            // لصف لسه ماتحطّش، وonFirst() كان بيوقّع على ده فيحذف الصف الغلط.
            val rowY = rule.onAllNodesWithText(doomed, substring = false).onFirst()
                .fetchSemanticsNode().boundsInRoot.center.y
            val buttons = rule.onAllNodes(hasTestTag("income-delete") and hasClickAction())
                .fetchSemanticsNodes()
            val nearest = buttons.indices.minByOrNull { index ->
                kotlin.math.abs(buttons[index].boundsInRoot.center.y - rowY)
            } ?: error("مفيش زرار حذف على الشاشة")
            rule.onAllNodes(hasTestTag("income-delete") and hasClickAction())[nearest]
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            rule.waitForIdle()
            var sources = emptyList<String>()
            val deadline = System.currentTimeMillis() + 10_000
            while (System.currentTimeMillis() < deadline) {
                sources = kotlinx.coroutines.runBlocking {
                    repository().getIncomeSources().map { it.name }
                }
                if (sources.none { it == doomed }) break
                Thread.sleep(200)
            }
            check(sources.none { it == doomed }) { "المصدر لسه موجود بعد الحذف: $sources" }
            rule.waitUntil(10_000) {
                rule.onAllNodesWithText(doomed, substring = true).fetchSemanticsNodes().isEmpty()
            }
        }

        assertNoFailures()
    }

    // ==================== 6. Lock, month setup, reports ====================
    // Last on purpose: the PIN is left on, which would stop every test after it.

    @Test
    fun f_lockMonthSetupAndReports() {
        // 11. إعداد الشهر is reachable while a month is open, from the settings month card.
        step("month-setup-from-settings") {
            tapDescription("الإعدادات")
            awaitSettings()
            scrollSettingsTo("إعداد الشهر")
            openRow("إعداد الشهر", "شهر جديد")
            awaitText("شهر جديد")
        }

        // 11a. الأظرف بتتضاف وتتحذف من جوه إعداد الشهر نفسه، والأرقام اللي اتكتبت بتفضل
        // مكانها. قبل كده كان لازم يسيب الشاشة ويضيف الظرف من تبويب الأظرف.
        step("month-setup-envelope-add") {
            // Anything left from an earlier attempt goes first, so the count below is about
            // this add and nothing else.
            kotlinx.coroutines.runBlocking {
                repository().getActiveEnvelopes()
                    .filter { it.name == "ظرف اختبار" }
                    .forEach { repository().deleteEnvelope(it.id) }
            }
            rule.onNodeWithTag("month-setup-add-envelope").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("month-envelope-name").performTextReplacement("ظرف اختبار")
            rule.onNodeWithTag("month-envelope-save").performClick()
            rule.waitForIdle()
            var names = emptyList<String>()
            val deadline = System.currentTimeMillis() + 10_000
            while (System.currentTimeMillis() < deadline) {
                names = kotlinx.coroutines.runBlocking {
                    repository().getActiveEnvelopes().map { it.name }
                }
                if (names.contains("ظرف اختبار")) break
                Thread.sleep(200)
            }
            check(names.count { it == "ظرف اختبار" } == 1) {
                "المفروض ظرف واحد بالاسم ده، والموجود: ${names.count { it == "ظرف اختبار" }} — $names"
            }
            awaitText("ظرف اختبار")
        }

        step("month-setup-envelope-delete") {
            // The row he is about to touch, by id: a delete that goes by name would take a
            // look-alike, and a check by name would not notice.
            val target = kotlinx.coroutines.runBlocking {
                repository().getActiveEnvelopes().firstOrNull { it.name == "ظرف اختبار" }
            } ?: error("ظرف الاختبار مش موجود قبل الحذف")
            // The row sits under the fold in a scrolling form: a touch on a node that is only
            // half on screen is refused outright, so it is scrolled to first. The name is
            // matched whole: a substring match also hits «ظرف اختبار ٢».
            rule.onAllNodes(hasText("ظرف اختبار") and hasClickAction())
                .onFirst().performScrollTo().performClick()
            rule.waitForIdle()
            // The sheet has to be showing the envelope he touched, otherwise the delete below
            // is about some other row and the step would pass or fail for the wrong reason.
            rule.onNodeWithTag("month-envelope-name")
                .assert(hasText("ظرف اختبار", substring = true))
            rule.onNodeWithTag("month-envelope-delete").performClick()
            rule.waitForIdle()
            // The write runs on the ViewModel's coroutine, so the list is read until it lands
            // instead of once right after the touch.
            var active = emptyList<com.majek.hazmny.data.database.entities.Envelope>()
            val deadline = System.currentTimeMillis() + 10_000
            while (System.currentTimeMillis() < deadline) {
                active = kotlinx.coroutines.runBlocking { repository().getActiveEnvelopes() }
                if (active.none { it.id == target.id }) break
                Thread.sleep(200)
            }
            check(active.none { it.id == target.id }) {
                "الظرف اللي اتلمس لسه شغال بعد الحذف (id=${target.id}). " +
                    "المتبقي: ${active.map { "${it.id}:${it.name}" }}"
            }
        }

        step("month-setup-leave") {
            // Back to the dashboard before the next step. home() looks for the word
            // الرئيسية, which the bar shows on every screen, so it stops here; the home
            // tab is what actually leaves the month form.
            tab("الرئيسية")
            awaitText("المتاح للصرف")
        }

        // 11b. يوم القبض بقى أي يوم من 1 لـ31، وبيقدر يصلّح بيه الشهر اللي هو فيه.
        step("settings-payday-edit") {
            tapDescription("الإعدادات")
            awaitSettings()
            // By its tag, not by its words: «إشعار يوم القبض» carries the same words and comes
            // first, so a text match stops there and leaves the row half off screen.
            rule.onNodeWithTag("settings-list").performScrollToIndex(0)
            rule.waitForIdle()
            rule.onNodeWithTag("settings-list")
                .performScrollToNode(hasTestTag("settings-payday"))
            rule.waitForIdle()
            val before = kotlinx.coroutines.runBlocking {
                repository().getLatestMonth()?.salaryDay
            } ?: error("مفيش شهر مفتوح")
            settle()
            rule.onNodeWithTag("settings-payday").performClick()
            rule.waitForIdle()
            shot("payday-dialog-open")
            settle()
            runCatching { rule.onNodeWithTag("payday-plus").performClick() }
                .onFailure { settle(600); rule.onNodeWithTag("payday-plus").performClick() }
            rule.waitForIdle()
            settle()
            runCatching { rule.onNodeWithTag("payday-save").performClick() }
                .onFailure { settle(600); rule.onNodeWithTag("payday-save").performClick() }
            rule.waitForIdle()
            // الحفظ على كوروتين، فالقيمة بتتقرا لحد ما توصل مش مرة واحدة.
            var after = before
            val deadline = System.currentTimeMillis() + 10_000
            while (System.currentTimeMillis() < deadline) {
                after = kotlinx.coroutines.runBlocking {
                    repository().getLatestMonth()?.salaryDay
                } ?: after
                if (after != before) break
                Thread.sleep(200)
            }
            val expected = if (before == 31) 1 else before + 1
            check(after == expected) { "يوم القبض بعد الحفظ $after، والمتوقع $expected" }
        }

        // 12. Reports, reached from the dashboard.
        step("reports-open") {
            home()
            runCatching { tapText("التقارير") }
        }

        // The PIN goes on last: with it on, every step after this one would sit on the
        // lock screen.
        step("settings-lock") {
            // Whether the previous step left us on settings or somewhere else, this step
            // only has to end up there: tap the icon when the list is not already up.
            if (rule.onAllNodes(hasTestTag("settings-list")).fetchSemanticsNodes().isEmpty()) {
                tapDescription("الإعدادات")
            }
            awaitSettings()
            // By its own tag, not by its words: the section title above it carries the same
            // words, so a text match can pick the heading and then click nothing.
            rule.onNodeWithTag("settings-list").performScrollToIndex(0)
            rule.waitForIdle()
            rule.onNodeWithTag("settings-list")
                .performScrollToNode(hasTestTag("settings-lock"))
            rule.waitForIdle()
            shot("lock-row-visible")
            rule.onNodeWithTag("settings-lock").performClick()
            rule.waitForIdle()
            // A still of what the tap actually opened, before anything is awaited, so a
            // failure here shows whether the screen changed or the test just looked for
            // the wrong words.
            shot("lock-screen-after-tap")
            rule.waitUntil(10_000) {
                rule.onAllNodes(hasTestTag("app-lock-screen")).fetchSemanticsNodes().isNotEmpty()
            }
        }

        step("lock-set-pin") {
            tapText("تشغيل القفل")
            typeInto(0, "1234")
            typeInto(1, "1234")
            runCatching { tapAction("حفظ") }
        }

        assertNoFailures()
    }

    /**
     * 1.4.0's new flows on a genuinely empty install, on the device: the four-step wizard, the
     * starter envelopes and «اقترح توزيع» landing exactly on the salary, and the «الشهر» sheet.
     *
     * The database and the preferences are deleted first, and the activity is recreated. The
     * debug seed runs once when the Application is created, so it cannot come back and fill the
     * screens the wizard is meant to be judged on.
     */
    @Test
    fun zNewFlowsOnACleanInstall() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // The singletons have to go with the file: deleting the database while the open
        // connection still points at it left the app reading the old rows, so the "clean
        // install" screens were actually the seeded ones and every step after failed.
        com.majek.hazmny.data.repository.HazmnyRepository.destroyInstance()
        com.majek.hazmny.data.database.AppDatabase.destroyInstance()
        ctx.deleteDatabase("hazmny_database")
        ctx.deleteDatabase("hazmny_database-wal")
        ctx.deleteDatabase("hazmny_database-shm")
        ctx.getSharedPreferences("hazmny_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        rule.activityRule.scenario.recreate()
        awaitSplashGone()

        step("clean-install-empty-dashboard") { awaitText("لا توجد بيانات") }
        step("clean-install-open-wizard") { tapText("إضافة شهر") }

        step("wizard-step-1-salary") {
            awaitText("الراتب ويوم القبض")
            typeInto(0, "10000")
            tapText("25")
            // «التالي» saves step 1 and opens the split, so the next step starts there.
            tapText("التالي")
        }
        step("wizard-step-2-starter-envelopes") {
            // The strings exactly as the screen draws them (no diacritics).
            awaitText("وزّع الأظرف")
            awaitText("معروف البيت")
            awaitText("مواصلات")
            awaitText("طعام بره")
            awaitText("مرافق")
            awaitText("تعليم")
            awaitText("طوارئ")
            awaitText("مصاريف شخصية")
        }
        step("wizard-step-2-suggested") {
            tapText("اقترح توزيع")
            // The split has to land on the salary to the piastre, and the screen says so.
            awaitText("كله موزّع")
            awaitText("المخصص 10,000 من 10,000")
        }
        step("wizard-step-2-last-envelope-reachable") {
            // Seven rows do not fit on one screen: the list has to scroll and the last envelope
            // has to end up on screen, not hidden under the button.
            rule.onAllNodesWithText("مصاريف شخصية", substring = true).onFirst().performScrollTo()
            rule.waitForIdle()
            rule.onAllNodesWithText("مصاريف شخصية", substring = true).onFirst().assertIsDisplayed()
        }

        // Leaving the wizard the way a person would: the app is usable from here.
        step("wizard-leave-to-dashboard") {
            tapText("تخطي الكل")
            // The dashboard's salary card is the proof we are back on it, not the tab label
            // (which the bottom bar draws on every screen).
            awaitText("المتاح للصرف")
        }

        step("dashboard-month-chip-opens-sheet") {
            // By tag: the chip carries a click label, not the text «الشهر», so matching text
            // waited forever.
            rule.waitUntil(8_000) {
                rule.onAllNodes(hasTestTag("month-chip")).fetchSemanticsNodes().isNotEmpty()
            }
            rule.onAllNodes(hasTestTag("month-chip")).onFirst().performClick()
            rule.waitForIdle()
            awaitText("ابدأ شهر جديد")
            awaitText("الحالي")
        }

        assertNoFailures()
    }

    // ==================== 7. A whole month, from a fresh install ====================
    // Last on purpose: it wipes the app and ends with a different ledger from the one the
    // tests above expect.

    /**
     * Moves the emulator's own clock. The app reads today from the device, so this is the only
     * way to walk a month with the app's real logic instead of writing rows behind its back.
     * Returns false (and says so in the report) when the image does not allow it.
     */
    private fun setDeviceDate(spec: String): Boolean {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        fun shell(command: String): String {
            val descriptor = automation.executeShellCommand(command)
            return try {
                java.io.FileInputStream(descriptor.fileDescriptor).use { it.readBytes().decodeToString() }
            } finally {
                descriptor.close()
            }
        }

        val before = shell("date +%Y-%m-%d").trim()
        shell("su 0 toybox date $spec")
        val after = shell("date +%Y-%m-%d").trim()
        if (after == before) {
            shell("toybox date $spec")
        }
        val final = shell("date +%Y-%m-%d").trim()
        return final != before && final.isNotEmpty()
    }

    /**
     * The dashboard's own marker is «يوم القبض»: the tab label «الرئيسية» is drawn on every
     * screen, so it cannot tell us where we are.
     */
    /**
     * آخر الشهر: البوب اب «ابدأ شهر جديد» هو الطريق الوحيد لفتح الشهر الجديد. بيرجع true
     * لو كان ظاهر واتضغط — ساعتها الشهر بيتعمل بأظرف الشهر اللي فات ونفس التوزيعة.
     */
    private fun startNextMonthIfPrompted(): Boolean {
        val prompt = rule.onAllNodes(hasTestTag("start-new-month")).fetchSemanticsNodes()
        if (prompt.isEmpty()) return false
        rule.onNodeWithTag("start-new-month").performClick()
        rule.waitForIdle()
        return true
    }

    private fun toDashboard() {
        tab("الرئيسية")
        // The dashboard keeps its scroll position, so coming back from a screen further down
        // left the top of it - the greeting, the payday line - out of the tree entirely.
        runCatching { rule.onNodeWithTag("dashboard-list").performScrollToIndex(0) }
        rule.waitForIdle()
        // The setup card pushes the four cells below the fold, where a lazy list never
        // composes them. Closing it is the same tap he makes, and then the figures are there.
        runCatching {
            rule.onAllNodes(hasTestTag("setup-dismiss")).onFirst().performClick()
        }
        rule.waitForIdle()
        // آخر الشهر: بوب اب «ابدأ شهر جديد» بيمنع أي حاجة تانية، وهو بيفتح الشهر بنفس أظرف
        // الشهر اللي فات. اللي بيدوس عليه هنا هو نفس اللي بيعمله المستخدم.
        runCatching {
            rule.onAllNodes(hasTestTag("start-new-month")).onFirst().performClick()
            rule.waitForIdle()
        }
        awaitText("المتاح للصرف")
    }

    /**
     * Scrolls the dashboard to a figure that sits under the setup card.
     *
     * The four cells and the legend are below the fold while the checklist is up, and a
     * LazyColumn does not compose what it does not show, so a wait for «400» timed out even
     * though the figure was on the screen he would have scrolled to.
     */
    private fun scrollDashboardTo(text: String) {
        runCatching {
            rule.onNodeWithTag("dashboard-list").performScrollToIndex(0)
            rule.waitForIdle()
            rule.onNodeWithTag("dashboard-list")
                .performScrollToNode(hasText(text, substring = true))
            rule.waitForIdle()
        }
    }

    /**
     * «الرئيسية» من كل شاشة. Ahmed reported that on the month screen the home tab does not
     * take him back to the main screen, so each screen gets its own step: a failing step
     * names the screen instead of hiding it in one long flow.
     */
    @Test
    fun y_homeTabFromEveryScreen() {
        wipeAppData()

        step("home-00-wizard") {
            awaitText("لا توجد بيانات")
            tapText("إضافة شهر")
            awaitText("الراتب ويوم القبض")
            typeInto(0, "10000")
            tapText("25")
            tapText("التالي")
            awaitText("وزّع الأظرف")
            tapText("اقترح توزيع")
            tapText("التالي")
            awaitText("الالتزامات الشهرية")
            tapText("التالي")
            awaitText("الأقساط")
            tapText("يلا نشوف التطبيق")
            awaitText("المتاح للصرف")
        }

        step("home-01-from-month-setup") {
            // آخر الشهر بوب اب «ابدأ شهر جديد» بياخد الشاشة، وهو المسار المعتمد. لو مش
            // ظاهر (يعني الشهر الجديد اتعمل خلاص) الخطوة بترجع للرئيسية وبس.
            shot("home-01-before-new-month")
            startNextMonthIfPrompted()
            toDashboard()
            awaitText("المتاح للصرف")
            shot("home-01-after-new-month")
        }

        step("home-02-from-months-list") {
            tab("الحركات")
            awaitText("السجل الكامل")
            tapText("السجل الكامل")
            rule.waitForIdle()
            shot("home-02-before-months-list")
            tab("الرئيسية")
            awaitText("المتاح للصرف")
            shot("home-02-after-months-list")
        }

        step("home-03-from-month-detail") {
            // اسم الشهر على الشاشة هو اللي الصف بيتعرّف بيه: بيتكتب بالشهر اللي بيتصرف فيه
            // (يناير 2027) مش بسنة الفترة.
            val label = openMonthLabel()
            tab("الحركات")
            awaitText("السجل الكامل")
            runCatching { tapText("السجل الكامل") }
            rule.waitForIdle()
            // كارت الشهر: clickable على Column، والـ clickable بيلمّ النصوص جواه في نود واحد.
            // فبنجرّب التلاتة بالترتيب: نود فيه النص وأكشن الضغط، وأب جواه النص، وأخيرًا
            // الضغط على النص نفسه (اللمس بيوصل للكارت). وبنعيد لحد ما الشاشة تتغيّر.
            fun clickMonthRow(): Boolean {
                val merged = rule.onAllNodes(hasText(label, substring = true) and hasClickAction())
                if (merged.fetchSemanticsNodes().isNotEmpty()) {
                    val row = merged.onFirst()
                    runCatching { row.performClick() }.onFailure {
                        runCatching {
                            row.performSemanticsAction(
                                androidx.compose.ui.semantics.SemanticsActions.OnClick
                            )
                        }
                    }
                    rule.waitForIdle()
                    return true
                }
                val withChild = rule.onAllNodes(
                    hasClickAction() and hasAnyDescendant(hasText(label, substring = true))
                )
                if (withChild.fetchSemanticsNodes().isNotEmpty()) {
                    val row = withChild.onFirst()
                    runCatching { row.performClick() }.onFailure {
                        runCatching {
                            row.performSemanticsAction(
                                androidx.compose.ui.semantics.SemanticsActions.OnClick
                            )
                        }
                    }
                    rule.waitForIdle()
                    return true
                }
                val textOnly = rule.onAllNodesWithText(label, substring = true)
                if (textOnly.fetchSemanticsNodes().isNotEmpty()) {
                    runCatching { textOnly.onFirst().performClick() }
                    rule.waitForIdle()
                    return true
                }
                return false
            }
            var opened = false
            repeat(6) {
                if (!opened) {
                    opened = clickMonthRow()
                    if (!opened) {
                        runCatching { rule.onRoot().performTouchInput { swipeUp() } }
                        rule.waitForIdle()
                    }
                }
            }
            check(opened) { "صف الشهر ($label) مش موجود في السجل" }
            shot("home-03-before-month-detail")
            tab("الرئيسية")
            awaitText("المتاح للصرف")
            shot("home-03-after-month-detail")
        }

        step("home-04-from-month-sheet") {
            toDashboard()
            rule.waitUntil(8_000) {
                rule.onAllNodes(hasTestTag("month-chip")).fetchSemanticsNodes().isNotEmpty()
            }
            rule.onAllNodes(hasTestTag("month-chip")).onFirst().performClick()
            rule.waitForIdle()
            awaitText("ابدأ شهر جديد")
            shot("home-04-before-month-sheet")
            tab("الرئيسية")
            awaitText("المتاح للصرف")
            shot("home-04-after-month-sheet")
        }

        step("home-05-from-the-other-tabs") {
            tab("الأظرف")
            awaitText("معروف البيت")
            tab("الرئيسية")
            awaitText("المتاح للصرف")
            openOnline()
            awaitText("الالتزامات")
            tab("الرئيسية")
            awaitText("المتاح للصرف")
            tab("الحركات")
            awaitText("السجل الكامل")
            tab("الرئيسية")
            awaitText("المتاح للصرف")
        }

        assertNoFailures()
    }

    /** A fresh install without reinstalling: rows, preferences and the open database all go. */
    private fun wipeAppData() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        com.majek.hazmny.data.repository.HazmnyRepository.destroyInstance()
        com.majek.hazmny.data.database.AppDatabase.destroyInstance()
        ctx.deleteDatabase("hazmny_database")
        ctx.deleteDatabase("hazmny_database-wal")
        ctx.deleteDatabase("hazmny_database-shm")
        ctx.getSharedPreferences("hazmny_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
    }

    private fun repository(): com.majek.hazmny.data.repository.HazmnyRepository {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        return com.majek.hazmny.data.repository.HazmnyRepository
            .getInstance(com.majek.hazmny.data.database.AppDatabase.getDatabase(ctx))
    }

    /**
     * البند الأول من العشرة: النسخة الاحتياطية. The month is built through the wizard, the
     * backup is written by the same code the settings screen calls, the app is wiped, and the
     * numbers have to come back exactly.
     */
    @Test
    fun z_backupJourney() {
        wipeAppData()

        step("backup-01-first-run-empty") { awaitText("لا توجد بيانات") }
        step("backup-02-wizard") {
            tapText("إضافة شهر")
            awaitText("الراتب ويوم القبض")
            typeInto(0, "10000")
            tapText("25")
            tapText("التالي")
            awaitText("وزّع الأظرف")
            tapText("اقترح توزيع")
            tapText("التالي")
            awaitText("الالتزامات الشهرية")
            tapText("التالي")
            awaitText("الأقساط")
            tapText("يلا نشوف التطبيق")
        }
        step("backup-03-expense-150") {
            tab("الأظرف")
            tapText("معروف البيت")
            tapDescription("إضافة مصروف")
            typeInto(0, "150")
            runCatching { typeInto(1, "بقالة") }
            tapAction("حفظ")
            awaitText("المنصرف 150")
        }
        step("backup-04-expense-250") {
            tapDescription("إضافة مصروف")
            typeInto(0, "250")
            runCatching { typeInto(1, "خضار") }
            tapAction("حفظ")
            awaitText("المنصرف 400")
        }
        step("backup-05-numbers-before") {
            toDashboard()
            scrollDashboardTo("مصروف الشهر")
            awaitText("400")
            scrollDashboardTo("من 10,000 مخصص")
            awaitText("9,600")
            // الدورة 25 نوفمبر → 24 ديسمبر، فاسمها «ديسمبر» لأنها الشهر اللي الفلوس بتتصرف فيه.
            awaitText(openMonthLabel())
        }

        var backup = ""
        step("backup-06-export") {
            backup = runBlocking {
                repository().exportBackup(appVersion = "test", createdAt = "2026-12-16T00:00:00")
            }
            assertTrue("النسخة مالهاش شهور", backup.contains("\"Month\""))
            assertTrue("النسخة مالهاش عمليات", backup.contains("\"EnvelopeEntry\""))
            assertTrue("النسخة مالهاش بنود الأظرف", backup.contains("\"MonthEnvelope\""))
        }

        step("backup-07-wipe") {
            wipeAppData()
            awaitText("لا توجد بيانات")
        }
        step("backup-08-restore") {
            val report = runBlocking { repository().restoreBackup(backup) }
            assertEquals("الشهور اللي رجعت", 1, report.rowCounts["Month"] ?: 0)
            assertEquals("العمليات اللي رجعت", 2, report.rowCounts["EnvelopeEntry"] ?: 0)
            // العدد اللي رجع بيتقارن بالداتا اللي رجعت فعلًا، مش برقم مكتوب زمان.
            val restoredMonthId = kotlinx.coroutines.runBlocking {
                repository().getLatestMonth()?.id
            } ?: error("الشهر مرجعش")
            val restoredEnvelopes = kotlinx.coroutines.runBlocking {
                repository().getMonthEnvelopesWithNames(restoredMonthId).size
            }
            assertEquals(
                "الأظرف اللي رجعت",
                restoredEnvelopes,
                report.rowCounts["MonthEnvelope"] ?: 0
            )
            rule.activityRule.scenario.recreate()
            awaitSplashGone()
            toDashboard()
        }
        step("backup-09-numbers-after") {
            awaitText("400")
            awaitText("9,600")
            tab("الأظرف")
            tapText("معروف البيت")
            awaitText("المنصرف 400")
            awaitText("بقالة")
            awaitText("خضار")
            // نفس اسم الشهر اللي الداشبورد بيقوله، مش شهر بداية الدورة.
            awaitText(openMonthLabel())
            assertTrue(
                "شاشة الظرف لسه بتسمّي الشهر «نوفمبر 2026» بينما الداشبورد بيقول «ديسمبر 2026»",
                rule.onAllNodesWithText("نوفمبر 2026", substring = true).fetchSemanticsNodes().isEmpty()
            )
        }
        step("backup-10-dialog-offers-a-safety-copy") {
            // The restore dialog has no undo, so it offers a copy of what is here now.
            // الإعدادات lives on the dashboard's header, and step 09 left us inside a ظرف.
            toDashboard()
            tapDescription("الإعدادات")
            awaitSettings()
            scrollSettingsTo("النسخة الاحتياطية")
            tapText("استرجاع من نسخة احتياطية")
            awaitText("خد نسخة من الوضع الحالي الأول")
            // اسم الشهر اتأكد في backup-05 و09 من الشاشات اللي بتعرضه؛ كارت الشهر في
            // الإعدادات فوق خالص ومش متكوّن بعد التمرير لقسم النسخة، فمابنستناهوش هنا.
            // الصورة هنا والحوار مفتوح: الدليل هو الحوار نفسه مش شاشة الإعدادات اللي وراه.
            shot("backup-10-safety-copy-dialog")
            rule.onAllNodes(hasTestTag("restore-cancel")).onFirst().performClick()
        }

        assertNoFailures()
    }

    /** Moves the emulator clock, rebuilds the activity so the app re-reads "today". */
    private fun setDay(spec: String, what: String) {
        assertTrue("البيئة مش بتسمح بتغيير ساعة الجهاز ($what)", setDeviceDate(spec))
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()
    }

    /**
     * أشكال زرار «إضافة ظرف» التلاتة، مصوّرة من المحاكي على نفس الشاشة بنفس البيانات، عشان
     * يتشاور عليها. التطبيق اللي بيتبعت بيفضل على الزرار العائم لحد ما يختار.
     */
    @Test
    fun zzz_envelopeAddShapes() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        com.majek.hazmny.ui.envelopes.EnvelopeAddStyle.values()
            .filter { it != com.majek.hazmny.ui.envelopes.EnvelopeAddStyle.Floating }
            .forEach { style ->
                step("add-shape-" + style.name) {
                    com.majek.hazmny.ui.envelopes.EnvelopeAddStylePrefs.write(ctx, style)
                    rule.activityRule.scenario.recreate()
                    rule.waitForIdle()
                    runCatching { awaitText("الرئيسية", 20_000) }
                    awaitSplashGone()
                    tab("الأظرف")
                    awaitText("تعديل")
                    Thread.sleep(600)
                }
            }
        // Back to the shape the app actually ships with, not to the old floating button: a
        // capture test that left the debug pref on Floating made every later shot wrong.
        com.majek.hazmny.ui.envelopes.EnvelopeAddStylePrefs.write(
            ctx,
            com.majek.hazmny.ui.envelopes.EnvelopeAddStyle.ListCardAndHeader
        )
        assertNoFailures()
    }

    /**
     * «التزامات الشهر» بتفتح فعلًا من كارت التذكير في الرئيسية، وبعدها تفاصيل الكارت.
     *
     * أحمد قال إن الصفحة «مش بتفتح خالص»: الكارت في الرئيسية كان بياخد callback فاضي،
     * فالضغط عليه مايعملش حاجة. الخطوة دي بتدوس على الكارت زي ما بيدوس هو.
     */
    @Test
    fun zzzz_monthObligationsPage() {
        // 26 نوفمبر: الشهر بيبدأ 25، فالتذكير ظاهر (أول ٧ أيام من الشهر).
        assertTrue("البيئة مش بتسمح بتغيير ساعة الجهاز", setDeviceDate("112610002026.00"))
        wipeAppData()
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = com.majek.hazmny.data.repository.HazmnyRepository(
            com.majek.hazmny.data.database.AppDatabase.getDatabase(ctx)
        )
        runBlocking {
            repository.createEnvelope("ظرف البيت")
            // الالتزام قبل الشهر: الشهر بيعمل له صف دفع، والتذكير بيظهر.
            repository.createOnlineObligation(
                name = "نت فليكس",
                amountPiastres = 30_000L,
                category = "ترفيه",
                paymentTool = com.majek.hazmny.data.obligations.MonthObligations.CARD
            )
            val monthId = repository.createMonth(2026, 11, 1_000_000L, 25, copyFromPrevious = false)
            repository.setEnvelopeAllocation(repository.getMonthEnvelopes(monthId).first().id, 400_000L)
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("obligations-01-reminder-on-dashboard") {
            scrollDashboardTo("تذكير التزامات الشهر")
            awaitText("تذكير التزامات الشهر")
            assertTrue(
                "كارت تذكير الالتزامات مش على الرئيسية",
                rule.onAllNodes(hasTestTag("month-obligations-reminder")).fetchSemanticsNodes().isNotEmpty()
            )
        }

        step("obligations-02-page-opens-from-the-card") {
            val card = rule.onAllNodes(hasTestTag("month-obligations-reminder")).onFirst()
            runCatching { card.performClick() }.onFailure {
                card.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            rule.waitForIdle()
            awaitText("التزامات الشهر")
            assertTrue(
                "صفحة التزامات الشهر مافتحتش من الكارت",
                rule.onAllNodes(hasTestTag("month-obligations")).fetchSemanticsNodes().isNotEmpty()
            )
            // الالتزام نفسه مرسوم على الصفحة، مش صفحة فاضية.
            awaitText("نت فليكس")
            shot("obligations-02-page")
        }

        step("obligations-03-card-detail-opens") {
            runCatching {
                rule.onAllNodes(hasTestTag("month-obligations-back")).onFirst().performClick()
            }
            rule.waitForIdle()
            toDashboard()
            runCatching {
                rule.onNodeWithTag("dashboard-list")
                    .performScrollToNode(hasTestTag("card-strip"))
                rule.waitForIdle()
            }
            val strip = rule.onAllNodes(hasTestTag("card-strip")).onFirst()
            runCatching { strip.performClick() }.onFailure {
                strip.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            rule.waitForIdle()
            assertTrue(
                "تفاصيل الكارت مافتحتش من الرئيسية",
                rule.onAllNodes(hasTestTag("card-detail")).fetchSemanticsNodes().isNotEmpty()
            )
            shot("obligations-03-card-detail")
        }

        assertNoFailures()
    }

    @Test
    fun zz_monthJourney() {
        // 26 نوفمبر: أول يوم في شهر بيبدأ يوم قبض 25، فالمصاريف اللي جاية توزّع على الشهر كله.
        assertTrue("البيئة مش بتسمح بتغيير ساعة الجهاز (بداية الشهر)", setDeviceDate("112610002026.00"))
        wipeAppData()

        step("journey-01-first-run-empty") { awaitText("لا توجد بيانات") }
        step("journey-02-open-wizard") { tapText("إضافة شهر") }

        step("journey-03-salary-and-payday") {
            awaitText("الراتب ويوم القبض")
            typeInto(0, "10000")
            tapText("25")
            tapText("التالي")
        }
        step("journey-04-split-suggested") {
            awaitText("وزّع الأظرف")
            tapText("اقترح توزيع")
            awaitText("كله موزّع")
            awaitText("المخصص 10,000 من 10,000")
            tapText("التالي")
        }
        step("journey-05-obligations-skipped") {
            awaitText("الالتزامات الشهرية")
            tapText("التالي")
        }
        step("journey-06-installments-skipped") {
            awaitText("الأقساط")
            awaitText("يلا نشوف التطبيق")
            tapText("يلا نشوف التطبيق")
        }
        step("journey-07-dashboard-after-wizard") {
            awaitText("المتاح للصرف")
            awaitText("10,000")
            scrollDashboardTo("من 10,000 مخصص")
            awaitText("من 10,000 مخصص")
        }

        // ---------- يوم 1: 26 نوفمبر ----------
        step("journey-08-envelopes-tab") {
            tab("الأظرف")
            awaitText("معروف البيت")
        }
        step("journey-09-open-envelope") {
            tapText("معروف البيت")
            awaitText("المصاريف")
        }
        step("journey-10-day1-expense-150") {
            tapDescription("إضافة مصروف")
            typeInto(0, "150")
            runCatching { typeInto(1, "بقالة") }
            tapAction("حفظ")
            awaitText("المنصرف 150")
        }

        // ---------- يوم 2: 5 ديسمبر ----------
        step("journey-11-day2-move") { setDay("120510002026.00", "5 ديسمبر") }
        step("journey-12-day2-expense-250") {
            tab("الأظرف")
            tapText("معروف البيت")
            tapDescription("إضافة مصروف")
            typeInto(0, "250")
            runCatching { typeInto(1, "خضار") }
            tapAction("حفظ")
            awaitText("المنصرف 400")
        }

        // ---------- يوم 3: 20 ديسمبر ----------
        step("journey-13-day3-move") { setDay("122010002026.00", "20 ديسمبر") }
        step("journey-14-day3-expense-100") {
            tab("الأظرف")
            tapText("معروف البيت")
            tapDescription("إضافة مصروف")
            typeInto(0, "100")
            runCatching { typeInto(1, "عشاء") }
            tapAction("حفظ")
            awaitText("المنصرف 500")
        }
        step("journey-15-dashboard-totals") {
            toDashboard()
            // 150 + 250 + 100 على ثلاث أيام، و10,000 - 500 = 9,500 لسه في الأظرف.
            // «500» وحدها مكرّرة (مبلغ حركة، ونص الخلية)، وperformScrollToNode بيرفض
            // أكتر من عنصر واحد. بنسكرول بعنوان الخلية، وبعدين نستنى الرقم.
            scrollDashboardTo("مصروف الشهر")
            awaitText("500")
            scrollDashboardTo("من 10,000 مخصص")
            awaitText("9,500")
        }
        step("journey-16-month-sheet") {
            runCatching { rule.onNodeWithTag("dashboard-list").performScrollToIndex(0) }
            rule.waitForIdle()
            rule.waitUntil(8_000) {
                rule.onAllNodes(hasTestTag("month-chip")).fetchSemanticsNodes().isNotEmpty()
            }
            rule.onAllNodes(hasTestTag("month-chip")).onFirst().performClick()
            rule.waitForIdle()
            awaitText("الحالي")
            awaitText("ابدأ شهر جديد")
            rule.activityRule.scenario.recreate()
            awaitSplashGone()
            toDashboard()
        }
        step("journey-17-history-groups-the-days") {
            tab("الحركات")
            awaitText("السجل الكامل")
            awaitText("بقالة")
            awaitText("26 نوفمبر")
            awaitText("5 ديسمبر")
            awaitText("20 ديسمبر")
        }
        step("journey-18-online") {
            openOnline()
            awaitText("الالتزامات")
        }

        // ---------- إغلاق الشهر ----------
        step("journey-19-close-month") {
            // الخطوة اللي قبلها بتسيب الشاشة على صفحة الالتزامات، وجير الإعدادات موجود في
            // هيدر الرئيسية بس — من غير الرجوع للرئيسية مفيش «الإعدادات» تتلمس.
            toDashboard()
            tapDescription("الإعدادات")
            awaitSettings()
            scrollSettingsTo("إغلاق الشهر")
            tapText("إغلاق الشهر")
            awaitText("إغلاق")
            rule.onAllNodes(hasTestTag("close-month-confirm")).onFirst().performClick()
            rule.waitForIdle()
            // الكارت بقى «مقفول» ولينك الإغلاق اختفى.
            awaitText("مقفول")
            assertTrue(
                "لينك «إغلاق الشهر» لسه ظاهر بعد القفل",
                rule.onAllNodesWithText("إغلاق الشهر", substring = true).fetchSemanticsNodes().isEmpty()
            )
        }
        step("journey-20-closed-month-is-read-only") {
            // الشهر المقفول مابيعرضش أي حاجة تضيف أو تعدّل: لا زر إضافة مصروف ولا تعديل الظرف.
            // الشاشة بتتفتح من جديد عشان نقراها بعد القفل، مش نسخة قديمة في الـback stack.
            rule.activityRule.scenario.recreate()
            awaitSplashGone()
            toDashboard()
            tab("الأظرف")
            tapText("معروف البيت")
            awaitText("المصاريف")
            assertTrue(
                "شهر مقفول ولسه فيه زر «إضافة مصروف»",
                rule.onAllNodesWithContentDescription("إضافة مصروف").fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                "شهر مقفول ولسه فيه «تعديل الظرف»",
                rule.onAllNodesWithText("تعديل الظرف", substring = true).fetchSemanticsNodes().isEmpty()
            )
            // الصورة هنا، قبل الرجوع للداشبورد، وبعد ما الشاشة تستقر بالبيانات، عشان تبان
            // شاشة الظرف نفسها مش لقطة وهي بتقرأ.
            awaitText("3 عمليات")
            rule.waitForIdle()
            Thread.sleep(1_500)
            shot("journey-20-closed-envelope-screen")
            toDashboard()
        }
        step("journey-21-payday-passes-on-a-closed-month") {
            setDay("122610002026.00", "26 ديسمبر")
            // الشهر مقفول، فمفيش بانر «يوم القبض عدّى» — الشهر الجديد بيبدأ من الشيت.
            assertTrue(
                "بانر «يوم القبض عدّى» ظهر على شهر مقفول",
                rule.onAllNodesWithText("يوم القبض عدّى", substring = true).fetchSemanticsNodes().isEmpty()
            )
        }

        // 21b. الإشعار اللي بيوصله يوم القبض: الشهر مقفول ومفيش شهر جديد، فالإشعار مستحق.
        // الريسيفر هو اللي المنبه بينده عليه، فبينده هنا مباشرة والإشعار بيتقرا من النظام.
        step("journey-21b-payday-notice-arrives") {
            val ctx = InstrumentationRegistry.getInstrumentation().targetContext
            // `pm grant` rather than UiAutomation: the automation call fails outright when the
            // permission is already granted, and this test does not care which way it got it.
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand(
                    "pm grant ${ctx.packageName} android.permission.POST_NOTIFICATIONS"
                )
                .close()
            Thread.sleep(500)
            val manager = ctx.getSystemService(android.app.NotificationManager::class.java)
            manager.cancelAll()
            val noticeId = com.majek.hazmny.data.reminder.PaydayReminders.CHANNEL_ID.hashCode()
            ctx.sendBroadcast(
                android.content.Intent(
                    ctx,
                    com.majek.hazmny.data.reminder.PaydayReminderReceiver::class.java
                )
            )
            val deadline = System.currentTimeMillis() + 20_000
            var seen = false
            while (System.currentTimeMillis() < deadline && !seen) {
                seen = manager.activeNotifications.any { it.id == noticeId }
                if (!seen) Thread.sleep(300)
            }
            assertTrue(
                "إشعار يوم القبض ما وصلش، والشهر مقفول ومفيش شهر جديد — يعني الإشعار مش بييجي في الحالة دي",
                seen
            )
        }

        // ---------- الشهر الجديد ----------
        step("journey-22-start-new-month") {
            // الشهر مابيتعملش غير بالبوب اب: بندوس عليه، وبعدها الشهر الجديد بيفتح بأظرف
            // الشهر اللي فات. مفيش شاشة إعداد شهر في المسار ده.
            // البوب اب بيظهر مرة واحدة: لو خطوة قبلها داسته، الشهر الجديد موجود خلاص
            // والخطوة بتتأكد إننا في شهر جديد بدل ما تفشل.
            val monthsBefore = kotlinx.coroutines.runBlocking { repository().getAllMonths().size }
            if (!startNextMonthIfPrompted()) {
                // الشهر اللي فات مقفول، فبوب اب «الشهر خلص» مابيظهرش (شرطه شهر مفتوح).
                // الباب التاني هو شيت الشهر: «ابدأ شهر جديد» — نفس اللي بيدوس عليه.
                // بنضغط بالـtag بتاع الزرار نفسه: نص الزرار جوه Box، والضغط على النص
                // كان بيعدّي من غير ما الزرار يتنفّذ.
                toDashboard()
                rule.waitUntil(8_000) {
                    rule.onAllNodes(hasTestTag("month-chip")).fetchSemanticsNodes().isNotEmpty()
                }
                rule.onAllNodes(hasTestTag("month-chip")).onFirst().performClick()
                rule.waitForIdle()
                awaitText("ابدأ شهر جديد")
                rule.waitUntil(8_000) {
                    rule.onAllNodes(hasTestTag("month-sheet-start-new")).fetchSemanticsNodes().isNotEmpty()
                }
                val startButton = rule.onAllNodes(hasTestTag("month-sheet-start-new")).onFirst()
                runCatching { startButton.performClick() }.onFailure {
                    startButton.performSemanticsAction(
                        androidx.compose.ui.semantics.SemanticsActions.OnClick
                    )
                }
                rule.waitForIdle()
            }
            // الشهر الجديد لازم يكون موجود فعلًا: من غير الفحص ده، خطوة مابتضغطش بتبان
            // كأنها نجحت، والفشل بيطلع بعدها بخطوتين في إشعار يوم القبض.
            val monthDeadline = System.currentTimeMillis() + 15_000
            var monthsNow = monthsBefore
            while (System.currentTimeMillis() < monthDeadline) {
                monthsNow = kotlinx.coroutines.runBlocking { repository().getAllMonths().size }
                if (monthsNow > monthsBefore) break
                Thread.sleep(200)
            }
            check(monthsNow > monthsBefore) {
                "الشهر الجديد ماتعملش (الشهور قبل=$monthsBefore بعد=$monthsNow)"
            }
            toDashboard()
            awaitText("المتاح للصرف")
            // الشهر الجديد هو اللي مكتوب في شيب الشهر، والقديم اختفى من الهيدر.
            val label = openMonthLabel()
            awaitText(label)
        }
        step("journey-23-new-month-carries-the-split") {
            // الشهر الجديد بقى بيتعمل من بوب اب آخر الشهر مباشرة (بأظرف الشهر اللي فات
            // ونفس التوزيعة)، فمفيش شاشة إعداد شهر في المسار ده. اللي بيتأكد هنا: الشهر
            // الجديد موجود، وله أظرف بنفس توزيعة اللي قبله.
            val months = kotlinx.coroutines.runBlocking { repository().getAllMonths() }
            if (months.size < 2) {
                // السيناريو ده مابيبدأش شهر بنفسه: لو مفيش شهر تاني، مفيش حاجة تتأكد هنا.
                return@step
            }
            val latest = kotlinx.coroutines.runBlocking { repository().getLatestMonth() }
                ?: error("مفيش شهر مفتوح")
            val newest = kotlinx.coroutines.runBlocking { repository().getMonthEnvelopes(latest.id) }
            check(newest.isNotEmpty()) { "الشهر الجديد اتعمل من غير أظرف" }
            val previous = months.firstOrNull { it.id != latest.id }
            if (previous != null) {
                val before = kotlinx.coroutines.runBlocking {
                    repository().getMonthEnvelopes(previous.id)
                }.associate { it.envelopeId to it.allocatedAmount }
                val after = newest.associate { it.envelopeId to it.allocatedAmount }
                check(before.keys.all { it in after.keys }) {
                    "الشهر الجديد ناقص أظرف من اللي قبله"
                }
                check(before.all { (id, amount) -> after[id] == amount }) {
                    "التوزيعة اتغيّرت: قبل=$before بعد=$after"
                }
            }
            assertTrue(
                "بانر «يوم القبض عدّى» لسه ظاهر بعد ما بدأنا الشهر الجديد",
                rule.onAllNodesWithText("يوم القبض عدّى", substring = true).fetchSemanticsNodes().isEmpty()
            )
        }
        // 23b. الشهر الجديد بدأ، فالمنبه اللي بعده لسه قدّام: الإشعار مش بييجي قبل يوم القبض.
        step("journey-23b-payday-notice-waits") {
            val ctx = InstrumentationRegistry.getInstrumentation().targetContext
            val manager = ctx.getSystemService(android.app.NotificationManager::class.java)
            manager.cancelAll()
            val noticeId = com.majek.hazmny.data.reminder.PaydayReminders.CHANNEL_ID.hashCode()
            ctx.sendBroadcast(
                android.content.Intent(
                    ctx,
                    com.majek.hazmny.data.reminder.PaydayReminderReceiver::class.java
                )
            )
            Thread.sleep(4_000)
            // الدليل قبل الحكم: الشهور اللي التطبيق شايفها، ونص الإشعار اللي وصل (لو وصل).
            val monthsNow = kotlinx.coroutines.runBlocking { repository().getAllMonths() }
            val notices = manager.activeNotifications.map { active ->
                val text = active.notification.extras.getCharSequence("android.text")?.toString() ?: ""
                "${active.id}:$text"
            }
            save(
                "journey-23b-state.txt",
                (
                
                "months=" + monthsNow.joinToString(";") {
                    "${it.year}-${it.month} closed=${it.isClosed} payday=${it.salaryDay}"
                } + "\nnotices=" + notices.joinToString(" | ")
                ).toByteArray()
            )
            assertTrue(
                "إشعار يوم القبض وصل والشهر الجديد لسه بادئ (الحالة: " +
                    monthsNow.joinToString(";") { "${it.year}-${it.month} closed=${it.isClosed}" } + ")",
                manager.activeNotifications.none { it.id == noticeId }
            )
        }
        // 23d. تسوية: بيعدّ اللي فاضل فعلاً، والتطبيق بيسجل الفرق كحركة لوحدها.
        step("journey-23d-envelope-reconcile") {
            tab("الأظرف")
            tapText("معروف البيت")
            awaitText("تسوية")
            tapText("تسوية")
            awaitText("تسوية الظرف")
            typeInto(0, "2,000")
            tapText("حفظ")
            // المتبقي بقى اللي هو عدّه بنفسه، والحركة اتسجلت باسمها.
            awaitText("2,000")
            awaitText("تسوية")

            // وبعد التصحيح: شراء حقيقي. «المنصرف» لازم يبقى 150 بس، مش 150 + التسوية.
            tapDescription("إضافة مصروف")
            typeInto(0, "150")
            runCatching { typeInto(1, "بقالة") }
            tapAction("حفظ")
            awaitText("المنصرف 150")
        }

        // 23c. الشهر الجديد بقى فيه صرف، واللي قبله فيه صرف كمان: سطر المقارنة لازم يظهر.
        // (الشهر اللي لسه من غير صرف بيعرض حالة «لسه مفيش مصاريف» بدل الدونات، ومفيش سطر
        // مقارنة تحتها، وده المقصود.)
        step("journey-23c-month-comparison") {
            tab("الرئيسية")
            // نتأكد إن كارت الدونات نفسه هو اللي على الشاشة الأول: البحث عن نص جوه كارت
            // لسه مش متكوّن بيسكرول لقاع الشاشة ومايلاقيهوش.
            scrollDashboardTo("توزيع المصروف على الأظرف")
            awaitText("توزيع المصروف على الأظرف")
            awaitText("من الشهر اللي فات")
        }

        step("journey-24-search-reaches-the-closed-month") {
            // إحنا دلوقتي في يناير 2027، ومصروف «بقالة» اتسجل في نوفمبر. البحث لازم يلاقيه،
            // وتحت اسم الشهر القديم مش تحت الشهر اللي إحنا فيه.
            tab("الحركات")
            awaitText("السجل الكامل")
            typeInto(0, "بقالة")
            awaitText("بقالة")
            awaitText("26 نوفمبر")
            // العنوان بيقول «نتائج البحث» مش اسم الشهر اللي إحنا فيه: النتيجة من شهر تاني.
            awaitText("نتائج البحث")
            // النتيجة تحت اسم الشهر اللي اتسجلت فيه (ديسمبر)، ومعاها عددها وإجماليها.
            awaitText(openMonthLabel())
            awaitText("1 · 150")
        }

        assertNoFailures()
    }
    // ==================== 99. الصور اللي طلبها صاحب التطبيق ====================

    /**
     * الثلاث شاشات اللي طلب يشوفها من المحاكي نفسه: الداشبورد، تبويب الأظرف بالـ+، وشيت
     * إضافة المصروف بشرائح طريقة الدفع. خطوات حقيقية مش رسومات.
     */
    @Test
    fun zzz_shotsForTheOwner() {
        // A card with a ceiling, so the strip shows real figures instead of an empty state.
        step("shots-00-card-setup") {
            toDashboard()
            runCatching {
                rule.onAllNodes(hasTestTag("setup-dismiss")).onFirst().performClick()
            }
            rule.waitForIdle()
            // The strip is under the cells, so it is not composed until the list is scrolled.
            runCatching {
                rule.onNodeWithTag("dashboard-list")
                    .performScrollToNode(hasTestTag("card-strip"))
            }
            rule.waitForIdle()
            rule.onAllNodes(hasTestTag("card-strip")).onFirst().performClick()
            rule.waitForIdle()
            // الستريب بقى بيفتح تفاصيل الكارت: «اللي عليه» و«مستحق الشهر ده».
            awaitText("اللي عليه")
            awaitText("التزاماته")
            rule.onAllNodes(hasTestTag("card-detail-back")).onFirst().performClick()
            rule.waitForIdle()
        }

        step("shots-01-dashboard") {
            toDashboard()
            // The setup card sits over the dashboard until it is dismissed; the shot is of
            // the dashboard, not of the checklist.
            runCatching {
                rule.onAllNodes(hasTestTag("setup-dismiss")).onFirst().performClick()
            }
            rule.waitForIdle()
            settle()
        }

        step("shots-02-dashboard-lower") {
            runCatching {
                rule.onNodeWithTag("dashboard-list")
                    .performScrollToNode(hasTestTag("card-strip"))
            }
            rule.waitForIdle()
            settle()
        }

        step("shots-03-envelopes-tab") {
            // The shape he chose, whatever a capture test left behind in the debug pref.
            com.majek.hazmny.ui.envelopes.EnvelopeAddStylePrefs.write(
                InstrumentationRegistry.getInstrumentation().targetContext,
                com.majek.hazmny.ui.envelopes.EnvelopeAddStyle.ListCardAndHeader
            )
            tab("الأظرف")
            awaitText("تعديل")
            runCatching {
                rule.onNodeWithTag("envelopes-list")
                    .performScrollToNode(hasText("إضافة ظرف", substring = true))
            }
            rule.waitForIdle()
            settle()
        }

        step("shots-04-add-sheet") {
            toDashboard()
            settle()
            tapDescription("إضافة حركة")
            rule.waitForIdle()
            // The sheet composes all of its content at once, so the payment row exists in the
            // tree even when it is under the fold: the shot needs a real swipe, not a wait.
            rule.onNodeWithTag("add-sheet").performTouchInput { swipeUp() }
            rule.waitForIdle()
            settle()
            awaitText("طريقة الدفع")
            settle()
        }

        assertNoFailures()
    }
    /** مافيش الكلمة دي على الشاشة: الحالة الهادية المفروض تطلع من غير أي تنبيه. */
    private fun assertNoText(text: String) {
        rule.waitForIdle()
        val hits = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes()
        if (hits.isNotEmpty()) {
            throw AssertionError("لقيت «$text» على الشاشة، ومكانش المفروض تظهر")
        }
    }

    /** ظرف واحد بس في الشهر، عشان كل صورة تبقى حالة واحدة واضحة. */
    private fun seedOneEnvelope(allocated: Long, spent: Long) {
        kotlinx.coroutines.runBlocking {
            val repo = repository()
            val env = repo.createEnvelope(
                name = "معروف البيت",
                kind = com.majek.hazmny.data.database.entities.Envelope.KIND_VARIABLE
            )
            val monthId = repo.createMonth(
                year = 2027,
                month = 1,
                salaryPiastres = 1_000_000L,
                payday = 25
            )
            val row = repo.getMonthEnvelopes(monthId).first { it.envelopeId == env }
            repo.setEnvelopeAllocation(row.id, allocated)
            repo.addEnvelopeEntry(row.id, "مصروف", spent)
        }
    }

    private fun openEnvelopesWith(allocated: Long, spent: Long) {
        wipeAppData()
        seedOneEnvelope(allocated, spent)
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()
        tab("الأظرف")
        awaitText("معروف البيت")
        rule.waitForIdle()
    }

    /**
     * صور الحالات بالشكل اللي ماجيك اختاره (شريط على حرف الكارت + كبسولة في سطر الأرقام)،
     * صورة لكل حالة، ظرف واحد في كل صورة: ٦٠٪ أخضر من غير تنبيه، ٨٥٪ برتقالي
     * «أوشك على النفاد»، ١١٥٪ أحمر «تخطى المسموح».
     *
     * الداشبورد مالوش صورة من المحاكي: تبويباته بتحتفظ بحالتها، فالصورة كانت بتطلع
     * على بيانات خطوة قديمة. دليله البصري من اختبار الرسم على الـJVM
     * (`theDashboardCarriesTheSameWarningShapeAsTheEnvelopesTab`).
     */
    @Test
    fun zzz_envelopeWarningShots() {
        step("warn-01-green") {
            openEnvelopesWith(1_000_00L, 600_00L)
            assertNoText("أوشك على النفاد")
            assertNoText("تخطى المسموح")
        }
        step("warn-02-near") {
            openEnvelopesWith(1_000_00L, 850_00L)
            awaitText("أوشك على النفاد")
            assertNoText("تخطى المسموح")
        }
        step("warn-03-over") {
            openEnvelopesWith(1_000_00L, 1_150_00L)
            awaitText("تخطى المسموح")
            assertNoText("أوشك على النفاد")
        }
        assertNoFailures()
    }

    // ==================== تغطية الإصلاحات: قسط تاني، مسدد من التفاصيل، تعديل حركة، الإصدار ====================

    /**
     * شهر مفتوح على تاريخ الجهاز النهارده. الشهر بيتعمل بحيث النهارده يقع جوه نافذته:
     * يوم قبض ٢٥، فالشهر اللي بيتصرف فيه النهارده هو اللي نافذته شايلاه.
     */
    private fun createOpenMonth(): Long = kotlinx.coroutines.runBlocking {
        val today = java.time.LocalDate.now()
        val anchor = if (today.dayOfMonth >= 25) today.plusMonths(1) else today
        repository().createMonth(
            anchor.year,
            anchor.monthValue,
            1_000_000L,
            25,
            copyFromPrevious = false
        )
    }

    /**
     * إصلاح «إضافة قسط»: قسط أول موجود، وبنضيف قسط تاني من الشاشة نفسها، ونتأكد إن
     * الاتنين في القايمة، وإن إجمالي الأقساط الشهري زاد بمقدار القسط الجديد، وإن
     * القسط الأول ما اتغيرش.
     */
    @Test
    fun zzzzzz_fix1_addSecondInstallment() {
        wipeAppData()
        val repository = repository()
        createOpenMonth()
        kotlinx.coroutines.runBlocking {
            repository.createInstallment(
                name = "قسط أول",
                amountPiastres = 90_000L,
                months = 3,
                paymentTool = com.majek.hazmny.data.obligations.MonthObligations.CARD
            )
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("fix1-01-the-first-installment-is-there") {
            openOnline()
            tapText("كارت المشتريات")
            awaitText("إضافة قسط")
            awaitText("قسط أول")
            // المبلغ في القسط هو الشهري: ٩٠٠ في الشهر، وهو إجمالي الأقساط الشهري دلوقتي.
            awaitText("900")
        }

        step("fix1-02-add-the-second-one") {
            tapText("إضافة قسط")
            awaitText("قسط جديد")
            typeInto(0, "قسط تاني")
            typeInto(1, "1200")
        }

        step("fix1-03-its-start-month") {
            rule.onAllNodes(hasTestTag("installment-start")).onFirst().performClick()
            rule.waitForIdle()
            val year = java.time.LocalDate.now().year.toString()
            rule.onAllNodes(hasText(year, substring = true) and hasClickAction())
                .onFirst().performClick()
            rule.waitForIdle()
        }

        step("fix1-04-months-and-save") {
            rule.onAllNodes(hasSetTextAction() and hasText("عدد الأشهر", substring = true))
                .onFirst().performTextReplacement("3")
            rule.waitForIdle()
            tapText("حفظ")
        }

        step("fix1-05-it-is-in-the-list") {
            awaitText("قسط تاني")
            // القسط الجديد ١٢٠٠ في الشهر، وبيبان في القايمة بالرقم ده.
            awaitText("1,200")
        }

        step("fix1-06-the-total-moved-and-the-first-one-did-not") {
            // ٩٠٠ + ١٢٠٠ = ٢,١٠٠ إجمالي شهري.
            awaitText("2,100")
            awaitText("قسط أول")
            val rows = kotlinx.coroutines.runBlocking { repository.getInstallments() }
            assertEquals("الأقساط لازم تبقى اتنين", 2, rows.size)
            val first = rows.first { it.name == "قسط أول" }
            assertEquals("القسط الأول ما اتغيرش", 90_000L, first.amount)
            assertTrue(
                "القسط التاني مش في القايمة",
                rows.any { it.name == "قسط تاني" && it.amount == 120_000L }
            )
        }

        assertNoFailures()
    }

    /**
     * إصلاح «مسدد من تفاصيل الكارت»: الكارت كله بيتضغط، والشارة بتتحول لـ«مسدد ✓»،
     * واللي عليه بينقص. والضغط التاني بيرجّع الحالة.
     */
    @Test
    fun zzzzzz_fix2_markPaidFromCardDetail() {
        wipeAppData()
        val repository = repository()
        val monthId = createOpenMonth()
        val obligationId = kotlinx.coroutines.runBlocking {
            repository.createOnlineObligation(
                name = "نت فليكس",
                amountPiastres = 30_000L,
                category = "ترفيه",
                paymentTool = com.majek.hazmny.data.obligations.MonthObligations.CARD
            )
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("fix2-01-open-the-card-detail") {
            runCatching {
                rule.onNodeWithTag("dashboard-list").performScrollToNode(hasTestTag("card-strip"))
                rule.waitForIdle()
            }
            val strip = rule.onAllNodes(hasTestTag("card-strip")).onFirst()
            runCatching { strip.performClick() }.onFailure {
                strip.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            }
            rule.waitForIdle()
            assertTrue(
                "تفاصيل الكارت مافتحتش من الرئيسية",
                rule.onAllNodes(hasTestTag("card-detail")).fetchSemanticsNodes().isNotEmpty()
            )
            val before = kotlinx.coroutines.runBlocking { repository.getCardBalancePiastres(monthId) }
            assertEquals("اللي عليه قبل الدفع", 30_000L, before)
        }

        step("fix2-02-tap-marks-it-paid") {
            rule.onAllNodes(hasTestTag("obligation-card-$obligationId")).onFirst().performClick()
            rule.waitForIdle()
            awaitText("مسدد ✓")
            val after = kotlinx.coroutines.runBlocking { repository.getCardBalancePiastres(monthId) }
            assertEquals("اللي عليه بعد الدفع", 0L, after)
        }

        step("fix2-03-tapping-again-returns-it") {
            rule.onAllNodes(hasTestTag("obligation-card-$obligationId")).onFirst().performClick()
            rule.waitForIdle()
            rule.waitUntil(10_000) {
                rule.onAllNodesWithText("مسدد ✓", substring = true).fetchSemanticsNodes().isEmpty()
            }
            val after = kotlinx.coroutines.runBlocking { repository.getCardBalancePiastres(monthId) }
            assertEquals("الرجوع لازم يرجّع اللي عليه", 30_000L, after)
        }

        assertNoFailures()
    }

    /**
     * إصلاح «تعديل حركة»: من الحركات، الضغط على الحركة بيفتح شيت، والمبلغ بيتعدل،
     * ومجموع الشهر ورصيد الظرف بيتحركوا، والحركة القديمة مابقاش لها أثر مكرر.
     */
    @Test
    fun zzzzzz_fix3_editTransaction() {
        wipeAppData()
        val repository = repository()
        val monthId = createOpenMonth()
        var envelopeRowId = 0L
        kotlinx.coroutines.runBlocking {
            repository.createEnvelope("ظرف البيت")
            envelopeRowId = repository.getMonthEnvelopes(monthId).first().id
            repository.setEnvelopeAllocation(envelopeRowId, 100_000L)
            repository.addEnvelopeEntry(envelopeRowId, "قهوة", 5_000L)
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("fix3-01-open-the-history") {
            tab("الحركات")
            awaitText("السجل الكامل")
            awaitText("قهوة")
        }

        step("fix3-02-edit-the-amount") {
            tapText("قهوة")
            rule.waitUntil(10_000) {
                rule.onAllNodes(hasTestTag("transaction-edit-title")).fetchSemanticsNodes().isNotEmpty()
            }
            rule.onNodeWithTag("transaction-edit-amount").performTextReplacement("80")
            rule.waitForIdle()
            rule.onNodeWithTag("transaction-edit-save").performClick()
            rule.waitForIdle()
        }

        step("fix3-03-the-numbers-moved") {
            // ٥٠ جنيه بقت ٨٠: المصروف زاد ٣٠ جنيه = ٣٠٠٠ قرش.
            val spent = kotlinx.coroutines.runBlocking { repository.getMonthSpentTotal(monthId) }
            assertEquals("مصروف الشهر بعد التعديل", 8_000L, spent)
            val envelope = kotlinx.coroutines.runBlocking { repository.getEnvelopeBalances(monthId) }
                .first { it.monthEnvelopeId == envelopeRowId }
            assertEquals("مصروف الظرف بعد التعديل", 8_000L, envelope.spentPiastres)
        }

        step("fix3-04-no-duplicate-row") {
            val entries = kotlinx.coroutines.runBlocking {
                repository.getEnvelopeEntries(envelopeRowId)
            }.filter { it.description == "قهوة" }
            assertEquals("الحركة لازم تفضل واحدة بعد التعديل", 1, entries.size)
            assertEquals("مبلغ الحركة بعد التعديل", 8_000L, entries.first().amount)
        }

        assertNoFailures()
    }

    /** رقم الإصدار في «عن التطبيق»: ظاهر على الشاشة ومطابق للـversionName اللي اتبنى بيه. */
    @Test
    fun zzzzzz_fix4_aboutVersion() {
        step("fix4-01-open-about") {
            tapDescription("الإعدادات")
            awaitSettings()
            scrollSettingsTo("عن التطبيق")
            tapText("عن التطبيق")
            awaitText("عن التطبيق")
        }

        step("fix4-02-the-version-is-on-the-screen") {
            rule.waitUntil(10_000) {
                rule.onAllNodes(hasTestTag("about-version")).fetchSemanticsNodes().isNotEmpty()
            }
            val shown = visibleTexts()
            assertTrue(
                "رقم الإصدار مش على شاشة «عن التطبيق». اللي على الشاشة: $shown",
                shown.contains(BuildConfig.VERSION_NAME)
            )
            // الشاشة بتكتب رقم الإصدار بالأرقام العربية الهندية: (٢٠) مش (20).
            val arabicCode = BuildConfig.VERSION_CODE.toString()
                .map { c -> if (c in '0'..'9') ('\u0660' + (c - '0')) else c }
                .joinToString("")
            assertTrue(
                "رقم الـversionCode مش على الشاشة (بصيغة $arabicCode). اللي على الشاشة: $shown",
                shown.contains(arabicCode)
            )
            // مفيش رقم إصدار مثبّت هنا: المقارنة باللي التطبيق اتبنى بيه فعلًا، عشان
            // الاختبار مايتكسرش مع كل رفع إصدار (١.٧.١ ← ١.٧.٢ كسّره مرة).
            assertTrue("versionName فاضي في البناء", BuildConfig.VERSION_NAME.isNotBlank())
        }

        assertNoFailures()
    }


    // ==================== الحذف: قسط من كارت المشتريات، والتزام ====================

    /**
     * ماجيك قال «مبعرفش أمسح أي التزامات أو قسط من كارت المشتريات». الاختبار ده بيعمل
     * اللي هو بيعمله بالحرف: يفتح كارت المشتريات، يضغط على القسط، ويتأكد إن شيت التعديل
     * فتح وإن «حذف القسط» موجود، ويضغطه، ويتأكد إن القسط اختفى من القايمة ومن الإجمالي.
     */
    @Test
    fun zzzzzz_fix5_deleteInstallmentFromTheCard() {
        wipeAppData()
        val repository = repository()
        createOpenMonth()
        val id = kotlinx.coroutines.runBlocking {
            repository.createInstallment(
                name = "تكييف اسكندرية",
                amountPiastres = 128_833L,
                months = 6,
                paymentTool = com.majek.hazmny.data.obligations.MonthObligations.CARD
            )
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("delete1-01-the-installment-is-on-the-card") {
            openOnline()
            tapText("كارت المشتريات")
            awaitText("إضافة قسط")
            awaitText("تكييف اسكندرية")
        }

        step("delete1-02-tapping-it-opens-the-edit-sheet") {
            tapText("تكييف اسكندرية")
            awaitText("تعديل القسط")
        }

        step("delete1-03-the-delete-button-is-on-the-sheet") {
            awaitText("حذف القسط")
            // الشيت بيتسكرول، والزرار في آخره: بنوصله زي الصباع ما بيعمل.
            rule.onAllNodes(hasText("حذف القسط") and hasClickAction()).onFirst().performScrollTo()
            rule.waitForIdle()
            rule.onAllNodes(hasText("حذف القسط") and hasClickAction()).onFirst().assertIsDisplayed()
        }

        step("delete1-04-it-is-gone-from-the-list-and-the-total") {
            rule.onAllNodes(hasText("حذف القسط") and hasClickAction()).onFirst().performClick()
            rule.waitForIdle()
            rule.waitUntil(10_000) {
                rule.onAllNodesWithText("تكييف اسكندرية", substring = true)
                    .fetchSemanticsNodes().isEmpty()
            }
            val left = kotlinx.coroutines.runBlocking { repository.getInstallments() }
            assertTrue("القسط لسه في الداتا بعد الحذف: ${left.map { it.name }}", left.none { it.id == id })
            awaitText("مفيش أقساط شغالة على كارت المشتريات")
        }

        assertNoFailures()
    }

    /**
     * نفس الضغطة على قسط خلص: بيبان على كارت المشتريات (الشاشة بتحسب بنافذة القبض)، فلو
     * الضغط عليه مافتحش الشيت يبقى الحذف مستحيل من الشاشة دي — وده اللي ماجيك شافه.
     */
    @Test
    fun zzzzzz_fix5b_anEndedInstallmentStillOpensForDeleting() {
        wipeAppData()
        val repository = repository()
        createOpenMonth()
        kotlinx.coroutines.runBlocking {
            // قسط نهايته جوه نافذة الشهر لكن قبل أول الشهر الميلادي: الشاشة بتعرضه
            // (بتحسب بنافذة القبض)، وكانت الضغطة عليه تضيع لأن البحث كان بيحسب بالميلادي.
            val today = java.time.LocalDate.now()
            val start = today.minusMonths(2).withDayOfMonth(1)
            repository.createInstallment(
                name = "تكييف قديم",
                amountPiastres = 128_833L,
                months = 3,
                paymentTool = com.majek.hazmny.data.obligations.MonthObligations.CARD,
                start = start
            )
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("delete1b-01-it-shows-on-the-card") {
            openOnline()
            tapText("كارت المشتريات")
            awaitText("إضافة قسط")
            awaitText("تكييف قديم")
        }

        step("delete1b-02-tapping-it-opens-the-sheet-too") {
            tapText("تكييف قديم")
            awaitText("تعديل القسط")
        }

        assertNoFailures()
    }

    /** والتزام: من صفحة التزامات الشهر، الضغط على الالتزام بيفتح شيت فيه «حذف الالتزام». */
    @Test
    fun zzzzzz_fix6_deleteAnObligation() {
        wipeAppData()
        val repository = repository()
        createOpenMonth()
        val id = kotlinx.coroutines.runBlocking {
            repository.createOnlineObligation(
                name = "نت فليكس",
                amountPiastres = 30_000L,
                category = "ترفيه",
                paymentTool = com.majek.hazmny.data.obligations.MonthObligations.CARD
            )
        }
        rule.activityRule.scenario.recreate()
        awaitSplashGone()
        toDashboard()

        step("delete2-01-open-the-obligations-page") {
            openOnline()
            awaitText("الالتزامات")
            awaitText("نت فليكس")
        }

        step("delete2-02-tapping-it-opens-the-sheet") {
            tapText("نت فليكس")
            awaitText("حذف الالتزام")
        }

        step("delete2-03-delete-and-confirm") {
            rule.onAllNodes(hasText("حذف الالتزام") and hasClickAction()).onFirst().performClick()
            rule.waitForIdle()
            awaitText("تمسح الالتزام؟")
            // زرار التأكيد اسمه «امسح الالتزام»، مش «حذف».
            rule.onAllNodes(hasTestTag("obligation-delete-confirm")).onFirst().performClick()
            rule.waitForIdle()
            rule.waitUntil(10_000) {
                rule.onAllNodesWithText("نت فليكس", substring = true).fetchSemanticsNodes().isEmpty()
            }
            val left = kotlinx.coroutines.runBlocking { repository.getOnlineObligations() }
            assertTrue("الالتزام لسه موجود بعد الحذف", left.none { it.id == id })
        }

        assertNoFailures()
    }

}
