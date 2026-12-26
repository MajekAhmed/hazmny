package com.majek.hazmny.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * الشهر بيتحسب من التاريخ، مش بيتجمّع: الفترة اللي النهارده جواها هي الشهر اللي بدايته عدّت.
 */
class PaydayCalendarPeriodTest {

    @Test
    fun todayFallsInThePeriodThatStartedOnTheLastPayday() {
        // قبض ٢١، النهارده ٢٦ ديسمبر: الفترة بدأت ٢٢ ديسمبر، فهي شهر ديسمبر.
        assertEquals(
            YearMonth.of(2026, 12),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 12, 26), 21)
        )
    }

    @Test
    fun aDayBeforeThePaydayStillBelongsToThePreviousPeriod() {
        // ٥ يناير وقبض ٢١: القبض اللي عدّى كان ٢١ ديسمبر، فالفترة ديسمبر مش يناير.
        assertEquals(
            YearMonth.of(2025, 12),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 1, 5), 21)
        )
    }

    @Test
    fun thePaydayItselfOpensItsOwnPeriodAndTheDayAfterStaysInIt() {
        // قبض ٢١: الفترة بتبدأ ٢١ يناير وتخلص ٢٠ فبراير، فالاتنين جوه يناير.
        assertEquals(
            YearMonth.of(2026, 1),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 1, 21), 21)
        )
        assertEquals(
            YearMonth.of(2026, 1),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 1, 22), 21)
        )
        // وأول ما يجي القبض اللي بعده، تبقى فترة فبراير.
        assertEquals(
            YearMonth.of(2026, 2),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 2, 21), 21)
        )
    }

    @Test
    fun aPaydayOfThirtyOneIsClampedToTheEndOfAShortMonth() {
        // قبض ٣١: فبراير بيبدأ ٢٨، فأول مارس لسه في فترة فبراير.
        assertEquals(
            YearMonth.of(2026, 2),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 3, 1), 31)
        )
        assertEquals(
            YearMonth.of(2026, 3),
            PaydayCalendar.periodContaining(LocalDate.of(2026, 3, 31), 31)
        )
    }

    @Test
    fun thePeriodItNamesIsTheOneIsRunningAgreesWith() {
        val days = listOf(
            LocalDate.of(2026, 1, 21), LocalDate.of(2026, 1, 22), LocalDate.of(2026, 2, 28),
            LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 26), LocalDate.of(2027, 1, 1)
        )
        for (payday in listOf(1, 21, 25, 28, 30, 31)) {
            for (day in days) {
                val period = PaydayCalendar.periodContaining(day, payday)
                assertEquals(
                    "قبض $payday يوم $day",
                    true,
                    PaydayCalendar.isRunning(day, period.year, period.monthValue, payday)
                )
            }
        }
    }
}
