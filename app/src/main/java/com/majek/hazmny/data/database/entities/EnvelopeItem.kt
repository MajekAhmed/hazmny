package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * A بند inside one envelope of one month: a named line with its own value and a
 * paid mark (his example: ظرف التعليم holds درس عربي، درس انجليزي، درس ماث).
 *
 * The paid mark is spending: what he marks مسدد is money that left, so it counts in
 * المنصرف and drops المتبقي (his rule, 1.7.0 bug report). It never changes the item's
 * value and never moves money between envelopes - the cash physically sits in one
 * envelope - and it writes no expense row, so nothing is counted twice.
 */
@Entity(
    tableName = "EnvelopeItem",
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
        Index(value = ["deleted_at"])
    ]
)
data class EnvelopeItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "month_envelope_id")
    val monthEnvelopeId: Long,
    val name: String,
    val amount: Long = 0L, // piastres
    /** His chosen icon and colour for this بند; null means the inferred one. */
    @ColumnInfo(name = "icon_key")
    val iconKey: String? = null,
    @ColumnInfo(name = "color_key")
    val colorKey: String? = null,
    @ColumnInfo(name = "is_paid")
    val isPaid: Boolean = false,
    @ColumnInfo(name = "paid_date")
    val paidDate: LocalDate? = null,
    /** PaymentMethod.CASH / ONLINE / CARD, or null when he has not said. */
    @ColumnInfo(name = "payment_method")
    val paymentMethod: String? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
