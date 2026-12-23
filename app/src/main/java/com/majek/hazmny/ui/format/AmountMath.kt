package com.majek.hazmny.ui.format

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * خانة المبلغ بتاخد جمع وطرح، زي آلة حاسبة صغيرة: «45+30» بقت 75.
 *
 * The sheet stores piastres, so the sum is read here and nowhere else: a field that holds
 * «45+30» answers 7500 the same way «75» does. Anything it cannot read whole comes back as
 * null, and the sheet treats that as "not entered yet" instead of guessing a number.
 */
object AmountMath {

    /** Characters that mean "add" and "subtract", including the ones a phone keyboard sends. */
    private val plus = setOf('+', '＋')
    private val minus = setOf('-', '−', '–', '—')

    fun evaluate(input: String): Long? {
        val text = normalizeDigits(input).trim()
        if (text.isEmpty()) return null

        var total = BigDecimal.ZERO
        var sign = 1
        var term = StringBuilder()
        var terms = 0

        // «-300» is a real answer in تسوية: the envelope went further than its allocation.
        var body = text
        val first = text.firstOrNull()
        if (first != null && first in minus) {
            sign = -1
            body = text.drop(1)
        }

        fun flush(): Boolean {
            if (term.isEmpty()) return false
            val value = parseNumber(term.toString()) ?: return false
            total = total.add(value.multiply(BigDecimal(sign)))
            term = StringBuilder()
            terms += 1
            return true
        }

        for (character in body) {
            when {
                character in plus -> {
                    if (!flush()) return null
                    sign = 1
                }
                character in minus -> {
                    if (!flush()) return null
                    sign = -1
                }
                character == ' ' || character == '\u00A0' || character == '\u200F' -> Unit
                else -> term.append(character)
            }
        }
        if (!flush()) return null
        if (terms == 0) return null
        return total.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    /** True when the text is a sum and not one plain number, so the sheet can show the result. */
    fun hasOperator(input: String): Boolean {
        val text = normalizeDigits(input)
        return text.any { it in plus || it in minus }
    }

    /**
     * ٤٥ / ۴۵ -> 45. The Arabic keyboard sends Arabic-Indic digits even though the field
     * asks for numbers, and a digit it cannot read would silently turn a spend into zero.
     */
    fun normalizeDigits(input: String): String {
        val builder = StringBuilder(input.length)
        for (character in input) {
            val code = character.code
            when (code) {
                in 0x0660..0x0669 -> builder.append(('0' + (code - 0x0660)))
                in 0x06F0..0x06F9 -> builder.append(('0' + (code - 0x06F0)))
                else -> builder.append(character)
            }
        }
        return builder.toString()
    }

    /** One number inside the sum: group separators out, the Arabic decimal mark in. */
    private fun parseNumber(text: String): BigDecimal? {
        val cleaned = text
            .replace("٬", "")
            .replace(",", "")
            .replace("٫", ".")
            .trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toBigDecimalOrNull()
    }
}
