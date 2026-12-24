package com.majek.hazmny.ui.envelopes

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.model.EnvelopeRow
import com.majek.hazmny.ui.style.EnvelopeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * ماجيك في ١.٨.٠ (الملاحظة ٩): عدّل تخصيص ظرف من شيت التعديل، والكارت ما اتغيّرش.
 *
 * الاختبار ده بيمشي على نفس الطريق اللي بيمشيه هو: الشيت مفتوح، بيكتب مبلغ جديد، بيدوس
 * «حفظ»، والشيت بيتقفل والكارت اللي على نفس الشاشة لازم يعيد رسم نفسه بالحالة الجديدة.
 *
 * التلاتة اللي بيتأكدوا مع بعض:
 *  - الظرف المتخطي: قبل التعديل عليه كبسولة «تخطى المسموح» ولون أحمر.
 *  - بعد ما رفع التخصيص: الكبسولة اختفت، واللون أخضر، والمتبقي بقى موجب — من غير تنقّل.
 *  - ظرف منصرفه صفر: أخضر وساكت من الأول، وبيفضل أخضر بعد أي تعديل.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class AllocationEditRepaintTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arabic = Locale("ar")

    private fun row(id: Long, name: String, allocated: Long, spent: Long) = EnvelopeRow(
        monthEnvelopeId = id,
        name = name,
        allocatedPiastres = allocated,
        spentPiastres = spent
    )

    /** الشيت زي ما بيفتح على ظرف موجود: اسمه ومبلغه الحاليين. */
    private fun sheetFor(envelope: EnvelopeRow, amountText: String) = EnvelopesUiState(
        isLoading = false,
        hasMonth = true,
        month = 12,
        year = 2026,
        envelopes = listOf(envelope),
        isSheetOpen = true,
        editingTemplateId = envelope.monthEnvelopeId,
        nameText = envelope.name,
        amountText = amountText
    )

    /**
     * الشيت والكارت على نفس الشاشة، والحفظ بيعمل اللي بيعمله الـViewModel: المبلغ اللي
     * اتكتب هو المخصص، والمنصرف ما بيتغيّرش، والشيت بيتقفل.
     */
    private fun renderEditFlow(
        initial: EnvelopeRow,
        typedAmount: String,
        beforeCapture: String,
        afterCapture: String
    ): EnvelopeRow {
        var envelope by mutableStateOf(initial)
        var sheet by mutableStateOf<EnvelopesUiState?>(sheetFor(initial, typedAmount))
        val overLabel = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.envelope_warning_over)
        val saveLabel = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.save)

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Column(
                    modifier = Modifier
                        .testTag("allocation-edit")
                        .padding(16.dp)
                ) {
                    Text(text = "الكارت", modifier = Modifier.testTag("card-label"))
                    EnvelopeCard(envelope = envelope, onClick = {})
                    sheet?.let { open ->
                        EnvelopeEditSheetSurface(
                            state = open,
                            onNameChange = { sheet = open.copy(nameText = it) },
                            onIconSelect = {},
                            onColorSelect = {},
                            onKindSelect = {},
                            onAmountChange = { sheet = open.copy(amountText = it) },
                            onUseItemSum = {},
                            onSave = {
                                envelope = row(
                                    id = initial.monthEnvelopeId,
                                    name = open.nameText,
                                    allocated = open.amountPiastres,
                                    spent = initial.spentPiastres
                                )
                                sheet = null
                            },
                            onDelete = {},
                            onDismiss = { sheet = null }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(overLabel).assertExists()
        composeRule.onRoot().captureRoboImage("build/screenshots/$beforeCapture")

        composeRule.runOnIdle { sheet = sheet?.copy(amountText = typedAmount) }
        composeRule.onNodeWithText(saveLabel).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(overLabel).assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/$afterCapture")
        return envelope
    }

    @Test
    fun raisingTheAllocationInTheSheetTurnsAnOverspentCardGreen() {
        // مخصص 1,000 ومنصرف 1,000: متخطي، عليه كبسولة ولون أحمر.
        val after = renderEditFlow(
            initial = row(31, "ظرف الفواتير", allocated = 100_000L, spent = 100_000L),
            typedAmount = "2000",
            beforeCapture = "allocation-sheet-before-ar.png",
            afterCapture = "allocation-sheet-after-ar.png"
        )

        assertEquals(200_000L, after.allocatedPiastres)
        assertEquals(100_000L, after.remainingPiastres)
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(after))
        assertNull(EnvelopeStatus.warning(after.remainingPiastres, after.ratio))
    }

    @Test
    fun aZeroSpendEnvelopeIsGreenAndSilentAndStaysThatWayAfterAnEdit() {
        // منصرفه صفر: المفروض يبقى أخضر وساكت من الأول، ومفيش كبسولة تتشال.
        val fresh = row(32, "ظرف الفواتير", allocated = 100_500L, spent = 0L)
        assertEquals(0f, fresh.progress, 0.001f)
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(fresh))
        assertNull(EnvelopeStatus.warning(fresh.remainingPiastres, fresh.ratio))

        var envelope by mutableStateOf(fresh)
        var sheet by mutableStateOf<EnvelopesUiState?>(sheetFor(fresh, "1005"))
        val saveLabel = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.save)
        val overLabel = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.envelope_warning_over)

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EnvelopeCard(envelope = envelope, onClick = {})
                    sheet?.let { open ->
                        EnvelopeEditSheetSurface(
                            state = open,
                            onNameChange = { sheet = open.copy(nameText = it) },
                            onIconSelect = {},
                            onColorSelect = {},
                            onKindSelect = {},
                            onAmountChange = { sheet = open.copy(amountText = it) },
                            onUseItemSum = {},
                            onSave = {
                                envelope = row(
                                    id = fresh.monthEnvelopeId,
                                    name = open.nameText,
                                    allocated = open.amountPiastres,
                                    spent = 0L
                                )
                                sheet = null
                            },
                            onDelete = {},
                            onDismiss = { sheet = null }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(overLabel).assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/allocation-zero-spend-before-ar.png")

        composeRule.runOnIdle { sheet = sheet?.copy(amountText = "1500") }
        composeRule.onNodeWithText(saveLabel).performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(envelope))
        assertNull(EnvelopeStatus.warning(envelope.remainingPiastres, envelope.ratio))
        composeRule.onRoot().captureRoboImage("build/screenshots/allocation-zero-spend-after-ar.png")
    }
}
