package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * An extra expense paid from what is left of the salary (no envelope).
 */
@Entity(
    tableName = "ExtraExpense",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["month_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["month_id"]),
        Index(value = ["date"])
    ]
)
data class ExtraExpense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "month_id")
    val monthId: Long,
    val description: String,
    val amount: Long, // piastres, always positive
    val date: LocalDate,
    /** PaymentMethod.CASH / ONLINE / CARD, or null when he has not said. */
    @ColumnInfo(name = "payment_method")
    val paymentMethod: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
