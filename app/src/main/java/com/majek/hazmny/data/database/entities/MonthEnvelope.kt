package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * An envelope inside one month plus the amount allocated to it that month.
 * The remaining balance is derived: allocation - sum(entries).
 */
@Entity(
    tableName = "MonthEnvelope",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["month_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Envelope::class,
            parentColumns = ["id"],
            childColumns = ["envelope_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["month_id"]),
        Index(value = ["envelope_id"]),
        Index(value = ["month_id", "envelope_id"], unique = true),
    ],
)
data class MonthEnvelope(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "month_id")
    val monthId: Long,
    @ColumnInfo(name = "envelope_id")
    val envelopeId: Long,
    @ColumnInfo(name = "allocated_amount")
    val allocatedAmount: Long = 0L, // piastres
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
)
