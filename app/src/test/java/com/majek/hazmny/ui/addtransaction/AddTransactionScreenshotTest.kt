package com.majek.hazmny.ui.addtransaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/** The add sheet at a normal width and at 360dp, where the envelope pills are tightest. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class AddTransactionScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun addSheetArabic() = capture("build/screenshots/add-sheet-ar.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xxhdpi")
    fun addSheetSmallPhoneArabic() = capture("build/screenshots/add-sheet-360-ar.png")

    private fun capture(path: String) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    AddTransactionSheetContent(
                        state = AddTransactionPreviewState,
                        onAmountChange = {},
                        onDescriptionChange = {},
                        onTargetChange = {},
                        onEnvelopeSelect = {},
                        onPaymentMethodSelect = {},
                        onSave = {},
                        onDismiss = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }
}
