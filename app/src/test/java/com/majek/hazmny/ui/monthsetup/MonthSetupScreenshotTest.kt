package com.majek.hazmny.ui.monthsetup

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Renders screen 2 off-device. The navy bar here is a test-only stand-in for
 * HazmnyScaffold, which lives on the dashboard branch until both merge.
 * Output: app/build/screenshots/month-setup-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class MonthSetupScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun monthSetupArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Scaffold(
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = { Text(stringResource(R.string.app_name)) },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                titleContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                ) { padding: PaddingValues ->
                    MonthSetupScreen(
                        state = MonthSetupPreviewState,
                        onSalaryChange = {},
                        onPaydayChange = {},
                        onPaydayStep = {},
                        onAllocationChange = { _, _ -> },
                        onCopyPrevious = {},
                        onStartMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = Locale("ar")
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/month-setup-ar.png")
    }
}
