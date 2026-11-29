package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * مصروف مسجل داخل ظرف في شهر معين.
 * عند الحذف يُعاد المبلغ لرصيد الظرف تلقائياً في الـ Repository.
 */
@Entity(
    tableName = "EnvelopeEntry",
    foreignKeys = [
        ForeignKey(
            entity = MonthEnvelope::class,
            parentColumns = ["id"],
            childColumns = ["monthEnvelopeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["monthEnvelopeId"]),
        Index(value = ["date"])
    ]
)
data class EnvelopeEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthEnvelopeId: Long,
    val description: String,
    val amount: Long, // in piastres, always positive
    val date: LocalDate,
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now(),
    val deletedAt: LocalDate? = null
)