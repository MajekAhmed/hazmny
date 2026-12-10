package com.majek.hazmny.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for the dashboard row maths (no Android needed). */
class EnvelopeBalanceUiTest {

    @Test
    fun remainingIsAllocatedMinusSpent() {
        val row = EnvelopeBalanceUi(1L, "ظرف البيت", 300_000L, 180_000L)
        assertEquals(120_000L, row.remainingPiastres)
    }

    @Test
    fun overspentEnvelopeGoesNegative() {
        val row = EnvelopeBalanceUi(1L, "ظرف الخروج", 40_000L, 55_000L)
        assertEquals(-15_000L, row.remainingPiastres)
        assertEquals(1f, row.progress)
    }

    @Test
    fun progressIsClampedAndSafeWhenAllocationIsZero() {
        assertEquals(0.5f, EnvelopeBalanceUi(1L, "أ", 100_000L, 50_000L).progress)
        assertEquals(0f, EnvelopeBalanceUi(2L, "ب", 0L, 0L).progress)
    }

    @Test
    fun zeroAllocationEnvelopeIsNotEnabled() {
        assertFalse(EnvelopeBalanceUi(1L, "ظرف السيارة", 0L, 0L).isEnabled)
        assertTrue(EnvelopeBalanceUi(2L, "ظرف المواصلات", 50_000L, 0L).isEnabled)
    }
}
