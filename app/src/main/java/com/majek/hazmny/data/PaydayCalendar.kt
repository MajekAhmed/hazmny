package com.majek.hazmny.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * When a budget month starts and ends.
 *
 * The month runs from the payday to the day before the next payday, not from the first of the
 * calendar month: someone paid on the 25th budgets the 25th to the 24th. The month carries the
 * calendar month its payday falls in, so «ديسمبر» with payday 25 is 25 Dec → 24 Jan.
 *
 * The payday is any day he was actually paid on, 1…31; payday 1 is the plain calendar month.
 * A payday that a short month does not have (31 in April) lands on that month's last day instead
 * of overflowing into the next.
 */
object PaydayCalendar {

    /**
     * Which calendar month a payday-to-payday month is called.
     *
     * SPENT_IN: the month the money is spent in. A window that starts on the 21st of November and
     * ends on the 20th of December is «ديسمبر», because that is the month it pays for.
     * STARTED_IN: the month the window starts in, which would call the same window «نوفمبر».
     *
     * This is the one line that decides it for the whole app: the label, the new-month entry and
     * the closed-month list all read it from here.
     */
    enum class LabelMode { SPENT_IN, STARTED_IN }

    val LABEL_MODE: LabelMode = LabelMode.SPENT_IN

    /** The calendar month a month starting on [startYear]/[startMonth] is called. */
    fun labelOf(startYear: Int, startMonth: Int, payday: Int, mode: LabelMode = LABEL_MODE): YearMonth =
        when (mode) {
            LabelMode.STARTED_IN -> YearMonth.of(startYear, startMonth)
            LabelMode.SPENT_IN -> YearMonth.from(startOfNext(startYear, startMonth, payday).minusDays(1))
        }

    /** The first day of the month that carries the label [labelYear]/[labelMonth]. */
    fun startOfLabel(labelYear: Int, labelMonth: Int, payday: Int, mode: LabelMode = LABEL_MODE): LocalDate =
        when (mode) {
            LabelMode.STARTED_IN -> startOf(labelYear, labelMonth, payday)
            LabelMode.SPENT_IN -> {
                val previous = YearMonth.of(labelYear, labelMonth).minusMonths(1)
                startOf(previous.year, previous.monthValue, payday)
            }
        }

    /** The days a payday can be, in the order the picker shows them: 1 to 31. */
    val OPTIONS: List<Int> = (1..31).toList()

    const val DEFAULT: Int = 25

    fun isValid(payday: Int): Boolean = payday in 1..31

    fun validOrDefault(payday: Int): Int = if (isValid(payday)) payday else DEFAULT

    /** The first day of the month that carries this payday. */
    fun startOf(year: Int, month: Int, payday: Int): LocalDate {
        val yearMonth = YearMonth.of(year, month)
        // يوم قبض غلط (شهر قديم قبل ما يوم القبض يبقى موجود، أو صفر) مايوقّعش التطبيق:
        // بنرجع ليوم القبض الافتراضي بدل ما نحسب يوم ٠.
        val safe = validOrDefault(payday)
        val day = if (safe == 1) 1 else minOf(safe, yearMonth.lengthOfMonth())
        return yearMonth.atDay(day)
    }

    /** The first day of the following month, which is where this one ends. */
    fun startOfNext(year: Int, month: Int, payday: Int): LocalDate {
        val next = YearMonth.of(year, month).plusMonths(1)
        return startOf(next.year, next.monthValue, payday)
    }

    /**
     * الشهر اللي [today] جواه فعلًا، بالشهر اللي بدايته فيه.
     *
     * الشهر هو الفترة اللي بتبدأ يوم القبض اللي عدّى: يوم ٢٦ بقبض ٢١ معناها إنه في الشهر
     * اللي بدايته ٢٢، مهما كان الشهر اللي على الشاشة. الشهر بيتحسب من التاريخ، مش بيتجمّع.
     */
    fun periodContaining(today: LocalDate, payday: Int): YearMonth {
        val safe = validOrDefault(payday)
        val day = if (safe == 1) 1 else minOf(safe, today.lengthOfMonth())
        return if (today.dayOfMonth >= day) YearMonth.from(today)
        else YearMonth.from(today).minusMonths(1)
    }

    /** True while [today] falls inside the month that carries this payday. */
    fun isRunning(today: LocalDate, year: Int, month: Int, payday: Int): Boolean =
        today >= startOf(year, month, payday) && today < startOfNext(year, month, payday)

    /** How many days ago the payday was, for the banner. Negative before it. */
    fun daysSincePayday(today: LocalDate, year: Int, month: Int, payday: Int): Int =
        ChronoUnit.DAYS.between(startOf(year, month, payday), today).toInt()

    /** The month that starts after the given one. */
    fun nextMonth(year: Int, month: Int): Pair<Int, Int> {
        val next = YearMonth.of(year, month).plusMonths(1)
        return next.year to next.monthValue
    }
}
