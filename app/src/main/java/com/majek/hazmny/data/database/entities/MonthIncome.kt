package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * What one income source brought into one month, in piastres.
 *
 * One row per source per month: the month's income is the sum of these rows, never a
 * number typed somewhere else, so the hero and the sources list cannot disagree.
 */
@Entity(
    tableName = "MonthIncome",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["month_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = IncomeSource::class,
            parentColumns = ["id"],
            childColumns = ["income_source_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["month_id"]),
        Index(value = ["income_source_id"]),
        Index(value = ["month_id", "income_source_id"], unique = true)
    ]
)
data class MonthIncome(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "month_id")
    val monthId: Long,
    @ColumnInfo(name = "income_source_id")
    val incomeSourceId: Long,
    val amount: Long = 0L, // piastres
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now()
)
