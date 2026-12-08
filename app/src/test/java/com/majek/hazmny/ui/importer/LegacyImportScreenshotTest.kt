package com.majek.hazmny.ui.importer

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.data.repository.LegacyImportPreview
import com.majek.hazmny.data.repository.LegacyMonthPreview
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The dry run as he would see it: one new month, one month he has that changes, one closed. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class LegacyImportScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun importDryRunArabic() = capture("build/screenshots/import-dry-run-ar.png")

    private fun capture(path: String) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                LegacyImportContent(preview = preview(), onConfirm = {}, onCancel = {})
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    private fun preview() = LegacyImportPreview(
        months = listOf(
            LegacyMonthPreview(
                year = 2026,
                month = 12,
                exists = false,
                isClosed = false,
                rowsToAdd = 41,
                rowsAlreadyImported = 0,
                addedPiastres = 850_000L,
                existingSpendPiastres = 0L
            ),
            LegacyMonthPreview(
                year = 2026,
                month = 11,
                exists = true,
                isClosed = false,
                rowsToAdd = 27,
                rowsAlreadyImported = 0,
                addedPiastres = 270_000L,
                existingSpendPiastres = 320_000L
            ),
            LegacyMonthPreview(
                year = 2026,
                month = 10,
                exists = true,
                isClosed = true,
                rowsToAdd = 12,
                rowsAlreadyImported = 0,
                addedPiastres = 120_000L,
                existingSpendPiastres = 410_000L
            )
        ),
        rowsUnreadable = 2,
        demoRows = 3
    )
}
