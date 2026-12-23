package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One expense recorded inside a month's envelope.
 * Soft delete only (deleted_at) — financial history is never hard deleted.
 */
@Entity(
    tableName = "EnvelopeEntry",
    foreignKeys = [
        ForeignKey(
            entity = MonthEnvelope::class,
            parentColumns = ["id"],
            childColumns = ["month_envelope_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["month_envelope_id"]),
        Index(value = ["date"])
    ]
)
data class EnvelopeEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "month_envelope_id")
    val monthEnvelopeId: Long,
    val description: String,
    val amount: Long, // piastres, always positive
    val date: LocalDate,
    /** PaymentMethod.CASH / ONLINE / CARD, or null when he has not said. */
    @ColumnInfo(name = "payment_method")
    val paymentMethod: String? = null,
    /**
     * A تسوية row: the difference between what the app had for this envelope and what he
     * actually counted. Its amount is the only one allowed to be negative, and it is what
     * moves the balance back in line without rewriting a single recorded expense.
     */
    @ColumnInfo(name = "is_adjustment")
    val isAdjustment: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
