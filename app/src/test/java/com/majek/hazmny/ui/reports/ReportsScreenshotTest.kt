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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** التقارير at a normal width and at 360dp, where three cards and two chips are tightest. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class ReportsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun reportsArabic() = capture("build/screenshots/reports-ar.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xxhdpi")
    fun reportsSmallPhoneArabic() = capture("build/screenshots/reports-360-ar.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2000dp-xxhdpi")
    fun reportsFullArabic() = capture("build/screenshots/reports-full-ar.png")

    private fun capture(path: String) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    ReportsScreen(
                        state = ReportsPreviewState,
                        onWindowChange = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }
}
