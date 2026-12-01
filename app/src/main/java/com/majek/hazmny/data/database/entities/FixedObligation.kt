package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * A fixed monthly obligation (internet, insurance, mobile, installments, a cash
 * standing payment...). Not tied to a month: it repeats until [endDate]
 * (null = open ended).
 *
 * The SQL table keeps the historical name `OnlineObligation` because renaming a
 * parent table on old SQLite versions (API 26) does not rewrite the child
 * foreign keys. The Kotlin name reflects what it really is now.
 */
@Entity(
    tableName = "OnlineObligation",
    indices = [
        Index(value = ["is_active"]),
        Index(value = ["deleted_at"]),
        Index(value = ["payment_method"]),
    ],
)
data class FixedObligation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val amount: Long, // piastres
    val category: String,
    @ColumnInfo(name = "payment_tool")
    val paymentTool: String,
    @ColumnInfo(name = "payment_method")
    val paymentMethod: PaymentMethod = PaymentMethod.ONLINE,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate? = null,
    @ColumnInfo(name = "end_date")
    val endDate: LocalDate? = null,
    val priority: Int = 0,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null,
)
