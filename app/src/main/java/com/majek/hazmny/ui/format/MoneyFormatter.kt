package com.majek.hazmny.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Formats and parses money. Amounts are always Long piastres (AGENTS.md §4):
 * 1 EGP = 100 piastres.
 *
 * Arabic screens use Latin digits (`ar-EG-u-nu-latn`) to match the owner's sheet
 * and the DESIGN.md mockups. No Double is used for money, only BigDecimal for
 * rendering and parsing.
 */
object MoneyFormatter {

    const val PIASTRES_PER_EGP = 100L

    private val LATIN_ARABIC: Locale = Locale.forLanguageTag("ar-EG-u-nu-latn")
    private val ARABIC_INDIC_ZERO = '\u0660' // ٠
    private val ARABIC_INDIC_NINE = '\u0669' // ٩
    private val EXTENDED_ARABIC_ZERO = '\u06F0' // ۰
    private val EXTENDED_ARABIC_NINE = '\u06F9' // ۹

    /** Arabic keeps its language but always shows Latin digits. */
    fun displayLocale(locale: Locale): Locale =
        if (locale.language == "ar") LATIN_ARABIC else locale

    /**
     * Formats piastres for display: `15,095` or `1,234.56` when there are
     * piastres. Negative amounts keep their minus sign (overspent cash).
     */
    fun format(piastres: Long, locale: Locale): String {
        val amount = BigDecimal.valueOf(piastres, 2)
        val formatter = NumberFormat.getNumberInstance(displayLocale(locale)).apply {
            minimumFractionDigits = if (piastres % PIASTRES_PER_EGP == 0L) 0 else 2
            maximumFractionDigits = 2
        }
        return formatter.format(amount)
    }

    /**
     * Parses user input into piastres.
     *
     * Accepts Arabic-Indic digits, a decimal comma or dot, and thousands
     * separators (`,` `٬` space). Returns null for empty, negative or invalid
     * input so the ViewModel can show a translated error.
     */
    fun parseToPiastres(input: String): Long? {
        val normalized = buildString {
            input.trim().forEach { char ->
                when {
                    char in ARABIC_INDIC_ZERO..ARABIC_INDIC_NINE ->
                        append('0' + (char - ARABIC_INDIC_ZERO))
                    char in EXTENDED_ARABIC_ZERO..EXTENDED_ARABIC_NINE ->
                        append('0' + (char - EXTENDED_ARABIC_ZERO))
                    char == '\u066B' -> append('.') // Arabic decimal separator ٫
                    char == ',' || char == '\u066C' || char == ' ' || char == '\u00A0' -> Unit
                    else -> append(char)
                }
            }
        }
        if (normalized.isEmpty()) return null

        val value = normalized.toBigDecimalOrNull() ?: return null
        if (value.signum() < 0) return null

        return try {
            value.movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (error: ArithmeticException) {
            null
        }
    }
}
