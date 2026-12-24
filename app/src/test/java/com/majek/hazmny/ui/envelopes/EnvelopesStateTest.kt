package com.majek.hazmny.ui.envelopes

import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.model.EnvelopeRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import com.majek.hazmny.ui.style.EnvelopeStatus
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The maths and the colour rules of screen 3, checked off-device. */
class EnvelopesStateTest {

    private fun row(allocated: Long, spent: Long) = EnvelopeRow(
        monthEnvelopeId = 1,
        name = "ظرف",
        allocatedPiastres = allocated,
        spentPiastres = spent
    )

    @Test
    fun remainingIsAllocatedMinusSpent() {
        assertEquals(120_000L, row(300_000L, 180_000L).remainingPiastres)
    }

    @Test
    fun overBudgetRemainingGoesNegative() {
        assertEquals(-5_000L, row(70_000L, 75_000L).remainingPiastres)
    }

    @Test
    fun progressIsSpentOverAllocatedAndClamped() {
        assertEquals(0.6f, row(300_000L, 180_000L).progress, 0.001f)
        assertEquals(1f, row(70_000L, 75_000L).progress, 0.001f)
    }

    @Test
    fun zeroAllocationIsNotEnabledAndHasNoProgress() {
        val zero = row(0L, 0L)
        assertFalse(zero.isEnabled)
        assertEquals(0f, zero.progress, 0.001f)
    }

    @Test
    fun statusColourFollowsProjectThresholds() {
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(row(300_000L, 180_000L)))
        assertEquals(HazmnyColors.Amber, envelopeStatusColor(row(155_000L, 124_000L)))
        assertEquals(HazmnyColors.RedAlert, envelopeStatusColor(row(70_000L, 70_000L)))
        assertEquals(HazmnyColors.RedAlert, envelopeStatusColor(row(70_000L, 90_000L)))
    }

    /**
     * ماجيك في ١.٨.٠: عدّل تخصيص «ظرف الفواتير» لمنصرف صفر، والكارت فضل رمادي.
     *
     * السبب إن المسار كان رمادي ثابت واللون ماكانش بيتحط خالص لما progress = 0، فالظرف
     * الأخضر كان بيبان رمادي فاضي. الاختبار ده بيثبت إن الحالة اللي بتدي اللون للرقم هي
     * نفسها اللي بتديه للشريط والكبسولة، وإن الصفر منها أخضر مش رمادي.
     */
    @Test
    fun zeroSpendIsGreenAndSilentInOneStateForTheFigureTheStripAndTheBar() {
        val fresh = row(100_500L, 0L)
        assertEquals(0f, fresh.progress, 0.001f)
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(fresh))
        assertEquals(EnvelopeStatus.color(fresh.remainingPiastres, fresh.ratio), envelopeStatusColor(fresh))
        // أخضر وساكت: مفيش كبسولة ولا شريط على الحرف، واللون بس.
        assertNull(EnvelopeStatus.warning(fresh.remainingPiastres, fresh.ratio))
    }

    @Test
    fun theSameStateColoursTheFigureTheStripAndTheBarAtEveryBand() {
        listOf(
            row(100_500L, 0L),
            row(300_000L, 180_000L),
            row(155_000L, 124_000L),
            row(100_000L, 85_000L),
            row(70_000L, 70_000L),
            row(70_000L, 90_000L)
        ).forEach { envelope ->
            assertEquals(
                "اللون لازم يبقى واحد للرقم والشريط والكبسولة عند ${envelope.progress}",
                EnvelopeStatus.color(envelope.remainingPiastres, envelope.ratio),
                envelopeStatusColor(envelope)
            )
        }
    }

    @Test
    fun totalsAddUpEveryEnvelope() {
        val state = EnvelopesUiState(
            isLoading = false,
            hasMonth = true,
            envelopes = listOf(row(300_000L, 180_000L), row(70_000L, 70_000L), row(0L, 0L))
        )
        assertEquals(370_000L, state.totalAllocatedPiastres)
        assertEquals(250_000L, state.totalSpentPiastres)
    }

    @Test
    fun theSheetReadsTheAmountHeTypes() {
        assertEquals(300_000L, EnvelopesUiState(amountText = "3,000").amountPiastres)
        assertEquals(0L, EnvelopesUiState(amountText = "").amountPiastres)
        // A name is all the sheet needs; an amount is optional, and zero means غير مفعّل.
        assertTrue(EnvelopesUiState(nameText = "مصاريف البيت").canSaveTemplate)
        assertFalse(EnvelopesUiState(nameText = "  ").canSaveTemplate)
    }
}
