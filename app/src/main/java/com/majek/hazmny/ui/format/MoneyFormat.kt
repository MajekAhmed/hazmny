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
private val wholeFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

private val centsFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

/**
 * One shape for every amount in the app: whole pounds carry no decimals ("10,000"), and
 * anything with piastres always carries both ("1,325.30"). The old pattern dropped a
 * trailing zero, so «1,325.3» sat next to «5,060.26» in the same list and read as a
 * different kind of number.
 */
fun formatPiastres(piastres: Long): String =
    if (piastres % 100L == 0L) wholeFormat.format(piastres / 100L)
    else centsFormat.format(piastres / 100.0)

/** Plain counts and day numbers, always Latin digits ("5", not "٥"). */
fun formatNumber(value: Int): String = wholeFormat.format(value)

/** "نوفمبر 2026" in Arabic, "November 2026" in English. */
fun formatMonthYear(month: Int, year: Int, locale: Locale): String {
    val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    return YearMonth.of(year, month).format(formatter)
}

/** "2:20 ص" — the clock, in the reader's language, for «آخر تحديث». */
fun formatClock(time: java.time.LocalTime, locale: Locale): String =
    time.format(DateTimeFormatter.ofPattern("h:mm a", locale))

/** "25 نوفمبر" — used on the salary card next to the payday. */
fun formatDayMonth(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM", locale))
