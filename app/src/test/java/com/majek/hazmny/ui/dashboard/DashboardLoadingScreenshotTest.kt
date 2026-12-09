package com.majek.hazmny.ui.dashboard

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The wait before the first figures: the logo and the dots on the same navy the splash hands
 * over, so the wait reads as the app starting, not as an empty page with a spinner on it.
 *
 * The loader is pinned to one phase for the still; the app turns it on its own frame clock.
 * Output: app/build/screenshots/dashboard-loading-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class DashboardLoadingScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dashboardLoadingArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                LoadingState(animated = false)
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-loading-ar.png")
    }
}
