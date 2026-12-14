package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One budget month: the salary, the payday and whether the month is closed.
 * Amounts are stored as Integer piastres (AGENTS.md §4).
 * Column names are snake_case in SQLite; Kotlin properties stay camelCase.
 */
@Entity(
    tableName = "Month",
    indices = [Index(value = ["month", "year"], unique = true)]
)
data class Month(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val month: Int, // 1..12
    val year: Int,
    @ColumnInfo(name = "salary_amount")
    val salaryAmount: Long, // piastres
    @ColumnInfo(name = "salary_day")
    val salaryDay: Int, // 21..31, or 1 for the calendar month (see PaydayCalendar)
    @ColumnInfo(name = "is_closed")
    val isClosed: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    /**
     * The month this month is *called*, which is not always the month it starts in: a window
     * that opens on the 21st of November is «ديسمبر», because that is the month the money is
     * spent in (see PaydayCalendar.LABEL_MODE).
     *
     * The label is written when the month is created and never recomputed, so a closed month
     * keeps the exact title it went out with. Rows that predate this column carry null and fall
     * back to the calendar month they were stored under, which is the title he already saw.
     */
    @ColumnInfo(name = "label_month")
    val labelMonth: Int? = null,
    @ColumnInfo(name = "label_year")
    val labelYear: Int? = null
) {
    /** The month shown on screen: the recorded label, or the stored month for older rows. */
    val displayMonth: Int get() = labelMonth ?: month
    val displayYear: Int get() = labelYear ?: year
}
