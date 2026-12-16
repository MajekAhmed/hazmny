package com.majek.hazmny.data.database.dao

import java.time.LocalDate

/**
 * A spend with the month it belongs to, so البحث can run across every month and still say
 * which month each result came from. [ActivityRow] stays as it is for the month screens.
 */
data class DatedActivityRow(
    val id: Long,
    val description: String,
    val amountPiastres: Long,
    val date: LocalDate,
    /** The envelope's name; null for an extra expense, which belongs to no envelope. */
    val envelopeName: String?,
    val isExtra: Boolean,
    val isOnline: Boolean = false,
    val monthId: Long,
    val labelMonth: Int,
    val labelYear: Int
)
