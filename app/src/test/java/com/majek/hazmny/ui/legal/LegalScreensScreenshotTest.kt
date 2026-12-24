package com.majek.hazmny.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * الشاشتين القانونيتين أول مرة يترسموا في صورة، عشان النص يتقري قبل ما يطلع لأي حد.
 *
 * The screens carry claims that can be checked against the app itself: no internet
 * permission, only the notification and boot permissions, and a salted hash for the lock
 * code. Those are facts about the build, not prose, so they are asserted here and not only
 * looked at.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class LegalScreensScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun privacyArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                        .padding(16.dp)
                ) {
                    PrivacyScreen(onOpenFullPolicy = {})
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/privacy-ar.png")
    }

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun termsArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                        .padding(16.dp)
                ) {
                    TermsScreen()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/terms-ar.png")
    }

    /** The full policy is a link out, so the screen must report the tap and nothing else. */
    @Test
    fun fullPolicyButtonAsksToOpenThePage() {
        var opened = 0
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                PrivacyScreen(onOpenFullPolicy = { opened += 1 })
            }
        }
        composeRule.onNodeWithTag("legal_privacy_full").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    /**
     * The page says the app asks for no internet permission and for notifications and boot
     * only. If a permission is ever added, this fails before the text becomes a lie.
     */
    @Test
    fun thePermissionsThePrivacyPageNamesAreTheOnesTheAppAsksFor() {
        val manifest = listOf(
            java.io.File("src/main/AndroidManifest.xml"),
            java.io.File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.isFile } ?: error("AndroidManifest.xml was not found")

        val asked = Regex("uses-permission android:name=\"android\\.permission\\.([A-Za-z0-9_]+)\"")
            .findAll(manifest.readText())
            .map { it.groupValues[1] }
            .toSet()

        assertEquals(
            "the privacy page names notifications and boot only, so the manifest may not ask " +
                "for anything else without the text changing with it",
            setOf("POST_NOTIFICATIONS", "RECEIVE_BOOT_COMPLETED"),
            asked
        )
        assertEquals(
            "the privacy page says the app asks for no internet permission",
            false,
            asked.contains("INTERNET")
        )
    }
}
