package com.majek.hazmny.ui.reports

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** تقرير السنة: what each envelope took over 2026, with the year total above it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class YearReportScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sample = YearReportUiState(
        isLoading = false,
        hasMonth = true,
        year = 2026,
        monthsCounted = 11,
        rows = listOf(
            YearEnvelopeRow("سكن", 2_400_000L),
            YearEnvelopeRow("أكل وشرب", 1_860_000L),
            YearEnvelopeRow("مواصلات", 720_000L),
            YearEnvelopeRow("صحة", 480_000L),
            YearEnvelopeRow("تعليم", 240_000L)
        )
    )

    @Test
    fun yearReportArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.YearReport,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    YearReportScreen(
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/year-report-ar.png")
    }

    @Test
    fun theYearTotalIsTheSumOfItsRows() {
        assertEquals(5_700_000L, sample.totalPiastres)
        assertEquals("سكن", sample.biggest?.name)
        // 57,000 over eleven months, in whole pounds.
        assertEquals(518_100L, sample.monthlyAveragePiastres)
        assertEquals(1f, sample.share(YearEnvelopeRow("سكن", 5_700_000L)))
    }
}
