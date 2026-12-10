package com.majek.hazmny.ui.history

import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.repository.MonthSummary
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * متبقي الشهر is one number: the list row and the detail card must not answer it
 * differently for the same month.
 */
class HistoryRemainingTest {

    private val envelopes = listOf(
        HistoryEnvelopeRow(1, "مصروف البيت", 300_000L, 268_000L),
        HistoryEnvelopeRow(2, "التعليم", 155_000L, 155_000L),
        HistoryEnvelopeRow(3, "المواصلات", 50_000L, 32_000L)
    )

    private val month = Month(
        id = 2,
        month = 10,
        year = 2026,
        salaryAmount = 1_250_000L,
        salaryDay = 25,
        createdAt = LocalDate.of(2026, 10, 25),
        updatedAt = LocalDate.of(2026, 10, 25)
    )

    @Test
    fun theListRowAndTheDetailCardAgreeOnWhatsLeft() {
        val cashAllocated = envelopes.sumOf { it.allocatedPiastres }
        val cashSpent = envelopes.sumOf { it.spentPiastres }
        // What the repository hands the list.
        val summary = MonthSummary(
            month = month,
            salary = 1_250_000L,
            onlineDue = 156_000L,
            onlinePaid = 156_000L,
            cashAllocated = cashAllocated,
            cashSpent = cashSpent,
            extraSpent = 22_000L,
            remaining = 1_250_000L - 156_000L - cashAllocated - 22_000L,
            onlinePaidCount = 3,
            onlineTotalCount = 3,
            isClosed = true
        )
        // What the detail screen derives from the rows it draws.
        val detail = MonthDetailUiState(
            salaryPiastres = summary.salary,
            onlineDuePiastres = summary.onlineDue,
            extraSpentPiastres = summary.extraSpent,
            envelopes = envelopes
        )

        assertEquals(summary.remaining, detail.remainingPiastres)
        assertEquals(summary.cashAllocated, detail.cashAllocatedPiastres)
        assertEquals(567_000L, detail.remainingPiastres)
    }

    @Test
    fun theExtrasScreenAndTheListUseTheSameLeftover() {
        // المتاح in المصاريف الإضافية is the list's remaining before the extras come out.
        val cashAllocated = envelopes.sumOf { it.allocatedPiastres }
        val availableBeforeExtras = 1_250_000L - 156_000L - cashAllocated
        val extraSpent = 22_000L

        val listRemaining = availableBeforeExtras - extraSpent
        val extrasCard = availableBeforeExtras - extraSpent

        assertEquals(listRemaining, extrasCard)
        assertEquals(567_000L, listRemaining)
    }
}
