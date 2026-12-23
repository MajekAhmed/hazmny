package com.majek.hazmny.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** «أقل ١٢٪ من الشهر اللي فات» (no Android needed). */
class MonthComparisonTest {

    @Test
    fun comparesThisMonthAgainstTheLast() {
        assertEquals(-25, MonthComparison.percentChange(current = 7_500_00L, previous = 10_000_00L))
        assertEquals(50, MonthComparison.percentChange(current = 15_000_00L, previous = 10_000_00L))
        assertEquals(0, MonthComparison.percentChange(current = 10_000_00L, previous = 10_000_00L))
    }

    @Test
    fun roundsToTheNearestWholePercent() {
        assertEquals(-33, MonthComparison.percentChange(current = 6_667_00L, previous = 10_000_00L))
        assertEquals(7, MonthComparison.percentChange(current = 10_667_00L, previous = 10_000_00L))
    }

    @Test
    fun saysNothingWithoutABaseline() {
        assertNull(MonthComparison.percentChange(current = 5_000_00L, previous = null))
        assertNull(MonthComparison.percentChange(current = 5_000_00L, previous = 0L))
    }
}
