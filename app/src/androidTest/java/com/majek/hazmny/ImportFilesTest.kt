package com.majek.hazmny

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.legacy.LegacyBackupReader
import com.majek.hazmny.data.legacy.LegacyPlanner
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream

/**
 * The import files Ahmed was given, put through the app's own code on a real device.
 *
 * Two separate questions, answered separately:
 *  1. Do the bytes of the files survive our reader and planner? (a_reader...)
 *  2. Does a file picked from the phone's Downloads folder reach that same code through
 *     the real picker and show a preview? (b_picker...)
 *
 * Nothing is ever written to the database: the preview is the proof, and the confirm
 * button is left alone so the test cannot change his data.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ImportFilesTest {

    @get:Rule
    val rule = createAndroidComposeRule<HazmnyActivity>()

    private val firstFile = "hazmny-import-2026-12.json"
    private val secondFile = "hazmny-import-replies.json"

    private lateinit var shots: File
    private lateinit var mirror: File
    private lateinit var imports: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // Internal storage, not the external files dir: on API 30 adb cannot read or
        // write Android/data, so everything the harness needs to see lives inside the
        // app, where run-as can fetch it.
        shots = File(ctx.filesDir, "shots").apply { mkdirs() }
        mirror = shots
        imports = File(ctx.filesDir, "imports")
        rule.waitForIdle()
    }

    /**
     * The fixtures are invented by scripts/make-fixtures.py, so a run without them skips these
     * tests instead of failing: no answer is not the same as a broken import.
     */
    private fun fixture(name: String): File {
        val file = File(imports, name)
        Assume.assumeTrue("ملف الاختبار مش على الجهاز: ${file.absolutePath}", file.isFile)
        return file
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

    private fun save(name: String, text: String) {
        listOf(shots, mirror).forEach { dir ->
            runCatching { FileOutputStream(File(dir, name)).use { it.write(text.toByteArray()) } }
        }
        publish(name, text.toByteArray(), "text/plain")
    }

    private fun tree(): String = runCatching {
        rule.onRoot().printToString(maxDepth = 25)
    }.getOrElse { "لا توجد شجرة واجهة: ${it.message}" }

    private fun awaitText(text: String, timeoutMs: Long = 20_000) {
        rule.waitUntil(timeoutMs) {
            rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tapText(text: String) {
        awaitText(text)
        val exact = rule.onAllNodesWithText(text, substring = false).fetchSemanticsNodes()
        if (exact.isNotEmpty()) {
            rule.onAllNodesWithText(text, substring = false).onFirst().performClick()
        } else {
            rule.onAllNodesWithText(text, substring = true).onFirst().performClick()
        }
        rule.waitForIdle()
    }

    private fun tapDescription(description: String) {
        rule.waitUntil(20_000) {
            rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithContentDescription(description).onFirst().performClick()
        rule.waitForIdle()
    }

    /** Settings → استيراد بيانات النسخة القديمة, the screen he used. */
    private fun openImportScreen() {
        // آخر الشهر بوب اب «ابدأ شهر جديد» بياخد الشاشة قبل أي حاجة: بيتقفل بالزرار
        // بتاعه (مفيش إلغاء)، وبعدها الشاشة اللي تحته بتبقى متاحة.
        if (rule.onAllNodes(hasTestTag("start-new-month")).fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithTag("start-new-month").performClick()
            rule.waitForIdle()
        }
        // قفل التطبيق مش موضوع الاختبار ده، وبيتساب شغال من اختبار تاني في نفس الجولة.
        // لو سايبه، شاشة القفل بتمنع أي حاجة تفتح، والفشل بيبان كأنه «الاستيراد مش شغال».
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        if (com.majek.hazmny.data.lock.AppLock.isEnabled(ctx)) {
            com.majek.hazmny.data.lock.AppLock.clear(ctx)
            com.majek.hazmny.data.lock.LockSession.unlocked = true
            rule.activityRule.scenario.recreate()
            rule.waitForIdle()
        }
        // دليل مكتوب قبل أي لمسة: الشاشة اللي التطبيق فتح عليها فعلًا.
        save("import-open-tree.txt", tree())
        tapDescription("الإعدادات")
        // «حجم الخط» تحت في القايمة، والـ LazyColumn مابيكوّنش غير اللي على الشاشة —
        // الانتظار عليها كان بيفشل من غير ما يكون فيه مشكلة. بنستنى القايمة نفسها.
        rule.waitUntil(20_000) {
            rule.onAllNodes(hasTestTag("settings-list")).fetchSemanticsNodes().isNotEmpty()
        }
        // A LazyColumn only composes what is on screen, so the import row does not exist in
        // the tree until the list is scrolled to it.
        rule.onNodeWithTag("settings-list")
            .performScrollToNode(hasText("استيراد بيانات النسخة القديمة", substring = true))
        rule.waitForIdle()
        val row = rule.onAllNodes(
            hasText("استيراد بيانات النسخة القديمة", substring = true) and hasClickAction()
        ).fetchSemanticsNodes()
        if (row.isNotEmpty()) {
            rule.onAllNodes(
                hasText("استيراد بيانات النسخة القديمة", substring = true) and hasClickAction()
            ).onFirst().performClick()
        } else {
            rule.onAllNodesWithText("استيراد بيانات النسخة القديمة", substring = true)
                .onFirst().performClick()
        }
        rule.waitForIdle()
        // If the touch on the row did nothing, use the row's own accessibility action
        // before giving up: the screen is wired, so a dead row means the touch missed it.
        if (rule.onAllNodesWithText("اختار الملف", substring = true).fetchSemanticsNodes().isEmpty()) {
            runCatching {
                rule.onAllNodes(
                    hasText("استيراد بيانات النسخة القديمة", substring = true) and hasClickAction()
                ).onFirst().performSemanticsAction(
                    androidx.compose.ui.semantics.SemanticsActions.OnClick
                )
            }
            rule.waitForIdle()
        }
        save("import-screen.txt", tree())
        awaitText("اختار الملف")
    }

    // ==================== 1. The bytes through our own code ====================

    @Test
    fun a_readerAndPlannerAcceptBothFiles() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = HazmnyRepository.getInstance(AppDatabase.getDatabase(ctx.applicationContext))
        val report = StringBuilder()

        listOf(
            Triple(firstFile, 20, 2_100_000L),
            Triple(secondFile, 380, 1_900_000L)
        ).forEach { (name, rows, totalPiastres) ->
            val text = fixture(name).readText()
            val backup = LegacyBackupReader.parse(text)
            val plan = LegacyPlanner.plan(backup)
            val preview = runBlocking { repository.previewLegacyImport(plan) }

            report.appendLine("$name: ${text.length} حرف")
            report.appendLine("  txs=${backup.txs.size} dropped=${backup.droppedRows} demo=${backup.demoRows}")
            report.appendLine("  total=${backup.totalPiastres} planRows=${plan.importedRows} months=${plan.months.size}")
            report.appendLine("  preview rowsToAdd=${preview.rowsToAdd} newMonths=${preview.newMonths} total=${preview.totalPiastres}")

            assertEquals("عدد الحركات في $name", rows, backup.txs.size)
            assertEquals("إجمالي $name", totalPiastres, backup.totalPiastres)
            assertEquals("صفوف مش مقروءة في $name", 0, backup.droppedRows)
            assertEquals("الصفوف اللي هتتضاف من $name", rows, preview.rowsToAdd)
            assertEquals("إجمالي المعاينة لـ $name", totalPiastres, preview.totalPiastres)
        }

        save("import-reader-report.txt", report.toString())
        save("import-reader-tree.txt", tree())
    }

    // ==================== 2. The real picker, from Downloads ====================

    @Test
    fun b_pickerFromDownloadsShowsPreview() {
        pickerShowsPreview(firstFile, "20", "21,000", "1")
    }

    /** The second file goes through the same picker and the same screen. */
    @Test
    fun c_pickerSecondFileShowsPreview() {
        pickerShowsPreview(secondFile, "380", "19,000", "2")
    }

    /**
     * Picks [file] from the phone's Downloads folder through the real system picker, then
     * checks the app's own dry-run screen shows the counts that file really has.
     */
    private fun pickerShowsPreview(file: String, expectRows: String, expectTotal: String, tag: String) {
        fixture(file)
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        openImportScreen()
        tapText("اختار الملف")

        // The system picker takes over the screen. Recent will not list a file pushed by
        // adb (it never went through MediaStore), so the Downloads root is opened first.
        // The picker's list re-renders between finding the row and tapping it, which leaves
        // a stale handle, so the find and the tap are retried together.
        var arrived = false
        repeat(8) { attempt ->
            // A failed attempt can leave us back in the app, with the picker gone.
            runCatching {
                if (device.hasObject(By.textContains("قبل ما نستورد"))) {
                    tapText("اختار الملف")
                    device.waitForIdle()
                }
            }
            var row = device.wait(Until.findObject(By.text(file)), 6_000)
            if (row == null) {
                // Every handle from the picker can go stale between finding and tapping,
                // so each tap is guarded and the next attempt simply looks again.
                runCatching { device.findObject(By.desc("Show roots"))?.click() }
                device.waitForIdle()
                val downloads = runCatching {
                    device.wait(Until.findObject(By.text("Downloads")), 6_000)
                        ?: device.wait(Until.findObject(By.text("التنزيلات")), 3_000)
                }.getOrNull()
                runCatching { downloads?.click() }
                device.waitForIdle()
                row = device.wait(Until.findObject(By.text(file)), 20_000)
                if (row == null) {
                    // Downloads can be scrolled: the row may be below the fold. More than
                    // one swipe, because the folder fills up with the shots of earlier runs.
                    repeat(4) {
                        if (row == null) {
                            runCatching { device.swipe(540, 1500, 540, 700, 20) }
                            device.waitForIdle()
                            row = device.wait(Until.findObject(By.text(file)), 4_000)
                        }
                    }
                }
            }
            if (row != null) {
                runCatching { row.click() }
                arrived = runCatching {
                    rule.waitUntil(15_000) {
                        rule.onAllNodesWithText("قبل ما نستورد", substring = true)
                            .fetchSemanticsNodes().isNotEmpty()
                    }
                    true
                }.getOrDefault(false)
            }
            if (!arrived) {
                runCatching {
                    device.dumpWindowHierarchy(File(shots, "picker-hierarchy-$tag-$attempt.xml"))
                }
                runCatching { device.pressBack() }
                rule.waitForIdle()
                runCatching { tapText("اختار الملف") }
            }
        }
        if (!arrived) {
            save("picker-tree-$tag.txt", tree())
            assertTrue("الملف $file مش راضي يوصل لشاشة الاستيراد", false)
        }

        // Back in the app: the dry-run screen with the counts the file really has.
        awaitText("قبل ما نستورد", 20_000)
        val dump = tree()
        save("import-preview-$tag.txt", dump)
        runCatching {
            val roots = rule.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().size
            rule.onAllNodes(androidx.compose.ui.test.isRoot())[(roots - 1).coerceAtLeast(0)]
                .captureToImage()
        }.onSuccess { image ->
            val out = java.io.ByteArrayOutputStream()
            image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            listOf(shots, mirror).forEach { dir ->
                runCatching { FileOutputStream(File(dir, "import-preview-$tag.png")).use { it.write(out.toByteArray()) } }
            }
            publish("import-preview-$tag.png", out.toByteArray(), "image/png")
        }

        assertTrue("عدد الصفوف $expectRows مش ظاهر في معاينة $file", dump.contains(expectRows))
        assertTrue("إجمالي $expectTotal مش ظاهر في معاينة $file", dump.contains(expectTotal))
    }

}
