package com.majek.hazmny.ui.importer

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The first thing he sees when he opens the import: where the file comes from, and one button. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class LegacyImportPickScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun importPickArabic() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize().background(HazmnyColors.AppBackground)
                ) {
                    Message(
                    title = context.getString(R.string.legacy_import_pick),
                    body = context.getString(R.string.legacy_import_pick_hint),
                    onClick = {},
                    action = context.getString(R.string.legacy_import_pick_action)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/import-pick-ar.png")
    }
}
