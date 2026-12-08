package com.majek.hazmny.ui.transactions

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

/** المعاملات at a normal phone width and at 360dp, where labels are tightest. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class TransactionsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun transactionsArabic() = capture("build/screenshots/transactions-ar.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xxhdpi")
    fun transactionsSmallPhoneArabic() = capture("build/screenshots/transactions-360-ar.png")

    /** البحث: a word he typed, and the rows it leaves. */
    @Test
    fun transactionsSearchArabic() {
        val needle = TransactionsPreviewState.rows.first().description.split(" ").first()
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.History, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    TransactionsScreen(
                        state = TransactionsPreviewState.copy(query = needle),
                        onFilterChange = {},
                        onOpenMonths = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/transactions-search-ar.png")
    }

    private fun capture(path: String) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(currentRoute = Routes.History, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    TransactionsScreen(
                        state = TransactionsPreviewState,
                        onFilterChange = {},
                        onOpenMonths = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }
}
