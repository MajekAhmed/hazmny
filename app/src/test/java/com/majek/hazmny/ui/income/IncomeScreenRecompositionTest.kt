package com.majek.hazmny.ui.income

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.theme.HazmnyTheme
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The crash he hit on مصادر الدخل: the screen composes while the month is still loading,
 * then the data arrives and the screen recomposes into its loaded shape.
 *
 * The screen used to answer the loading and no-month cases with an early `return`. A
 * composable that returns before its content leaves Compose's group stack unbalanced, and
 * the recomposition that follows dies in the runtime — on his phone that was
 * `IndexOutOfBoundsException: Index -1 out of bounds for length 0` at `ComposerImpl.endRoot`.
 * This test walks loading → loaded → loading, which is the shape that used to break.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class IncomeScreenRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingThenLoadedThenLoadingKeepsCompositionBalanced() {
        var state by mutableStateOf(IncomeUiState(isLoading = true))

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                IncomeScreen(
                    state = state,
                    locale = Locale("ar"),
                    onAdd = {},
                    onEdit = {},
                    onRemove = {},
                    onDismissSheet = {},
                    onNameChange = {},
                    onAmountChange = {},
                    onSave = {}
                )
            }
        }
        composeRule.waitForIdle()

        // The month arrives: this is the recomposition that used to crash the app.
        state = IncomePreviewState
        composeRule.waitForIdle()
        composeRule.onRoot().assertExists()

        // And back to loading, so both directions of the old early return are walked.
        state = IncomeUiState(isLoading = true)
        composeRule.waitForIdle()
        composeRule.onRoot().assertExists()

        // A month that has no envelopes yet: the other early return.
        state = IncomeUiState(isLoading = false, hasMonth = false)
        composeRule.waitForIdle()
        composeRule.onRoot().assertExists()

        assertTrue(true)
    }
}
