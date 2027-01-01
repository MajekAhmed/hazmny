package com.majek.hazmny.ui.cards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * سطر الالتزام زي الديزين المعتمد: شبكة ٢×٢، و«باقي» رقم أقساط للقسط و«مستمر» للفاتورة.
 */
@RunWith(AndroidJUnit4::class)
class ObligationCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)

    private fun installment() = MonthObligations.Row(
        obligationId = 1L,
        name = "قسط الأجهزة",
        duePiastres = 40_000L,
        isPaid = false,
        source = MonthObligations.Source.Card(MonthObligations.CARD),
        totalPiastres = 160_000L,
        paidPiastres = 80_000L,
        remainingPiastres = 80_000L,
        remainingCount = 2,
        startsOn = LocalDate.of(2026, 10, 25),
        endsOn = LocalDate.of(2027, 1, 25)
    )

    private fun monthlyBill() = MonthObligations.Row(
        obligationId = 2L,
        name = "اشتراك تطبيقات",
        duePiastres = 6_000L,
        isPaid = false,
        source = MonthObligations.Source.Card(MonthObligations.CARD),
        totalPiastres = null,
        paidPiastres = 0L,
        remainingPiastres = 6_000L,
        remainingCount = null,
        startsOn = LocalDate.of(2026, 9, 25),
        endsOn = null
    )

    @Test
    fun anInstallmentShowsItsFourFiguresAndItsRemainingCount() {
        composeRule.setContent { HazmnyTheme(darkTheme = false) { ObligationCard(installment(), today = today) } }

        composeRule.onNodeWithTag("obligation-name-1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("مستحق").assertIsDisplayed()
        composeRule.onNodeWithText("إجمالي").assertIsDisplayed()
        composeRule.onNodeWithText("شهريًا").assertIsDisplayed()
        composeRule.onNodeWithText("متبقي").assertIsDisplayed()
        composeRule.onNodeWithText("باقي").assertIsDisplayed()
        composeRule.onNodeWithText("1,600").assertIsDisplayed()
        composeRule.onNodeWithText("400").assertIsDisplayed()
        composeRule.onNodeWithText("800").assertIsDisplayed()
        composeRule.onNodeWithText("2 قسط").assertIsDisplayed()
        composeRule.onNodeWithText("من 25 أكتوبر 2026 · لحد 25 يناير 2027").assertIsDisplayed()
    }

    @Test
    fun aMonthlyBillSaysPaidInsteadOfTotalAndOngoingInsteadOfACount() {
        composeRule.setContent { HazmnyTheme(darkTheme = false) { ObligationCard(monthlyBill(), today = today) } }

        composeRule.onNodeWithText("اتدفع").assertIsDisplayed()
        composeRule.onNodeWithText("مستمر").assertIsDisplayed()
        composeRule.onNodeWithText("من 25 سبتمبر 2026 · مستمر").assertIsDisplayed()
    }

    @Test
    fun aZeroCountIsZeroNotADivisionByZero() {
        assertEquals("٠ قسط", remainingLabel(remainingCount = 0, monthlyPiastres = 40_000L))
        assertEquals("٠ قسط", remainingLabel(remainingCount = 3, monthlyPiastres = 0L))
        assertEquals("مستمر", remainingLabel(remainingCount = null, monthlyPiastres = 6_000L))
        assertEquals("3 قسط", remainingLabel(remainingCount = 3, monthlyPiastres = 40_000L))
    }
}
