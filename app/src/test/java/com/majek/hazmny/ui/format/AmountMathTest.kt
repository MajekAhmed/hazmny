package com.majek.hazmny.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The amount field's little calculator (no Android needed). */
class AmountMathTest {

    @Test
    fun readsOnePlainNumberTheWayItAlwaysDid() {
        assertEquals(8_500_00L, AmountMath.evaluate("8,500"))
        assertEquals(8_500_50L, AmountMath.evaluate("8,500.50"))
        assertEquals(85_00L, AmountMath.evaluate("85"))
        assertEquals(85_00L, AmountMath.evaluate(" 85 "))
    }

    @Test
    fun addsAndSubtracts() {
        assertEquals(75_00L, AmountMath.evaluate("45+30"))
        assertEquals(35_00L, AmountMath.evaluate("45 + 30 - 40"))
        assertEquals(0L, AmountMath.evaluate("45+30-75"))
        assertEquals(65_00L, AmountMath.evaluate("100-35"))
        assertEquals(12_34L, AmountMath.evaluate("10+2.34"))
    }

    @Test
    fun readsArabicDigitsAndArabicDecimalMark() {
        assertEquals(75_00L, AmountMath.evaluate("٤٥+٣٠"))
        assertEquals(1_23L, AmountMath.evaluate("١٫٢٣"))
        assertEquals(75_00L, AmountMath.evaluate("۴۵+۳۰"))
    }

    @Test
    fun readsANegativeAnswerForReconciliation() {
        assertEquals(-300_00L, AmountMath.evaluate("-300"))
        assertEquals(-300_00L, AmountMath.evaluate("−300"))
        assertEquals(-15_00L, AmountMath.evaluate("-45+30"))
    }

    @Test
    fun refusesWhatItCannotReadInsteadOfGuessing() {
        assertNull(AmountMath.evaluate(""))
        assertNull(AmountMath.evaluate("   "))
        assertNull(AmountMath.evaluate("abc"))
        assertNull(AmountMath.evaluate("45+"))
        assertNull(AmountMath.evaluate("+45"))
        assertNull(AmountMath.evaluate("45++30"))
    }

    @Test
    fun knowsWhenTheTextIsASum() {
        assertTrue(AmountMath.hasOperator("45+30"))
        assertTrue(AmountMath.hasOperator("١٠٠-٢٠"))
        assertFalse(AmountMath.hasOperator("45"))
        assertFalse(AmountMath.hasOperator("8,500"))
    }
}
