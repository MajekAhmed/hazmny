package com.majek.hazmny.data.repository

import java.time.LocalDate

/**
 * What is still owed on installments: the monthly figure times the months left.
 *
 * An installment is an online obligation with an end date, so the months still to pay come
 * from today to that date - never from how many rows exist.
 */
data class InstallmentsOutstanding(
    val totalPiastres: Long = 0L,
    val count: Int = 0,
    val lastDate: LocalDate? = null
)
