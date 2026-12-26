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
    /**
     * The envelope this bill is charged to, or null when it is charged to the month itself.
     *
     * One bill, one place. A bill with an envelope is money that leaves that envelope's
     * allocation, so it is deducted once - inside the envelope, which is already out of the
     * salary. A bill without one is deducted straight from the salary as an online bill.
     * The two can never both count it, which is what «كل بند ثابت بيتحسب مرة واحدة» means.
     *
     * No SQL foreign key on purpose: the envelope is soft-deleted, and a constraint would
     * fight that. The repository reads the envelope's own deleted_at when it totals a month.
     */
    @ColumnInfo(name = "envelope_id")
    val envelopeId: Long? = null,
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
