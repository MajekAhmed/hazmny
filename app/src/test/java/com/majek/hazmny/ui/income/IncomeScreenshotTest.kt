package com.majek.hazmny.ui.income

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

/** مصادر الدخل at a normal width and at 360dp. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class IncomeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun incomeArabic() = capture("build/screenshots/income-ar.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xxhdpi")
    fun incomeSmallPhoneArabic() = capture("build/screenshots/income-360-ar.png")

    private fun capture(path: String) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.Income, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    IncomeScreen(
                        state = IncomePreviewState,
                        locale = Locale("ar"),
                        onAdd = {},
                        onEdit = {},
                        onRemove = {},
                        onDismissSheet = {},
                        onNameChange = {},
                        onAmountChange = {},
                        onSave = {},
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }
}
