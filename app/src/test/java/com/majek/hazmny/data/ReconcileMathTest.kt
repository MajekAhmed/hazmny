package com.majek.hazmny.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** تسوية: the sign of the difference, before any database is involved. */
class ReconcileMathTest {

    @Test
    fun countedLessThanTheAppBelievedMeansMoreSpending() {
        assertEquals(
            200_00L,
            ReconcileMath.delta(currentRemainingPiastres = 800_00L, realRemainingPiastres = 600_00L)
        )
    }

    @Test
    fun countedMoreHandsTheDifferenceBack() {
        assertEquals(
            -150_00L,
            ReconcileMath.delta(currentRemainingPiastres = 600_00L, realRemainingPiastres = 750_00L)
        )
    }

    @Test
    fun anOverspentEnvelopeCanBeReconciledToo() {
        assertEquals(
            300_00L,
            ReconcileMath.delta(currentRemainingPiastres = -300_00L, realRemainingPiastres = -600_00L)
        )
    }

    @Test
    fun numbersThatAgreeWriteNothing() {
        assertEquals(
            0L,
            ReconcileMath.delta(currentRemainingPiastres = 450_00L, realRemainingPiastres = 450_00L)
        )
    }
}
