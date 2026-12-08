package com.majek.hazmny.ui.dashboard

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

/** The dashboard's failure state has to say what failed, not just that something did. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class DashboardErrorScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theErrorStateCarriesTheReason() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Dashboard,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    DashboardScreen(
                        state = DashboardUiState(
                            isLoading = false,
                            hasError = true,
                            errorDetail = """
                                النوع: android.database.sqlite.SQLiteException
                                الرسالة: no such column: is_active (code 1 SQLITE_ERROR)
                                الجهاز: samsung SM-A536B — أندرويد 14 (API 34)

                                android.database.sqlite.SQLiteException: no such column: is_active (code 1 SQLITE_ERROR)
                                    at android.database.sqlite.SQLiteConnection.nativePrepareStatement(Native Method)
                                    at com.majek.hazmny.data.database.dao.OnlineObligationDao_Impl.getAll(OnlineObligationDao_Impl.java:88)
                            """.trimIndent()
                        ),
                        locale = Locale("ar"),
                        onRetry = {},
                        onAddMonth = {},
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-error-ar.png")
    }
}
