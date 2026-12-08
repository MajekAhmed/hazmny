package com.majek.hazmny.ui.envelopedetail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

/** Arithmetic of screen 4, checked off-device. */
class EnvelopeDetailStateTest {

    private fun expense(id: Long, amount: Long) = ExpenseRow(
        id = id,
        description = "بند",
        amountPiastres = amount,
        date = LocalDate.of(2026, 11, 7)
    )

    private fun state(allocated: Long, vararg amounts: Long) = EnvelopeDetailUiState(
        isLoading = false,
        hasEnvelope = true,
        name = "ظرف",
        manualAllocatedPiastres = allocated,
        entries = amounts.mapIndexed { index, amount -> expense(index.toLong() + 1, amount) }
    )

    @Test
    fun spentIsTheSumOfEveryEntryNotAPage() {
        val state = state(300_000L, 45_000L, 32_000L, 18_000L)
        assertEquals(95_000L, state.spentPiastres)
    }

    @Test
    fun remainingAndProgressFollowTheAllocation() {
        val state = state(300_000L, 180_000L)
        assertEquals(120_000L, state.remainingPiastres)
        assertEquals(0.6f, state.progress, 0.001f)
    }

    @Test
    fun overspendClampsProgressAndGoesNegative() {
        val state = state(70_000L, 90_000L)
        assertEquals(1f, state.progress, 0.001f)
        assertEquals(-20_000L, state.remainingPiastres)
    }

    @Test
    fun entriesAreDrawnNewestDateFirst() {
        val state = EnvelopeDetailUiState(
            entries = listOf(
                expense(1, 10_000L).copy(date = LocalDate.of(2026, 11, 7)),
                expense(2, 10_000L).copy(date = LocalDate.of(2026, 11, 12)),
                expense(3, 10_000L).copy(date = LocalDate.of(2026, 11, 9))
            )
        )
        assertEquals(listOf(2L, 3L, 1L), state.sortedEntries.map { it.id })
    }

    @Test
    fun emptyEnvelopeIsZeroSpentAndFullRemaining() {
        val state = state(300_000L)
        assertFalse(state.entries.isNotEmpty())
        assertEquals(0L, state.spentPiastres)
        assertEquals(300_000L, state.remainingPiastres)
        assertEquals(0f, state.progress, 0.001f)
    }

    @Test
    fun zeroAllocationHasNoProgressAndNoCrash() {
        val state = state(0L)
        assertEquals(0f, state.progress, 0.001f)
        assertEquals(0L, state.remainingPiastres)
    }
}
