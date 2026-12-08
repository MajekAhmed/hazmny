package com.majek.hazmny.ui.dashboard

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Renders the dashboard off-device (Robolectric + Roborazzi) so the screen can
 * be checked against the approved design without an emulator.
 * Output: app/build/screenshots/dashboard-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class DashboardScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dashboardArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    DashboardScreen(
                        state = DashboardPreviewState,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-ar.png")
    }
    /**
     * The whole dashboard in one picture: a tall viewport so nothing is cut off at the
     * bottom, which is what he needs to see the screen as a screen rather than as pieces.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun dashboardFullArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    DashboardScreen(
                        state = DashboardPreviewState,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-full-ar.png")
    }

    /**
     * A 360dp wide phone: the narrowest width the app is expected to run on, so a line
     * that fits at 411dp cannot quietly wrap here.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xxhdpi")
    fun dashboardSmallPhoneArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    DashboardScreen(
                        state = DashboardPreviewState,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-small-ar.png")
    }
    /**
     * The same 360dp phone, tall enough to hold the whole screen. On a real 800dp phone
     * the ring's centre sits below the fold, so the narrow still cannot show the label
     * under the number; this one can.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h1500dp-xxhdpi")
    fun dashboardSmallPhoneTallArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    DashboardScreen(
                        state = DashboardPreviewState,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-small-tall-ar.png")
    }

    /** The ring on its six-month window, which is what the period control changes. */
    @Test
    fun dashboardSixMonthsArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    DashboardScreen(
                        state = DashboardPreviewStateSixMonths,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-six-months-ar.png")
    }
}
