package com.majek.hazmny.ui.monthsetup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for the month setup maths and money parsing (no Android needed). */
class MonthSetupUiStateTest {

    @Test
    fun parsesPlainAndGroupedAmounts() {
        assertEquals(850_000L, parsePiastres("8,500"))
        assertEquals(850_000L, parsePiastres("8500"))
        assertEquals(850_050L, parsePiastres("8,500.50"))
        assertEquals(0L, parsePiastres(""))
        assertEquals(0L, parsePiastres("abc"))
        assertEquals(0L, parsePiastres("-5"))
    }

    @Test
    fun totalIsTheSumOfTheEnvelopes() {
        val state = MonthSetupPreviewState
        assertEquals(535_000L, state.totalAllocatedPiastres)
    }

    @Test
    fun cannotStartWithoutASalary() {
        assertFalse(MonthSetupPreviewState.copy(salaryText = "").canStart)
        assertFalse(MonthSetupPreviewState.copy(salaryText = "0").canStart)
        assertTrue(MonthSetupPreviewState.canStart)
    }

    @Test
    fun savingBlocksStartingAgain() {
        assertFalse(MonthSetupPreviewState.copy(isSaving = true).canStart)
    }
}
