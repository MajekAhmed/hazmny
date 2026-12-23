package com.majek.hazmny.data.database.dao

import java.time.LocalDate

/**
 * One thing that happened this month: a spend inside an envelope, or an extra expense.
 * Both come back in the same shape so the dashboard can show them in one list, newest
 * first, without deciding which table each row came from.
 */
data class ActivityRow(
    val id: Long,
    val description: String,
    val amountPiastres: Long,
    val date: LocalDate,
    /** The envelope's name; null for an extra expense, which belongs to no envelope. */
    val envelopeName: String?,
    val isExtra: Boolean,
    /** An online bill paid this month: spending that belongs to no envelope. */
    val isOnline: Boolean = false,
    /** How it was paid, when he said; null means he has not said. */
    val paymentMethod: String? = null
)
