package com.majek.hazmny.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * سجل دفع الالتزام الأون لاين لشهر محدد.
 */
@Entity(
    tableName = "MonthOnlinePayment",
    foreignKeys = [
        ForeignKey(
            entity = Month::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = OnlineObligation::class,
            parentColumns = ["id"],
            childColumns = ["obligationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["monthId"]),
        Index(value = ["obligationId"]),
        Index(value = ["monthId", "obligationId"], unique = true)
    ]
)
data class MonthOnlinePayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthId: Long,
    val obligationId: Long,
    val amountPaid: Long = 0L, // in piastres
    val isPaid: Boolean = false,
    val paidDate: LocalDate? = null,
    val createdAt: LocalDate = LocalDate.now(),
    val updatedAt: LocalDate = LocalDate.now()
)