package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Payment record of one fixed obligation in one month.
 *
 * [amountPaid] and [paymentMethod] are snapshots, so editing the obligation
 * later never rewrites history (PROJECT.md §6).
 *
 * The SQL table keeps the historical name `MonthOnlinePayment` (see
 * [FixedObligation] for why table renames are avoided on API 26).
 */
@Entity(
    tableName = "MonthOnlinePayment",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["month_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FixedObligation::class,
            parentColumns = ["id"],
            childColumns = ["obligation_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["month_id"]),
        Index(value = ["obligation_id"]),
        Index(value = ["month_id", "obligation_id"], unique = true),
        Index(value = ["payment_method"]),
    ],
)
data class MonthObligationPayment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "month_id")
    val monthId: Long,
    @ColumnInfo(name = "obligation_id")
    val obligationId: Long,
    @ColumnInfo(name = "amount_paid")
    val amountPaid: Long = 0L, // piastres
    @ColumnInfo(name = "is_paid")
    val isPaid: Boolean = false,
    @ColumnInfo(name = "payment_method")
    val paymentMethod: PaymentMethod = PaymentMethod.ONLINE,
    @ColumnInfo(name = "paid_date")
    val paidDate: LocalDate? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
)
