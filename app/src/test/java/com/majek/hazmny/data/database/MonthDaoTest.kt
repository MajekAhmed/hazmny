package com.majek.hazmny.data.database

import com.majek.hazmny.data.database.entities.Month
import com.majek.hazmny.data.database.entities.TypeConverters
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * اختبار وحدة لمنطق شهر budget.
 * يُختبر التحويل بين التاريخ والقيم المخزنة، وحساب المتبقي.
 */
class MonthDaoTest {

    @Test
    fun typeConverterRoundTrip() {
        val original = LocalDate.of(2026, 11, 25)
        val millis = TypeConverters.fromLocalDate(original)
        val restored = TypeConverters.toLocalDate(millis)
        assertNotNull(restored)
        assertEquals(original, restored)
    }

    @Test
    fun monthEntityDefaults() {
        val month = Month(
            month = 11,
            year = 2026,
            salaryAmount = 500000, // 5000.00 جنية بالقرش
            salaryDay = 25
        )
        assertEquals(11, month.month)
        assertEquals(2026, month.year)
        assertEquals(500000, month.salaryAmount)
        assertEquals(25, month.salaryDay)
        assertFalse(month.isClosed)
        assertTrue(month.id == 0L) // المعرف قبل الإدراج
    }

    @Test
    fun remainingBalanceCalculation() {
        val salary = 500000L
        val onlinePaid = 120000L // 1200 جنية
        val cashSpent = 200000L // 2000 جنية
        val remaining = salary - onlinePaid - cashSpent
        assertEquals(180000, remaining) // 1800 جنية
    }

    private fun assertFalse(condition: Boolean) {
        assertEquals(false, condition)
    }
}