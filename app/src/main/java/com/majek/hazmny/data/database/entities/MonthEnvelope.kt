package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * الظرف داخل شهر محدد مع المبلغ المخصص له في ذلك الشهر.
 */
@Entity(
    tableName = "MonthEnvelope",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Envelope::class,
            parentColumns = ["id"],
            childColumns = ["envelopeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["monthId"]),
        Index(value = ["envelopeId"]),
        Index(value = ["monthId", "envelopeId"], unique = true)
    ]
)
data class MonthEnvelope(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthId: Long,
    val envelopeId: Long,
    val allocatedAmount: Long = 0L, // in piastres
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now()
)