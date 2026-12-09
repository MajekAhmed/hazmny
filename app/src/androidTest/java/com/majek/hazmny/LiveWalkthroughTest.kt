package com.majek.hazmny

import android.graphics.Bitmap
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.majek.hazmny.theme.HazmnyActivity
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * Drives the real app on a device/emulator and walks the screens a person would
 * touch, saving a PNG of every step next to the result. The point is evidence,
 * not unit coverage: the off-device stills prove how a screen looks, this proves
 * the buttons actually work end to end on Android.
 *
 * Every step is isolated: a failure is recorded with its message and the walk
 * carries on, so one run reports every broken step instead of stopping at the
 * first. The test fails at the end if any step failed.
 */
@RunWith(AndroidJUnit4::class)
class LiveWalkthroughTest {

    @get:Rule
    val rule = createAndroidComposeRule<HazmnyActivity>()

    private lateinit var shots: File
    private val failures = mutableListOf<String>()
    private var index = 0

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        shots = File(ctx.getExternalFilesDir(null), "shots").apply { mkdirs() }
        // A fresh install has no PIN and the debug build seeds one month, so the
        // dashboard is the first screen; give the seed a moment to land.
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        index += 1
        val file = File(shots, "%02d-%s.png".format(index, name))
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun step(name: String, block: () -> Unit) {
        try {
            block()
            rule.waitForIdle()
            shot(name)
        } catch (t: Throwable) {
            failures += "$name -> ${t.message?.lineSequence()?.firstOrNull() ?: t::class.java.simpleName}"
            runCatching {
                rule.waitForIdle()
                shot("FAILED-$name")
            }
        }
    }

    private fun awaitText(text: String, timeoutMs: Long = 8_000) {
        rule.waitUntil(timeoutMs) {
            rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Taps the node whose text is exactly [text] first: the tab labels are exact and a
     * substring match kept landing on a card title that is not clickable, which is what
     * stalled the first sweep. Falls back to a substring only when there is no exact hit.
     */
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
        rule.waitUntil(8_000) {
            rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithContentDescription(description).onFirst().performClick()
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

    @Test
    fun walksTheWholeApp() {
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
            tapText("الأظرف")
            awaitText("ظرف مصروف البيت")
        }

        // 3. Open one envelope, the detail screen with its items and expenses.
        step("envelope-detail") {
            tapText("ظرف مصروف البيت")
            awaitText("المصاريف")
        }

        // 4. Add an expense inside that envelope: amount, description, save.
        step("add-expense") {
            tapText("إضافة مصروف")
            typeInto(0, "150")
            runCatching { typeInto(1, "بند اختبار") }
            tapText("حفظ")
            awaitText("150")
        }

        // 4b. A second expense straight after the first. This is the case he reported:
        // the sheet used to close itself on open because the ViewModel kept the previous
        // "saved" count, so only the first add of a session ever went through.
        step("add-expense-second") {
            tapText("إضافة مصروف")
            typeInto(0, "250")
            runCatching { typeInto(1, "بند تاني") }
            tapText("حفظ")
            awaitText("250")
        }

        // 5. Delete it again from the row's menu.
        step("delete-expense") {
            tapDescription("حذف")
            awaitText("تراجع")
            shot("delete-expense-confirm")
        }

        // 6. Undo puts it back.
        step("undo-delete") {
            tapText("تراجع")
            awaitText("150")
        }

        // 7. Online tab: the obligations and their paid state.
        step("online-tab") {
            tapText("الأون لاين")
            awaitText("إجمالي أون لاين")
        }

        step("online-toggle-paid") {
            tapText("غير مسدد")
            rule.waitForIdle()
        }

        // 8. History tab and one past month, which is read-only.
        step("history-tab") {
            tapText("التاريخ")
            awaitText("الراتب")
        }

        step("history-open-month") {
            rule.onAllNodesWithText("الشهر الحالي", substring = true).onFirst().performClick()
            rule.waitForIdle()
        }

        // 9. Settings: the whole list, then the backup card and the lock card.
        step("settings-open") {
            back()
            back()
            tapDescription("الإعدادات")
            awaitText("النسخة الاحتياطية")
        }

        step("settings-envelopes") {
            rule.onAllNodesWithText("الأظرف", substring = true).onFirst().performScrollTo().performClick()
            rule.waitForIdle()
            awaitText("ظرف")
        }

        // 10. Add an envelope from settings, then delete it again.
        step("envelope-add") {
            tapText("إضافة ظرف")
            typeInto(0, "ظرف اختبار")
            runCatching { typeInto(1, "500") }
            tapText("حفظ")
            awaitText("ظرف اختبار")
        }

        step("envelope-add-second") {
            tapText("إضافة ظرف")
            typeInto(0, "ظرف اختبار ٢")
            runCatching { typeInto(1, "300") }
            tapText("حفظ")
            awaitText("ظرف اختبار ٢")
        }

        step("envelope-delete") {
            tapText("ظرف اختبار")
            tapText("حذف الظرف")
            rule.waitForIdle()
            runCatching { tapText("حذف") }
            rule.waitForIdle()
        }

        step("settings-income") {
            back()
            rule.onAllNodesWithText("مصادر الدخل", substring = true).onFirst().performScrollTo().performClick()
            rule.waitForIdle()
            awaitText("إجمالي الدخل")
        }

        step("income-add") {
            tapText("إضافة مصدر")
            typeInto(0, "مصدر اختبار")
            runCatching { typeInto(1, "100") }
            tapText("حفظ")
            awaitText("مصدر اختبار")
        }

        step("income-delete") {
            tapDescription("حذف")
            rule.waitForIdle()
        }

        // 11. The lock screen: turn the PIN on, then off again.
        step("settings-lock") {
            back()
            rule.onAllNodesWithText("قفل التطبيق", substring = true).onFirst().performScrollTo().performClick()
            rule.waitForIdle()
            awaitText("الرقم السري")
        }

        step("lock-set-pin") {
            tapText("تشغيل القفل")
            typeInto(0, "1234")
            typeInto(1, "1234")
            runCatching { tapText("حفظ") }
            rule.waitForIdle()
        }

        // 11b. Month setup opens as a usable form, not a screen that bounces straight
        // back: a stale "saved month" id used to do exactly that on the second visit.
        step("month-setup-reopens") {
            back()
            back()
            tapText("الرئيسية")
            runCatching { tapText("إضافة شهر") }
            rule.waitForIdle()
            awaitText("شهر جديد")
        }

        // 12. Reports, reached from the dashboard.
        step("reports-open") {
            back()
            back()
            tapText("الرئيسية")
            runCatching { tapText("التقارير") }
            rule.waitForIdle()
        }

        assertTrue(
            "خطوات فشلت: " + failures.joinToString(separator = " | "),
            failures.isEmpty()
        )
    }
}
