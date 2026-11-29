package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * مصروف إضافي من المتبقي (غير مرتبط بظرف).
 */
@Entity(
    tableName = "ExtraExpense",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["monthId"]),
        Index(value = ["date"])
    ]
)
data class ExtraExpense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthId: Long,
    val description: String,
    val amount: Long, // in piastres, always positive
    val date: LocalDate,
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
    val deletedAt: LocalDate? = null
)