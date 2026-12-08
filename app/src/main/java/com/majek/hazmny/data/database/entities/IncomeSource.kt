package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Where money comes in from: a salary, a side job, rent, anything he names.
 *
 * The catalogue is his, the amounts are per month (see [MonthIncome]): a source exists
 * once and each month says what it brought in, so a month with no bonus does not need a
 * second source and a source he stops using does not disappear from past months.
 */
@Entity(
    tableName = "IncomeSource",
    indices = [Index(value = ["deleted_at"])]
)
data class IncomeSource(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    /** The permanent salary row: one per database, never renamed, never removed. */
    @ColumnInfo(name = "is_salary")
    val isSalary: Boolean = false,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
