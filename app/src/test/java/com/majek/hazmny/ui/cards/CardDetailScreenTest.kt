package com.majek.hazmny.ui.cards

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.data.obligations.MonthObligations
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** تفاصيل الكارت زي الديزين: اللي عليه، مستحق الشهر ده، السقف، والالتزامات تحته. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h1800dp-xxhdpi")
class CardDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)

    private val installment = MonthObligations.Row(
        obligationId = 1L,
        name = "قسط الأجهزة",
        duePiastres = 40_000L,
        isPaid = false,
        source = MonthObligations.Source.Card(MonthObligations.CARD),
        totalPiastres = 160_000L,
        paidPiastres = 80_000L,
        remainingPiastres = 80_000L,
        remainingCount = 2,
        startsOn = LocalDate.of(2026, 10, 25),
        endsOn = LocalDate.of(2027, 1, 25)
    )

    private val apps = MonthObligations.Row(
        obligationId = 2L,
        name = "اشتراك تطبيقات",
        duePiastres = 6_000L,
        isPaid = false,
        source = MonthObligations.Source.Card(MonthObligations.CARD),
        totalPiastres = null,
        paidPiastres = 0L,
        remainingPiastres = 6_000L,
        remainingCount = null,
        startsOn = LocalDate.of(2026, 9, 25),
        endsOn = null
    )

    private val state = CardDetailUiState(
        cardName = "كارت المشتريات",
        balancePiastres = 86_000L,
        dueThisMonthPiastres = 46_000L,
        limitPiastres = 1_000_000L,
        obligations = listOf(installment, apps)
    )

    @Test
    fun theCardShowsWhatIsOnItAndWhatIsDueThisMonth() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier
                        .fillMaxSize()
                        .testTag("shot-root")
                ) { CardDetailScreen(state, today = today) }
            }
        }

        composeRule.onNodeWithTag("card-detail-title").assertIsDisplayed()
        composeRule.onNodeWithTag("card-detail-balance-value").assertIsDisplayed()
        composeRule.onNodeWithText("860").assertIsDisplayed()
        composeRule.onNodeWithText("منهم مستحق الشهر ده 460 ج.م").assertIsDisplayed()
        composeRule.onNodeWithText("السقف 10,000 ج.م").assertIsDisplayed()
        composeRule.onNodeWithText("متبقي 9,140 ج.م").assertIsDisplayed()
        composeRule.onNodeWithText("2 التزامات").assertIsDisplayed()
        composeRule.onNodeWithTag("obligation-card-1").assertIsDisplayed()
        composeRule.onNodeWithTag("obligation-card-2").assertExists()
        // السطر تحت الأزرار: موجود في الشاشة، ومش شرط يبان في نفس الكادر.
        composeRule.onNodeWithText("السداد ينقص اللي عليه ومش بيتحسب مصروف جديد").assertExists()

        composeRule.onNodeWithTag("shot-root").captureRoboImage("build/screenshots/card-detail.png")
    }
}
