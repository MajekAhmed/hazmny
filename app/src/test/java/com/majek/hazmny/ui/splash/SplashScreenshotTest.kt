package com.majek.hazmny.ui.splash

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
 * The splash as it looks on a real launch, with the dots loader pinned at one
 * phase of its real ramp. Output: app/build/screenshots/splash-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class SplashScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun splashArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnySplashScreen(animated = false, staticPhase = 0)
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/splash-ar.png")
    }
}
