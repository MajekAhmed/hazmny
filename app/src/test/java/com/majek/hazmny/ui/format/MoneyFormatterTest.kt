package com.majek.hazmny.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/**
 * Money must render with Latin digits in Arabic (DESIGN.md mockups and the
 * owner's sheet) and must parse both Arabic-Indic and Latin input.
 */
class MoneyFormatterTest {

    private val arabic = Locale.forLanguageTag("ar-EG")
    private val english = Locale.US

    @Test
    fun formatsWholeAmountsWithGroupingInBothLanguages() {
        assertEquals("15,095", MoneyFormatter.format(1_509_500L, arabic))
        assertEquals("15,095", MoneyFormatter.format(1_509_500L, english))
    }

    @Test
    fun keepsPiastresOnlyWhenTheyExist() {
        assertEquals("1,234.56", MoneyFormatter.format(123_456L, english))
        assertEquals("0.05", MoneyFormatter.format(5L, arabic))
        assertEquals("0", MoneyFormatter.format(0L, english))
    }

    @Test
    fun formatsNegativeRemaining() {
        assertEquals("-25", MoneyFormatter.format(-2_500L, arabic))
        assertEquals("-25", MoneyFormatter.format(-2_500L, english))
    }

    @Test
    fun parsesLatinAndArabicDigits() {
        assertEquals(1_509_500L, MoneyFormatter.parseToPiastres("15,095"))
        assertEquals(250_000L, MoneyFormatter.parseToPiastres("٢٥٠٠"))
        assertEquals(250_000L, MoneyFormatter.parseToPiastres("۲۵۰۰"))
        assertEquals(123_456L, MoneyFormatter.parseToPiastres("1,234.56"))
        assertEquals(123_456L, MoneyFormatter.parseToPiastres("1٬234٫56"))
    }

    @Test
    fun roundsFractionsOfAPiastre() {
        assertEquals(1_235L, MoneyFormatter.parseToPiastres("12.345"))
    }

    @Test
    fun rejectsEmptyNegativeAndInvalidInput() {
        assertNull(MoneyFormatter.parseToPiastres(""))
        assertNull(MoneyFormatter.parseToPiastres("   "))
        assertNull(MoneyFormatter.parseToPiastres("-5"))
        assertNull(MoneyFormatter.parseToPiastres("abc"))
        assertNull(MoneyFormatter.parseToPiastres("1.2.3"))
    }
}
