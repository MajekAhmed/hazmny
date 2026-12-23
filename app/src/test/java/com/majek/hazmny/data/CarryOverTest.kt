package com.majek.hazmny.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** ترحيل فايض الظرف: السويتش اللي ماجيك طلبه، والافتراضي مقفول. */
class CarryOverTest {

    @Test
    fun withTheSwitchOffNothingChanges() {
        assertEquals(
            800_00L,
            CarryOver.allocation(
                previousAllocationPiastres = 800_00L,
                previousSpentPiastres = 300_00L,
                enabled = false
            )
        )
    }

    @Test
    fun withTheSwitchOnTheLeftoverIsCarried() {
        assertEquals(
            1_300_00L,
            CarryOver.allocation(
                previousAllocationPiastres = 800_00L,
                previousSpentPiastres = 300_00L,
                enabled = true
            )
        )
    }

    @Test
    fun aFullySpentEnvelopeCarriesItsAllocationAgain() {
        assertEquals(
            800_00L,
            CarryOver.allocation(
                previousAllocationPiastres = 800_00L,
                previousSpentPiastres = 800_00L,
                enabled = true
            )
        )
    }

    @Test
    fun anOverspentEnvelopeStopsAtZeroInsteadOfGoingNegative() {
        assertEquals(
            0L,
            CarryOver.allocation(
                previousAllocationPiastres = 100_00L,
                previousSpentPiastres = 400_00L,
                enabled = true
            )
        )
    }
}
