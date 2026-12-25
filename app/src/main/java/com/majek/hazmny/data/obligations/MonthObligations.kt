package com.majek.hazmny.data.obligations

import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * التزامات الشهر: كل التزام لسه شغال في الشهر ده، ومستحق كام منه، واتدفع منه إيه.
 *
 * واحد بيتحسب، وواحد بس:
 * - اللي لسه شغال: بدايته قبل آخر الشهر، ونهايته (لو ليها نهاية) مش قبل أول الشهر.
 * - اللي مبلغه أكبر من صفر: «جمعية العائلة» على صفر مش التزام شهري.
 * - القسط اللي خلص (نهايته قبل الشهر) خارج الحساب خالص، مش بيتضاف على الإجمالي.
 */
object MonthObligations {

    /** من فين بيتخصم الالتزام، زي ما الشاشة بتقولها. */
    sealed interface Source {
        data class Card(val name: String) : Source
        data class Envelope(val name: String) : Source
        data class Tool(val name: String) : Source
    }

    data class Row(
        val obligationId: Long,
        /** صف الدفع بتاع الشهر ده، عشان الشاشة تعلمه مدفوع أو ترجّعه. */
        val paymentId: Long? = null,
        val name: String,
        /** اللي بيتدفع الشهر ده. */
        val duePiastres: Long,
        val isPaid: Boolean,
        val source: Source,
        /** مين دفع: وسيلة الدفع نفسها. الكارت بيتحدد بيها مش بالظرف. */
        val paymentTool: String = "",
        /** البند اللي بيتحمّل في الميزانية، لو الالتزام جوه ظرف. */
        val envelopeName: String? = null,
        /** إجمالي الالتزام كله للقسط أو الجمعية، وnull للفاتورة الشهرية. */
        val totalPiastres: Long?,
        /** اللي اتدفع منه لحد دلوقتي: إجمالي القسط ناقص المتبقي، أو مبلغ الفاتورة لو اتدفعت. */
        val paidPiastres: Long,
        /** المتبقي على الالتزام كله (مش على الشهر). */
        val remainingPiastres: Long,
        /** عدد الأقساط المتبقية، وnull للفاتورة الشهرية (مستمر). */
        val remainingCount: Int?,
        val startsOn: LocalDate?,
        val endsOn: LocalDate?
    )

    data class Totals(
        val rows: List<Row>,
        val duePiastres: Long,
        val paidPiastres: Long,
        val remainingPiastres: Long,
        val count: Int,
        val paidCount: Int
    ) {
        val allPaid: Boolean get() = count > 0 && paidCount == count
    }

    fun of(
        obligations: List<OnlineObligation>,
        payments: Map<Long, MonthOnlinePayment>,
        envelopeNames: Map<Long, String>,
        periodStart: LocalDate,
        periodEnd: LocalDate
    ): Totals {
        val rows = obligations
            .filter { it.isActive && it.deletedAt == null && it.amount > 0L }
            .filter { it.startDate == null || !it.startDate.isAfter(periodEnd) }
            .filter { it.endDate == null || !it.endDate.isBefore(periodStart) }
            .sortedBy { it.name }
            .map { obligation ->
                val payment = payments[obligation.id]
                val isPaid = payment?.isPaid == true
                val end = obligation.endDate
                val remainingCount = end?.let { monthsLeft(periodStart, it) }
                val total = if (end != null && obligation.startDate != null) {
                    monthsLeft(obligation.startDate, end) * obligation.amount
                } else {
                    null
                }
                val remaining = remainingCount?.let { it * obligation.amount } ?: obligation.amount
                Row(
                    obligationId = obligation.id,
                    paymentId = payment?.id,
                    name = obligation.name,
                    duePiastres = obligation.amount,
                    isPaid = isPaid,
                    source = sourceOf(obligation, envelopeNames),
                    paymentTool = obligation.paymentTool,
                    envelopeName = obligation.envelopeId?.let { envelopeNames[it] },
                    totalPiastres = total,
                    paidPiastres = if (total != null) total - remaining else if (isPaid) obligation.amount else 0L,
                    remainingPiastres = if (isPaid && remainingCount == null) 0L else remaining,
                    remainingCount = remainingCount,
                    startsOn = obligation.startDate,
                    endsOn = end
                )
            }
        return Totals(
            rows = rows,
            duePiastres = rows.sumOf { it.duePiastres },
            paidPiastres = rows.filter { it.isPaid }.sumOf { it.duePiastres },
            remainingPiastres = rows.sumOf { it.duePiastres - if (it.isPaid) it.duePiastres else 0L },
            count = rows.size,
            paidCount = rows.count { it.isPaid }
        )
    }

    /** الظرف بيكسب: البند اللي جوه ظرف بيتخصم من الظرف حتى لو وسيلة دفعه حاجة تانية. */
    private fun sourceOf(obligation: OnlineObligation, envelopeNames: Map<Long, String>): Source {
        val envelopeId = obligation.envelopeId
        val envelopeName = envelopeId?.let { envelopeNames[it] }
        return if (envelopeName != null) {
            Source.Envelope(envelopeName)
        } else if (obligation.paymentTool == CARD) {
            Source.Card(obligation.paymentTool)
        } else {
            Source.Tool(obligation.paymentTool)
        }
    }

    const val CARD = "كارت المشتريات"

    /** عدد الأشهر من [from] لـ[to] شامل الطرفين، وصفر لو [to] قبل [from]. */
    fun monthsLeft(from: LocalDate, to: LocalDate): Int {
        val months = ChronoUnit.MONTHS.between(from.withDayOfMonth(1), to.withDayOfMonth(1)) + 1
        return months.coerceAtLeast(0L).toInt()
    }
}
