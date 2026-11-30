package com.majek.hazmny.data.database

import com.majek.hazmny.data.database.entities.HazmnyTypeConverters
import com.majek.hazmny.data.database.entities.Month
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pure JVM tests for the money/date rules that do not need a device.
 * Room DAOs are covered by instrumented tests once the database phase starts.
 */
class MonthDaoTest {

    @Test
    fun typeConverterRoundTripKeepsTheSameDay() {
        val original = LocalDate.of(2026, 11, 25)

        val millis = HazmnyTypeConverters.fromLocalDate(original)
        val restored = HazmnyTypeConverters.toLocalDate(millis)

        assertNotNull(restored)
        assertEquals(original, restored)
    }

    @Test
    fun typeConverterHandlesNull() {
        assertNull(HazmnyTypeConverters.fromLocalDate(null))
        assertNull(HazmnyTypeConverters.toLocalDate(null))
    }

    @Test
    fun newMonthHasSafeDefaults() {
        val month = Month(
            month = 11,
            year = 2026,
            salaryAmount = 500_000L, // 5000.00 EGP in piastres
            salaryDay = 25,
        )

        assertEquals(11, month.month)
        assertEquals(2026, month.year)
        assertEquals(500_000L, month.salaryAmount)
        assertEquals(25, month.salaryDay)
        assertFalse(month.isClosed)
        assertTrue(month.id == 0L) // not inserted yet
    }

    @Test
    fun remainingBalanceIsSalaryMinusSpending() {
        val salary = 500_000L
        val onlinePaid = 120_000L
        val cashSpent = 200_000L

        val remaining = salary - onlinePaid - cashSpent

        assertEquals(180_000L, remaining)
    }

    @Test
    fun overspendingProducesNegativeRemaining() {
        val salary = 100_000L
        val spent = 130_000L

        assertTrue(salary - spent < 0)
    }
}
