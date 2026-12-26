package com.majek.hazmny.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * سجل الترقية ١٦→١٧: كل فاتورة أون لاين اتحوّلت لبند جوه ظرف، بأرقامها.
 *
 * ده مش شاشة ولا تقرير — ده إثبات. لو رقم اتغيّر، الصف هنا بيقول إيه اللي اتغيّر وإمتى
 * وفي أي ظرف، و[foldedItemId] هو البند القديم اللي اتطبق على الفاتورة (اتشال من الشهر
 * بعد ما حالته انتقلت للفاتورة) عشان الفلوس تتحسب مرة واحدة.
 */
@Entity(tableName = "BillConversionLog")
data class BillConversionLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "obligation_id")
    val obligationId: Long,
    @ColumnInfo(name = "obligation_name")
    val obligationName: String,
    /** مبلغ الفاتورة بالقرش، وقت التحويل. */
    val amount: Long,
    @ColumnInfo(name = "envelope_id")
    val envelopeId: Long,
    @ColumnInfo(name = "envelope_name")
    val envelopeName: String,
    /** الشهر اللي فيه البند اللي أثبت التحويل. */
    @ColumnInfo(name = "month_id")
    val monthId: Long,
    /** البند اللي اتطبق على الفاتورة، لو كان موجود في نفس الشهر. */
    @ColumnInfo(name = "folded_item_id")
    val foldedItemId: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDate = LocalDate.now()
)
