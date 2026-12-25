package com.majek.hazmny.ui.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale

/** كارت تذكير أول الشهر: مستحق الشهر ده من الإجمالي، وضغطة واحدة تفتح الصفحة. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
class MonthObligationsReminderTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theReminderShowsWhatIsLeftAndOpensTheMonthPage() {
        var opened = 0
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                DashboardScreen(
                    state = DashboardPreviewState,
                    onEnvelopeClick = {},
                    onSeeAllEnvelopes = {},
                    onAddMonth = {},
                    onRetry = {},
                    locale = Locale("ar", "EG"),
                    onOpenMonthObligations = { opened++ }
                )
            }
        }
        composeRule.onNodeWithTag("dashboard-list")
            .performScrollToNode(hasTestTag("month-obligations-reminder"))
        composeRule.onNodeWithTag("month-obligations-reminder").assertExists()
        composeRule.onNodeWithText("تذكير التزامات الشهر", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("month-obligations-reminder-due", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("month-obligations-reminder").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun noReminderWhenEverythingIsPaid() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                DashboardScreen(
                    state = DashboardPreviewState.copy(obligationsReminderVisible = false),
                    onEnvelopeClick = {},
                    onSeeAllEnvelopes = {},
                    onAddMonth = {},
                    onRetry = {},
                    locale = Locale("ar", "EG")
                )
            }
        }
        composeRule.onNodeWithTag("month-obligations-reminder").assertDoesNotExist()
    }
}
