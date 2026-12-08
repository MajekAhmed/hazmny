package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * A fixed online obligation (internet, insurance, mobile, installments...).
 * Not tied to a month: it repeats until [endDate] (null = open ended).
 */
@Entity(
    tableName = "OnlineObligation",
    indices = [
        Index(value = ["is_active"]),
        Index(value = ["deleted_at"])
    ]
)
data class OnlineObligation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val amount: Long, // piastres
    val category: String,
    @ColumnInfo(name = "payment_tool")
    val paymentTool: String,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate? = null,
    @ColumnInfo(name = "end_date")
    val endDate: LocalDate? = null,
    val priority: Int = 0,
    /**
     * The moment he asked to be reminded about this obligation, as epoch milliseconds, or
     * null when he did not. Per obligation and to the minute: the moment is his to pick, so
     * it is stored as a moment, not as a rule.
     */
    @ColumnInfo(name = "reminder_at")
    val reminderAtMillis: Long? = null,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
