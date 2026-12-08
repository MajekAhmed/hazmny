package com.majek.hazmny.ui.format

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Money is stored as Integer piastres (AGENTS.md §4) and only becomes a
 * display string here. Latin digits are used on purpose: the owner's sheet and
 * the approved design both show 8,500 rather than ٨٬٥٠٠.
 */
private val moneyFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

/** 850_000 piastres -> "8,500" (no currency suffix; the UI adds it). */
fun formatPiastres(piastres: Long): String = moneyFormat.format(piastres / 100.0)

/** Plain counts and day numbers, always Latin digits ("5", not "٥"). */
fun formatNumber(value: Int): String = moneyFormat.format(value)

/** "نوفمبر 2026" in Arabic, "November 2026" in English. */
fun formatMonthYear(month: Int, year: Int, locale: Locale): String {
    val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    return YearMonth.of(year, month).format(formatter)
}

/** "25 نوفمبر" — used on the salary card next to the payday. */
fun formatDayMonth(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM", locale))
