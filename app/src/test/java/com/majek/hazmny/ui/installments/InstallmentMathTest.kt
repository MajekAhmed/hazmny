package com.majek.hazmny.ui.installments

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** The screen's numbers must come from the two dates, never from a stored count. */
class InstallmentMathTest {

    private val today = LocalDate.of(2026, 12, 7)

    @Test
    fun aPlanStartedInJanuaryRunsTwelveMonthsAndHasOneLeftInDecember() {
        val start = LocalDate.of(2026, 1, 1)
        val end = InstallmentMath.endFor(start, 12)

        assertEquals(LocalDate.of(2026, 12, 1), end)
        assertEquals(12, InstallmentMath.totalMonths(start, end))
        assertEquals(1, InstallmentMath.monthsRemaining(start, end, today))
    }

    @Test
    fun aPlanAlreadySevenMonthsInShowsTheMonthsItHasLeft() {
        val start = LocalDate.of(2026, 6, 1) // June; December is month 7
        val end = InstallmentMath.endFor(start, 18)

        assertEquals(LocalDate.of(2027, 11, 1), end)
        assertEquals(18, InstallmentMath.totalMonths(start, end))
        assertEquals(12, InstallmentMath.monthsRemaining(start, end, today))
    }

    @Test
    fun aPlanThatHasRunOutShowsNothingLeft() {
        val start = LocalDate.of(2025, 1, 1)
        val end = InstallmentMath.endFor(start, 6)

        assertEquals(0, InstallmentMath.monthsRemaining(start, end, today))
    }

    @Test
    fun theCurrentMonthCountsAsOneLeft() {
        val start = LocalDate.of(2026, 12, 1)
        val end = InstallmentMath.endFor(start, 1)

        assertEquals(1, InstallmentMath.monthsRemaining(start, end, today))
    }

    @Test
    fun aRowCarriesTheSameNumbersTheSheetDerives() {
        val start = LocalDate.of(2026, 1, 1)
        val row = InstallmentMath.rowFor(
            id = 1,
            name = "قسط الأجهزة",
            monthlyPiastres = 40_000L,
            start = start,
            end = InstallmentMath.endFor(start, 12),
            today = today
        )

        assertEquals(1, row.monthsRemaining)
        assertEquals(12, row.totalMonths)
        assertEquals(11, row.paidMonths)
    }
}
