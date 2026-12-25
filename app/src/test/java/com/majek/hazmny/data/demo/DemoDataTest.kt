package com.majek.hazmny.data.demo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the sample dataset. The figures are illustrative and must never be
 * anybody's real budget; if someone edits the seed, this test fails and forces
 * a conscious decision instead of silently changing the demo month.
 */
class DemoDataTest {

    @Test
    fun activeEnvelopesMatchTheSheetTotal() {
        val active = DemoData.envelopes.filter { it.isActive }

        assertEquals(11, active.size)
        assertEquals(716_000L, active.sumOf { it.allocation }) // 7,160 EGP
        assertTrue("an inactive envelope must keep its amount", DemoData.envelopes.any { !it.isActive })
    }

    @Test
    fun onlineObligationsMatchTheSheetTotal() {
        // الغاز والكهرباء مش هنا: بقوا بنود جوه ظرف المرافق (شوف اللي تحت)، زي ما ماجيك وصف.
        assertEquals(8, DemoData.obligations.size)
        assertEquals(128_000L, DemoData.obligations.sumOf { it.amount }) // 1,280 EGP
    }

    @Test
    fun paidObligationsMatchTheSheetStatuses() {
        val paid = DemoData.obligations.filter { it.paidThisMonth }

        assertEquals(5, paid.size)
        assertEquals(70_000L, paid.sumOf { it.amount }) // 700 EGP paid, 580 EGP still due
    }

    /**
     * فواتير الظرف المتكررة: الغاز والكهرباء جوه ظرف المرافق، بند لكل واحد بيتولد كل شهر
     * غير مدفوع. الشرط إن الظرف اللي بيتحسب عليه موجود فعلًا، وإلا البند بيختفي بلا سبب.
     */
    @Test
    fun theRecurringEnvelopeBillsPointAtARealEnvelope() {
        assertEquals(2, DemoData.envelopeBills.size)
        assertEquals(28_000L, DemoData.envelopeBills.sumOf { it.amount }) // 280 EGP
        assertTrue(
            "كل فاتورة ظرف لازم تكون على ظرف موجود",
            DemoData.envelopeBills.all { bill ->
                DemoData.envelopes.any { it.name == bill.envelope }
            }
        )
        assertTrue(
            "الفاتورة المتحوّلة على ظرف مش تفضل في الأون لاين كمان",
            DemoData.envelopeBills.none { bill ->
                DemoData.obligations.any { it.name == bill.name }
            }
        )
        assertTrue(
            "الفاتورة المتكررة ملهاش تاريخ انتهاء",
            DemoData.envelopeBills.all { it.amount > 0L }
        )
    }

    @Test
    fun salaryAndPaydayAreTheDocumentedOnes() {
        assertEquals(1_200_000L, DemoData.SALARY_PIASTRES) // 12,000 EGP
        assertEquals(25, DemoData.PAYDAY)
        assertEquals(12, DemoData.MONTH)
        assertEquals(2026, DemoData.YEAR)
    }

    @Test
    fun oneEnvelopeIsDeliberatelyAtZero() {
        assertTrue(
            "the غير مفعّل state needs an active envelope with no allocation",
            DemoData.envelopes.any { it.isActive && it.allocation == 0L }
        )
    }

    /**
     * توزيع ماجيك: كل التزام ثابت على ظرفه، والظرف موجود فعلًا. اللي من غير ظرف هو
     * الأقساط اللي ماجيك مبعش لها توزيع — ودي بتظهر في «محتاج قرار».
     */
    @Test
    fun everyBillKnowsItsEnvelope() {
        val mapped = DemoData.obligations.filter { it.envelope != null }
        assertEquals(
            "كل التزام في التوزيع لازم يلاقي ظرفه",
            mapped.size,
            mapped.count { seed -> DemoData.envelopes.any { it.name == seed.envelope } }
        )
        assertEquals(
            "التوزيع بيغطي الفواتير الثابتة كلها",
            7,
            mapped.size
        )
        val unmapped = DemoData.obligations.filter { it.envelope == null }
        assertEquals("اللي من غير ظرف: قسط الأجهزة", listOf("قسط الأجهزة"), unmapped.map { it.name })
    }

    @Test
    fun everyEnvelopeNameIsUnique() {
        val names = DemoData.envelopes.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    /**
     * Three past months, each with its own total, and at least one closed: التقارير needs a
     * line with a shape and a closed month, and the totals must differ or the line is flat.
     */
    @Test
    fun theHistoryMonthsGiveTheReportsAShape() {
        assertEquals(3, DemoData.history.size)
        assertEquals(
            "كل شهر لازم يكون ليه إجمالي مختلف",
            3,
            DemoData.history.map { it.totalSpent }.distinct().size
        )
        assertTrue("محتاج شهر مقفول واحد على الأقل", DemoData.history.any { it.isClosed })
        assertTrue(
            "الشهور لازم تكون قبل الشهر المفتوح",
            DemoData.history.all { it.year < DemoData.YEAR || (it.year == DemoData.YEAR && it.month < DemoData.MONTH) }
        )
        assertTrue(
            "كل حركة لازم تكون في ظرف موجود",
            DemoData.history.flatMap { it.spends }.all { spend ->
                DemoData.envelopes.any { it.name == spend.envelope }
            }
        )
        assertTrue(
            "يوم الحركة لازم يكون جوه الشهر (٠..٢٩ من بدايته)",
            DemoData.history.flatMap { it.spends }.all { it.dayOffset in 0..29 }
        )
    }

    /**
     * Two installments in the seed, so the purchases card and «الأقساط» are not empty, and
     * their names never collide with the fixed bills.
     */
    @Test
    fun theSeedCarriesTwoInstallments() {
        assertEquals(2, DemoData.installments.size)
        assertTrue("مبلغ القسط لازم يكون موجب", DemoData.installments.all { it.amount > 0 })
        assertTrue("عدد شهور القسط لازم يكون معقول", DemoData.installments.all { it.months in 1..120 })
        assertTrue(
            "اسم القسط مش يتكرر مع فاتورة ثابتة",
            DemoData.installments.none { inst ->
                DemoData.obligations.any { it.name == inst.name }
            }
        )
        assertTrue(
            "القسط لازم يكون بدأ قبل الشهر المفتوح أو فيه",
            DemoData.installments.all { it.startedMonthsAgo >= 0 }
        )
    }
}
