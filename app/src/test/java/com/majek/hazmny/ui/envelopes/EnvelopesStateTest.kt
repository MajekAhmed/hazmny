package com.majek.hazmny.ui.envelopes

import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.model.EnvelopeRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The maths and the colour rules of screen 3, checked off-device. */
class EnvelopesStateTest {

    private fun row(allocated: Long, spent: Long) = EnvelopeRow(
        monthEnvelopeId = 1,
        name = "ظرف",
        allocatedPiastres = allocated,
        spentPiastres = spent
    )

    @Test
    fun remainingIsAllocatedMinusSpent() {
        assertEquals(120_000L, row(300_000L, 180_000L).remainingPiastres)
    }

    @Test
    fun overBudgetRemainingGoesNegative() {
        assertEquals(-5_000L, row(70_000L, 75_000L).remainingPiastres)
    }

    @Test
    fun progressIsSpentOverAllocatedAndClamped() {
        assertEquals(0.6f, row(300_000L, 180_000L).progress, 0.001f)
        assertEquals(1f, row(70_000L, 75_000L).progress, 0.001f)
    }

    @Test
    fun zeroAllocationIsNotEnabledAndHasNoProgress() {
        val zero = row(0L, 0L)
        assertFalse(zero.isEnabled)
        assertEquals(0f, zero.progress, 0.001f)
    }

    @Test
    fun statusColourFollowsProjectThresholds() {
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(row(300_000L, 180_000L)))
        assertEquals(HazmnyColors.Amber, envelopeStatusColor(row(155_000L, 124_000L)))
        assertEquals(HazmnyColors.RedAlert, envelopeStatusColor(row(70_000L, 70_000L)))
        assertEquals(HazmnyColors.RedAlert, envelopeStatusColor(row(70_000L, 90_000L)))
    }

    @Test
    fun totalsAddUpEveryEnvelope() {
        val state = EnvelopesUiState(
            isLoading = false,
            hasMonth = true,
            envelopes = listOf(row(300_000L, 180_000L), row(70_000L, 70_000L), row(0L, 0L))
        )
        assertEquals(370_000L, state.totalAllocatedPiastres)
        assertEquals(250_000L, state.totalSpentPiastres)
    }

    @Test
    fun theSheetReadsTheAmountHeTypes() {
        assertEquals(300_000L, EnvelopesUiState(amountText = "3,000").amountPiastres)
        assertEquals(0L, EnvelopesUiState(amountText = "").amountPiastres)
        // A name is all the sheet needs; an amount is optional, and zero means غير مفعّل.
        assertTrue(EnvelopesUiState(nameText = "مصاريف البيت").canSaveTemplate)
        assertFalse(EnvelopesUiState(nameText = "  ").canSaveTemplate)
    }
}
