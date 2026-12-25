package com.majek.hazmny.ui.addtransaction

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * «من ظرف» لازم يوريه أظرفه على طول، وكل واحد بمتبقيه — وده اللي كان بيطلع فاضي على
 * تليفونه: الزرار بيتعلم أزرق ومفيش قايمة تحته.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h1600dp-xxhdpi")
class AddTransactionEnvelopePickerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val envelopes = listOf(
        EnvelopeChoiceUi(monthEnvelopeId = 1L, name = "ظرف مصروف البيت", remainingPiastres = 300_000L),
        EnvelopeChoiceUi(monthEnvelopeId = 2L, name = "ظرف المواصلات", remainingPiastres = 80_000L),
        EnvelopeChoiceUi(monthEnvelopeId = 3L, name = "ظرف الطوارئ", remainingPiastres = 40_000L)
    )

    private fun state(selected: Long? = null, list: List<EnvelopeChoiceUi> = envelopes) =
        AddTransactionUiState(
            isLoading = false,
            hasMonth = true,
            envelopes = list,
            target = AddTarget.Envelope,
            selectedEnvelopeId = selected,
            amountText = "150",
            descriptionText = "بقالة"
        )

    @Test
    fun theEnvelopeListIsRightThereUnderTheButton() {
        var picked: Long? = null
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                AddTransactionSheetContent(
                    state = state(),
                    onAmountChange = {},
                    onDescriptionChange = {},
                    onTargetChange = {},
                    onEnvelopeSelect = { picked = it },
                    onPaymentMethodSelect = {},
                    onSave = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("مصروف البيت").assertIsDisplayed()
        composeRule.onNodeWithText("المواصلات").assertIsDisplayed()
        composeRule.onNodeWithText("الطوارئ").assertIsDisplayed()
        composeRule.onNodeWithText("مصروف البيت").performClick()
        assertEquals(1L, picked)
    }

    @Test
    fun anEmptyMonthSaysSoInsteadOfAnEmptyGap() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                AddTransactionSheetContent(
                    state = state(list = emptyList()),
                    onAmountChange = {},
                    onDescriptionChange = {},
                    onTargetChange = {},
                    onEnvelopeSelect = {},
                    onPaymentMethodSelect = {},
                    onSave = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("add-no-envelopes").assertIsDisplayed()
    }

    @Test
    fun savingNeedsAnAmountAndAnEnvelope() {
        assertEquals(false, state(selected = null).canSave)
        assertEquals(true, state(selected = 1L).canSave)
        assertEquals(false, state(selected = 1L).copy(amountText = "").canSave)
        assertEquals(true, state(selected = 1L).copy(target = AddTarget.Extra).canSave)
        assertEquals(false, state(selected = null).copy(target = AddTarget.Extra).copy(descriptionText = "").canSave)
    }
}
