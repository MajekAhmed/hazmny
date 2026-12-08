package com.majek.hazmny.ui.installments

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Everything the purchases-card screen says about an installment comes from its two
 * dates, never from a stored count: a plan entered seven months late has to show seven
 * months gone, and a plan that has run out has to show nothing left.
 */
object InstallmentMath {

    /** Months the plan runs for, counting both the first and the last month. */
    fun totalMonths(start: LocalDate, end: LocalDate): Int {
        val months = ChronoUnit.MONTHS
            .between(start.withDayOfMonth(1), end.withDayOfMonth(1))
            .toInt() + 1
        return months.coerceAtLeast(1)
    }

    /** Months still to be paid, counting the current one. Zero once the plan has run out. */
    fun monthsRemaining(start: LocalDate, end: LocalDate, today: LocalDate): Int {
        val remaining = ChronoUnit.MONTHS
            .between(today.withDayOfMonth(1), end.withDayOfMonth(1))
            .toInt() + 1
        return remaining.coerceIn(0, totalMonths(start, end))
    }

    /** The end month of a plan that starts at [start] and runs for [months] months. */
    fun endFor(start: LocalDate, months: Int): LocalDate =
        start.withDayOfMonth(1).plusMonths((months - 1).toLong())

    fun rowFor(
        id: Long,
        name: String,
        monthlyPiastres: Long,
        start: LocalDate,
        end: LocalDate,
        today: LocalDate
    ): InstallmentRow = InstallmentRow(
        id = id,
        name = name,
        monthlyPiastres = monthlyPiastres,
        monthsRemaining = monthsRemaining(start, end, today),
        totalMonths = totalMonths(start, end)
    )
}
