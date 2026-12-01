package com.majek.hazmny.data.demo

import com.majek.hazmny.data.database.entities.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the demo dataset: the numbers below are the totals of the owner's
 * spreadsheet (December 2026). If someone edits the seed, this test fails and
 * forces a conscious decision instead of silently changing the demo month.
 */
class DemoDataTest {

    @Test
    fun activeEnvelopesMatchTheSheetTotal() {
        val active = DemoData.envelopes.filter { it.isActive }

        assertEquals(8, active.size)
        assertEquals(955_000L, active.sumOf { it.allocation }) // 9,550 EGP
        assertTrue("an inactive envelope must keep its amount", DemoData.envelopes.any { !it.isActive })
    }

    @Test
    fun obligationsAreSplitBetweenOnlineAndCash() {
        assertEquals(11, DemoData.obligations.size)

        val online = DemoData.obligations.filter { it.paymentMethod == PaymentMethod.ONLINE }
        val cash = DemoData.obligations.filter { it.paymentMethod == PaymentMethod.CASH }
        assertEquals(10, online.size)
        assertEquals(1, cash.size)
        // A fixed cash payment is paid once and never becomes an envelope.
        assertEquals(250_000L, cash.sumOf { it.amount }) // 2,500 EGP جمعية العمرة
    }

    @Test
    fun paidObligationsMatchTheSheetStatuses() {
        val paid = DemoData.obligations.filter { it.paidThisMonth }

        assertEquals(7, paid.size)
        // The two ended installments (تكييف، نغم) are paid in the sheet but must
        // be skipped by the month engine, so December only carries 5 of them.
        assertEquals(145_500L, paid.sumOf { it.amount })
    }

    @Test
    fun endedInstallmentsAreMarkedWithEndDates() {
        val decemberStart = java.time.LocalDate.of(2026, 12, 1)
        val ended = DemoData.obligations.filter { it.endDate?.isBefore(decemberStart) == true }

        assertEquals(2, ended.size)
        assertTrue(ended.any { it.name == "قسط التكييف كارت نغم" })
        assertTrue(ended.any { it.name == "جمعية نغم" })
    }

    @Test
    fun salaryAndPaydayAreTheDocumentedOnes() {
        assertEquals(1_509_500L, DemoData.SALARY_PIASTRES) // 15,095 EGP
        assertEquals(22, DemoData.PAYDAY)
        assertEquals(12, DemoData.MONTH)
        assertEquals(2026, DemoData.YEAR)
    }

    @Test
    fun everyEnvelopeNameIsUnique() {
        val names = DemoData.envelopes.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }
}
