package com.majek.hazmny.ui.reports

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * التقارير بتتبني تاني كل ما الأرقام تتغيّر (نافذة ٣ ولا ٦، أو شهر بقى فيه مصروف).
 * الفاضي واللي فيه بيانات لازم يتنقلوا لبعض من غير ما الـ composition يقع.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class ReportsRecompositionTest {

    @get:Rule
    val rule = createComposeRule()

    private fun empty() = ReportsUiState(
        isLoading = false,
        hasMonth = true,
        windowMonths = 6,
        series = emptyList(),
        byEnvelope = emptyList()
    )

    private fun withData() = ReportsUiState(
        isLoading = false,
        hasMonth = true,
        windowMonths = 6,
        series = listOf(MonthlySpendUi(2026, 12, 120_000L), MonthlySpendUi(2027, 1, 40_000L)),
        byEnvelope = listOf(WindowSpendUi("ظرف البيت", 120_000L))
    )

    @Test
    fun goingFromDataToNothingDoesNotCrashTheComposition() {
        var state by mutableStateOf(withData())
        rule.setContent { HazmnyTheme { ReportsScreen(state = state, onWindowChange = {}) } }
        rule.waitForIdle()
        state = empty()
        rule.waitForIdle()
    }

    @Test
    fun goingFromNothingToDataDoesNotCrashTheComposition() {
        var state by mutableStateOf(empty())
        rule.setContent { HazmnyTheme { ReportsScreen(state = state, onWindowChange = {}) } }
        rule.waitForIdle()
        state = withData()
        rule.waitForIdle()
    }

    @Test
    fun anEmptyReportsScreenDrawsItself() {
        rule.setContent { HazmnyTheme { ReportsScreen(state = empty(), onWindowChange = {}) } }
        rule.waitForIdle()
    }
}
