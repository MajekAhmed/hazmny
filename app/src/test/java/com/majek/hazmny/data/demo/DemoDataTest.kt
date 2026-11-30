package com.majek.hazmny.data.demo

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

        assertEquals(7, active.size)
        assertEquals(855_000L, active.sumOf { it.allocation }) // 8,550 EGP
        assertTrue("an inactive envelope must keep its amount", DemoData.envelopes.any { !it.isActive })
    }

    @Test
    fun onlineObligationsMatchTheSheetTotal() {
        assertEquals(10, DemoData.obligations.size)
        assertEquals(217_000L, DemoData.obligations.sumOf { it.amount }) // 2,170 EGP
    }

    @Test
    fun paidObligationsMatchTheSheetStatuses() {
        val paid = DemoData.obligations.filter { it.paidThisMonth }

        assertEquals(7, paid.size)
        assertEquals(145_500L, paid.sumOf { it.amount }) // 1,455 EGP paid, 715 EGP still due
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
