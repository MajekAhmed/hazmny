package com.majek.hazmny.ui.envelopes

import com.majek.hazmny.ui.model.EnvelopeRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The month-over-month line on an envelope row: up, down, unchanged, and the case where
 * there is no earlier month to compare with. A row with nothing to compare must say nothing
 * rather than imply he spent zero last month.
 */
class EnvelopeComparisonTest {

    private fun row(spent: Long, previous: Long?) = EnvelopeRow(
        monthEnvelopeId = 1L,
        name = "ظرف مصروف البيت",
        allocatedPiastres = 300_000L,
        spentPiastres = spent,
        previousSpentPiastres = previous
    )

    @Test
    fun spendingLessThanLastMonthIsNegative() {
        assertEquals(-25_000L, row(spent = 180_000L, previous = 205_000L).spendDeltaPiastres)
    }

    @Test
    fun spendingMoreThanLastMonthIsPositive() {
        assertEquals(24_000L, row(spent = 124_000L, previous = 100_000L).spendDeltaPiastres)
    }

    @Test
    fun theSameSpendIsZero() {
        assertEquals(0L, row(spent = 200_000L, previous = 200_000L).spendDeltaPiastres)
    }

    @Test
    fun aFirstMonthHasNoComparison() {
        assertNull(row(spent = 200_000L, previous = null).spendDeltaPiastres)
    }
}
