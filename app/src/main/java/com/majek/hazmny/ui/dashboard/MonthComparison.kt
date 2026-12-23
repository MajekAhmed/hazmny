package com.majek.hazmny.ui.dashboard

/**
 * مقارنة الشهر باللي قبله: «أقل ١٢٪ من الشهر اللي فات».
 *
 * Only a month that actually spent something can be compared against: a month with no
 * recorded spend has no baseline, and inventing one (or dividing by zero) would print a
 * number that means nothing.
 */
object MonthComparison {

    /** The change in percent, rounded to the nearest whole number, or null with no baseline. */
    fun percentChange(current: Long, previous: Long?): Int? {
        if (previous == null || previous <= 0L) return null
        return Math.round((current - previous) * 100.0 / previous).toInt()
    }
}
