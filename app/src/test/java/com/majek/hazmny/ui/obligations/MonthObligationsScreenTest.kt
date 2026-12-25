package com.majek.hazmny.ui.obligations

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** صفحة التزامات الشهر: الملخص، السطور بمصدرها، والحالة الفاضية لما الكل يتعلم. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h1600dp-xxhdpi")
class MonthObligationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val start = LocalDate.of(2026, 12, 25)
    private val end = LocalDate.of(2027, 1, 24)

    private fun row(id: Long, name: String, amount: Long, paid: Boolean, source: MonthObligations.Source) =
        MonthObligations.Row(
            obligationId = id,
            name = name,
            duePiastres = amount,
            isPaid = paid,
            source = source,
            paymentTool = if (source is MonthObligations.Source.Card) MonthObligations.CARD else "حساب بنكي",
            envelopeName = (source as? MonthObligations.Source.Envelope)?.name,
            totalPiastres = null,
            paidPiastres = if (paid) amount else 0L,
            remainingPiastres = if (paid) 0L else amount,
            remainingCount = null,
            startsOn = null,
            endsOn = null
        )

    private val rows = listOf(
        row(1, "اشتراك الإنترنت", 20_000L, false, MonthObligations.Source.Tool("حساب بنكي")),
        row(2, "غاز", 10_000L, true, MonthObligations.Source.Envelope("ظرف المرافق")),
        row(3, "اشتراك تطبيقات", 6_000L, false, MonthObligations.Source.Card(MonthObligations.CARD))
    )

    private fun totals(allPaid: Boolean): MonthObligations.Totals {
        val list = if (allPaid) {
            rows.map { it.copy(isPaid = true, paidPiastres = it.duePiastres, remainingPiastres = 0L) }
        } else {
            rows
        }
        return MonthObligations.Totals(
            rows = list,
            duePiastres = list.sumOf { it.duePiastres },
            paidPiastres = list.filter { it.isPaid }.sumOf { it.duePiastres },
            remainingPiastres = list.sumOf { if (it.isPaid) 0L else it.duePiastres },
            count = list.size,
            paidCount = list.count { it.isPaid }
        )
    }

    @Test
    fun theMonthListsEveryObligationWithWhereItComesFrom() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                MonthObligationsScreen(totals = totals(false), periodStart = start, periodEnd = end)
            }
        }
        composeRule.onNodeWithTag("month-obligations-title").assertIsDisplayed()
        composeRule.onNodeWithTag("month-obligations-remaining").assertIsDisplayed()
        composeRule.onNodeWithText("1 من 3 متعلم").assertIsDisplayed()
        composeRule.onNodeWithText("غاز").assertIsDisplayed()
        composeRule.onNodeWithText("ظرف المرافق").assertIsDisplayed()
    }

    @Test
    fun whenEverythingIsPaidThePageSaysTheCardIsGone() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                MonthObligationsScreen(totals = totals(true), periodStart = start, periodEnd = end)
            }
        }
        composeRule.onNodeWithTag("month-obligations-empty").assertIsDisplayed()
        composeRule.onNodeWithText("3 من 3 متعلم").assertIsDisplayed()
    }
}
