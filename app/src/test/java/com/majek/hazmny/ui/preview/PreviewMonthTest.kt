package com.majek.hazmny.ui.preview

import com.majek.hazmny.ui.dashboard.DashboardPreviewState
import com.majek.hazmny.ui.income.IncomePreviewState
import com.majek.hazmny.ui.reports.ReportsPreviewState
import com.majek.hazmny.ui.transactions.TransactionsPreviewState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The stills are what he judges, so the fixture behind them has to hold together. If a
 * screen disagrees with this, the screen is wrong: every total on every still is a sum of
 * PreviewMonth's rows.
 */
class PreviewMonthTest {

    @Test
    fun theMonthsSpendingIsItsRows() {
        assertEquals(558_000L, PreviewMonth.spentPiastres)
        assertEquals(
            PreviewMonth.spentPiastres,
            PreviewMonth.envelopeSpentPiastres + PreviewMonth.withoutEnvelopePiastres
        )
    }

    @Test
    fun envelopeSpendingIsTheSumOfItsWedges() {
        assertEquals(409_000L, PreviewMonth.envelopeSpentPiastres)
        assertEquals(
            PreviewMonth.envelopeSpentPiastres,
            PreviewMonth.spentByEnvelope().values.sum()
        )
    }

    @Test
    fun spendingWithoutAnEnvelopeIsBillsPlusExtras() {
        assertEquals(149_000L, PreviewMonth.withoutEnvelopePiastres)
        assertEquals(
            PreviewMonth.withoutEnvelopePiastres,
            PreviewMonth.onlinePaidPiastres + PreviewMonth.extrasPiastres
        )
    }

    @Test
    fun theDashboardStillAgreesWithTheFixture() {
        assertEquals(PreviewMonth.spentPiastres, DashboardPreviewState.cashSpentPiastres +
            DashboardPreviewState.extraSpentPiastres + DashboardPreviewState.onlinePaidPiastres)
        assertEquals(PreviewMonth.envelopeSpentPiastres, DashboardPreviewState.cashSpentPiastres)
        assertEquals(PreviewMonth.extrasPiastres, DashboardPreviewState.extraSpentPiastres)
        assertEquals(PreviewMonth.remainingPiastres, DashboardPreviewState.remainingPiastres)
        assertEquals(
            PreviewMonth.envelopesRemainingPiastres,
            DashboardPreviewState.envelopesRemainingPiastres
        )
        // The ring's wedges are the same rows the envelope list draws.
        assertEquals(
            PreviewMonth.envelopeSpentPiastres,
            DashboardPreviewState.envelopes.sumOf { it.spentPiastres }
        )
    }

    @Test
    fun theTransactionsStillAgreesWithTheFixture() {
        assertEquals(PreviewMonth.spentPiastres, TransactionsPreviewState.totalPiastres)
        assertEquals(
            PreviewMonth.envelopeSpentPiastres,
            TransactionsPreviewState.rows
                .filter { it.kind == com.majek.hazmny.ui.transactions.TransactionKind.Envelope }
                .sumOf { it.amountPiastres }
        )
    }

    @Test
    fun theReportsWindowAgreesWithTheMonthItEndsOn() {
        val series = PreviewMonth.monthlySeries(6)
        assertEquals(6, series.size)
        assertEquals(PreviewMonth.spentPiastres, series.last().spentPiastres)
        assertEquals(PreviewMonth.envelopeSpentPiastres, series.last().envelopeSpentPiastres)
        // The chart and the ring are the same money: the envelope spends are part of the totals.
        val envelopeOverWindow = series.sumOf { it.envelopeSpentPiastres }
        assertEquals(envelopeOverWindow, PreviewMonth.spentByEnvelopeOverMonths(6).values.sum())
        assertTrue(envelopeOverWindow < series.sumOf { it.spentPiastres })
    }

    @Test
    fun aShorterWindowIsTheTailOfTheLongerOne() {
        assertEquals(PreviewMonth.monthlySeries(6).takeLast(3), PreviewMonth.monthlySeries(3))
        assertEquals(PreviewMonth.month, PreviewMonth.monthlySeries(1).single().month)
    }

    @Test
    fun theReportsStillIsTheSharedWindow() {
        val state = ReportsPreviewState
        assertEquals(
            PreviewMonth.monthlySeries(6).map { it.spentPiastres },
            state.series.map { it.spentPiastres }
        )
        assertEquals(
            PreviewMonth.spentByEnvelopeOverMonths(6).values.sum(),
            state.envelopeTotalPiastres
        )
        assertEquals(state.totalPiastres, state.series.sumOf { it.spentPiastres })
        assertEquals(0L, state.averagePiastres % 100L)
        assertTrue(state.envelopeTotalPiastres < state.totalPiastres)
    }

    /**
     * One extra source, and every screen that shows what came in has to move with it.
     * The hero reads the income total, not the salary, so this fails if it goes back.
     */
    @Test
    fun theIncomePageAndTheHeroCountTheSameSources() {
        assertEquals(850_000L, PreviewMonth.incomePiastres)
        assertTrue(PreviewMonth.incomeSources.any { !it.isSalary })
        assertEquals(PreviewMonth.incomePiastres, IncomePreviewState.totalPiastres)
        assertEquals(IncomePreviewState.totalPiastres, DashboardPreviewState.incomePiastres)
        // أسطورة الكارت بتقسّم الدخل: مخصص + فواتير + إضافي + متاح = الدخل.
        assertEquals(
            PreviewMonth.incomePiastres,
            PreviewMonth.cashAllocatedPiastres + PreviewMonth.onlinePaidPiastres +
                PreviewMonth.extrasPiastres + PreviewMonth.remainingPiastres
        )
    }

    /**
     * Every figure on a still has to survive being subtracted against another figure on the
     * same screen: الكاش minus what the envelopes spent is متبقي الأظرف, exactly.
     */
    @Test
    fun theCashCardIsTheEnvelopeRowsAndSubtractsToTheRemaining() {
        assertEquals(
            PreviewMonth.envelopes.sumOf { it.allocatedPiastres },
            PreviewMonth.cashAllocatedPiastres
        )
        assertEquals(
            PreviewMonth.cashAllocatedPiastres - PreviewMonth.envelopeSpentPiastres,
            PreviewMonth.envelopesRemainingPiastres
        )
        // «متاح» في الكارت = الدخل ناقص المخصص ناقص الفواتير ناقص الإضافي (نفس MonthSummary.remaining).
        // مش الدخل ناقص كل المصروف: ده رقم تاني، وكان بيخلي الأسطورة تجمع أكتر من الدخل.
        assertEquals(
            PreviewMonth.incomePiastres - PreviewMonth.onlinePaidPiastres -
                PreviewMonth.cashAllocatedPiastres - PreviewMonth.extrasPiastres,
            PreviewMonth.remainingPiastres
        )
        assertEquals(
            PreviewMonth.incomePiastres,
            PreviewMonth.cashAllocatedPiastres + PreviewMonth.onlinePaidPiastres +
                PreviewMonth.extrasPiastres + PreviewMonth.remainingPiastres
        )
    }
}
