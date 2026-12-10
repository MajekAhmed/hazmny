package com.majek.hazmny.ui.history

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The cash block has to equal the rows under it: it is the one place on the month detail
 * whose whole job is to show where the money went, so it is derived from those rows rather
 * than totalled separately.
 */
class MonthDetailReconcileTest {

    private val envelopes = listOf(
        HistoryEnvelopeRow(1, "مصروف البيت", 300_000L, 268_000L),
        HistoryEnvelopeRow(2, "التعليم", 155_000L, 155_000L),
        HistoryEnvelopeRow(3, "المواصلات", 50_000L, 32_000L),
        HistoryEnvelopeRow(4, "المرافق", 30_000L, 41_000L),
        HistoryEnvelopeRow(5, "ظرف متوقف", 20_000L, 0L)
    )

    private val state = MonthDetailUiState(
        isLoading = false,
        month = 10,
        year = 2026,
        salaryPiastres = 1_250_000L,
        onlineDuePiastres = 156_000L,
        onlinePaidPiastres = 156_000L,
        onlinePaidCount = 9,
        onlineTotalCount = 9,
        extraSpentPiastres = 22_000L,
        isClosed = true,
        envelopes = envelopes
    )

    @Test
    fun theBlockEqualsTheRowsItRenders() {
        assertEquals(envelopes.sumOf { it.allocatedPiastres }, state.cashAllocatedPiastres)
        assertEquals(envelopes.sumOf { it.spentPiastres }, state.cashSpentPiastres)
    }

    @Test
    fun theCashTotalIsWhatLeftTheEnvelopesPlusTheExtras() {
        assertEquals(496_000L, state.cashSpentPiastres)
        assertEquals(518_000L, state.cashTotalPiastres)
    }

    @Test
    fun theRemainingFollowsTheSameNumbersTheBlockShows() {
        assertEquals(555_000L, state.cashAllocatedPiastres)
        assertEquals(1_250_000L - 156_000L - 555_000L - 22_000L, state.remainingPiastres)
        assertEquals(517_000L, state.remainingPiastres)
    }

    @Test
    fun aStoppedEnvelopeWithMoneyStillGetsCountedAndHasARow() {
        val stopped = state.envelopes.first { it.name == "ظرف متوقف" }
        assertEquals(20_000L, stopped.allocatedPiastres)
        assertEquals(true, state.envelopes.contains(stopped))
    }
}
