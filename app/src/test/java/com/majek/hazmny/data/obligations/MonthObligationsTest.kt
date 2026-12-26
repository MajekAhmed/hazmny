package com.majek.hazmny.data.obligations

import com.majek.hazmny.data.database.entities.MonthOnlinePayment
import com.majek.hazmny.data.database.entities.OnlineObligation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * التزامات الشهر على داتا ماجيك الحقيقية: المنتهي واللي على صفر بره الحساب، والقسط
 * بيتحسب على المتبقي منه مش على الشهر.
 */
class MonthObligationsTest {

    private val periodStart = LocalDate.of(2026, 12, 25)
    private val periodEnd = LocalDate.of(2027, 1, 24)

    private fun bill(id: Long, name: String, amount: Long, tool: String, envelopeId: Long? = null) =
        OnlineObligation(
            id = id,
            name = name,
            amount = amount,
            category = "فواتير",
            paymentTool = tool,
            startDate = null,
            endDate = null,
            envelopeId = envelopeId
        )

    private fun installment(id: Long, name: String, amount: Long, start: LocalDate, end: LocalDate) =
        OnlineObligation(
            id = id,
            name = name,
            amount = amount,
            category = "مشتريات منزلية",
            paymentTool = MonthObligations.CARD,
            startDate = start,
            endDate = end
        )

    private val envelopes = mapOf(5L to "ظرف المرافق", 6L to "ظرف السيارة")

    private fun payments(vararg paid: Long) = paid.associateWith {
        MonthOnlinePayment(id = it, monthId = 1L, obligationId = it, amountPaid = 0L, isPaid = true)
    }

    @Test
    fun theFinishedInstallmentsAndTheZeroOneAreNotCounted() {
        val totals = MonthObligations.of(
            obligations = listOf(
                bill(1, "اشتراك الإنترنت", 20_000L, "حساب بنكي"),
                bill(2, "باقة الموبايل", 15_000L, "حساب بنكي"),
                bill(3, "تأمين طبي", 25_000L, "حساب بنكي"),
                bill(4, "اشتراك تطبيقات", 6_000L, MonthObligations.CARD),
                bill(5, "صدقة شهرية", 10_000L, "حساب بنكي"),
                bill(6, "جمعية العائلة", 0L, "حساب بنكي"),
                bill(7, "صيانة السيارة", 12_000L, "نقدي", envelopeId = 6L),
                bill(8, "غاز", 10_000L, "نقدي", envelopeId = 5L),
                bill(9, "كهرباء", 18_000L, "حساب بنكي", envelopeId = 5L),
                // قسطين خلصوا قبل الشهر ده
                installment(10, "قسط الأجهزة", 50_000L, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 11, 1)),
                installment(11, "قسط الثلاجة", 50_000L, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 11, 1))
            ),
            payments = payments(1, 2, 3, 5),
            envelopeNames = envelopes,
            periodStart = periodStart,
            periodEnd = periodEnd
        )

        assertEquals("٨ التزامات بس", 8, totals.count)
        assertEquals("إجمالي مستحق الشهر", 116_000L, totals.duePiastres)
        assertEquals("المدفوع", 70_000L, totals.paidPiastres)
        assertEquals("الباقي", 46_000L, totals.remainingPiastres)
        assertEquals(4, totals.paidCount)
        assertTrue("مفيش قسط منتهي في السطور", totals.rows.none { it.name.startsWith("قسط") })
        assertTrue("مفيش صفر في السطور", totals.rows.none { it.name == "جمعية العائلة" })
    }

    @Test
    fun aBillInsideAnEnvelopeIsChargedToTheEnvelope() {
        val totals = MonthObligations.of(
            obligations = listOf(
                bill(8, "غاز", 10_000L, "نقدي", envelopeId = 5L),
                bill(4, "اشتراك تطبيقات", 6_000L, MonthObligations.CARD)
            ),
            payments = emptyMap(),
            envelopeNames = envelopes,
            periodStart = periodStart,
            periodEnd = periodEnd
        )
        val gas = totals.rows.first { it.name == "غاز" }
        assertEquals(MonthObligations.Source.Envelope("ظرف المرافق"), gas.source)
        val apps = totals.rows.first { it.name == "اشتراك تطبيقات" }
        assertEquals(MonthObligations.Source.Card(MonthObligations.CARD), apps.source)
    }

    @Test
    fun aRunningInstallmentCountsItsRemainingMonthsNotItsMonthlyShare() {
        val totals = MonthObligations.of(
            obligations = listOf(
                installment(12, "قسط التلفزيون", 50_000L, LocalDate.of(2026, 12, 25), LocalDate.of(2027, 5, 25))
            ),
            payments = emptyMap(),
            envelopeNames = envelopes,
            periodStart = periodStart,
            periodEnd = periodEnd
        )
        val row = totals.rows.single()
        assertEquals("٦ أقساط من ديسمبر لمايو", 6, row.remainingCount)
        assertEquals("إجمالي القسط", 300_000L, row.totalPiastres)
        assertEquals("المتبقي", 300_000L, row.remainingPiastres)
        assertEquals("الشهر ده", 50_000L, row.duePiastres)
    }

    @Test
    fun aMonthlyBillHasNoCountAndSaysOngoing() {
        val totals = MonthObligations.of(
            obligations = listOf(bill(1, "اشتراك الإنترنت", 20_000L, "حساب بنكي")),
            payments = payments(1),
            envelopeNames = envelopes,
            periodStart = periodStart,
            periodEnd = periodEnd
        )
        val row = totals.rows.single()
        assertNull("الفاتورة الشهرية مالهاش عدد أقساط", row.remainingCount)
        assertEquals("اتدفع", 20_000L, row.paidPiastres)
        assertEquals(0L, row.remainingPiastres)
        assertTrue(totals.allPaid)
    }
}
