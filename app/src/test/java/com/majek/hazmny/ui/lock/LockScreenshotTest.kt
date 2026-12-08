package com.majek.hazmny.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** قفل التطبيق: the lock screen he meets on opening, and the screen where he sets it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class LockScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lockScreenArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                LockScreen(
                    pin = "12",
                    hasError = false,
                    onDigit = {},
                    onBackspace = {},
                    onDeviceLock = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/lock-screen-ar.png")
    }

    @Test
    fun lockScreenWrongPin() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                LockScreen(
                    pin = "",
                    hasError = true,
                    onDigit = {},
                    onBackspace = {},
                    onDeviceLock = null
                )
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/lock-screen-wrong-ar.png")
    }

    @Test
    fun lockSetupArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                ) {
                    AppLockScreen(onBack = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/app-lock-setup-ar.png")
    }
}
