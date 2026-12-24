package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * تحويل بين محفظتين: بيحرّك فلوس، ومش مصروف.
 *
 * [monthEnvelopeId] وسم اختياري بيقول الفلوس دي من مخصص أنهي ظرف — وسم بس، مش خصم:
 * لو خصم كمان، نفس الفلوس هتتخصم مرتين (مرة في التحويل ومرة وقت المصروف) والظرف يبقى
 * أقل من حقيقته للأبد.
 */
@Entity(
    tableName = "WalletTransfer",
    indices = [
        Index(value = ["date"]),
        Index(value = ["from_wallet"]),
        Index(value = ["to_wallet"])
    ]
)
data class WalletTransfer(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "from_wallet")
    val fromWallet: String,
    @ColumnInfo(name = "to_wallet")
    val toWallet: String,
    @ColumnInfo(name = "amount")
    val amount: Long, // piastres, always positive
    @ColumnInfo(name = "date")
    val date: LocalDate,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "month_envelope_id")
    val monthEnvelopeId: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDate = LocalDate.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: LocalDate? = null
)
