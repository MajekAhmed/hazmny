package com.majek.hazmny.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.isRoot

/** الإعدادات: the language, the envelopes, the way into the online bills and closing the month. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class SettingsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sample = SettingsUiState(
        isLoading = false,
        envelopes = listOf(
            SettingsEnvelopeRow(1, "مصروف البيت", true),
            SettingsEnvelopeRow(2, "التعليم", true),
            SettingsEnvelopeRow(3, "المواصلات", true),
            SettingsEnvelopeRow(4, "المرافق", true),
            SettingsEnvelopeRow(5, "الطوارئ", true),
            SettingsEnvelopeRow(6, "الخروج", true),
            SettingsEnvelopeRow(7, "العمارة", true),
            SettingsEnvelopeRow(8, "مصاريف شخصية", false)
        ),
        hasMonth = true,
        month = 11,
        year = 2026,
        isMonthClosed = false
    )

    @Test
    fun settingsArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/settings-ar.png")
        // The backup rows sit below the fold.
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(15)
        composeRule.onRoot().captureRoboImage("build/screenshots/settings-profile-ar.png")
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(17)
        composeRule.onRoot().captureRoboImage("build/screenshots/settings-backup-ar.png")
    }

    @Test
    fun envelopeSheetArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .background(HazmnyColors.SurfaceWhite)
                    ) {
                        EnvelopeSheetSurface(
                            state = sample.copy(
                                isSheetOpen = true,
                                editingEnvelopeId = 8L,
                                nameText = "مصاريف شخصية",
                                activeText = false
                            ),
                            onDismiss = {},
                            onNameChange = {},
                            onActiveChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/settings-envelope-sheet-ar.png")
    }

    @Test
    fun closeMonthConfirmation() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample.copy(isCloseConfirmOpen = true),
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        captureScreenRoboImage("build/screenshots/settings-close-confirm-ar.png")
    }

    /**
     * The confirmation on its own: no dialog window, no scrim, so the card's real
     * colour, its corners and its shadow are what the still shows.
     */
    @Test
    fun closeMonthCardOnItsOwn() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CloseMonthConfirmCard(onDismiss = {}, onConfirm = {})
                }
            }
        }
        composeRule.onRoot()
            .captureRoboImage("build/screenshots/settings-close-confirm-card-ar.png")
    }

    /** Tapping the row asks; it does not close the month. */
    @Test
    fun closeMonthRowOnlyAsks() {
        var asked = 0
        var closed = 0
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample,
                        locale = Locale("ar"),
                        onAskCloseMonth = { asked++ },
                        onCloseMonth = { closed++ },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        // The month section sits at the bottom of the list.
        composeRule.onNodeWithTag("settings-list").performScrollToNode(hasText("إغلاق الشهر"))
        composeRule.onNodeWithText("إغلاق الشهر").performClick()
        assertEquals(1, asked)
        assertEquals(0, closed)
    }

    /** إلغاء backs out without closing the month. */
    @Test
    fun closeMonthCancelDoesNotClose() {
        var closed = 0
        var dismissed = 0
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample.copy(isCloseConfirmOpen = true),
                        locale = Locale("ar"),
                        onDismissCloseConfirm = { dismissed++ },
                        onCloseMonth = { closed++ },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("close-month-cancel").performClick()
        assertEquals(1, dismissed)
        assertEquals(0, closed)
    }

    /** Only the red button in the confirmation closes it. */
    @Test
    fun closeMonthConfirmCloses() {
        var closed = 0
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample.copy(isCloseConfirmOpen = true),
                        locale = Locale("ar"),
                        onCloseMonth = { closed++ },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("close-month-confirm").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun settingsScrolledToTheMonth() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(19)
        composeRule.onRoot().captureRoboImage("build/screenshots/settings-end-ar.png")
    }
    @Test
    fun settingsNotificationsSwitch() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample,
                        locale = Locale("ar"),
                        notificationsEnabled = true,
                        onNotificationsChange = {},
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(17)
        composeRule.onRoot().captureRoboImage("build/screenshots/settings-notifications-ar.png")
    }

    /** استرجاع asks first, because it replaces what he has now. */
    @Test
    fun restoreConfirmArabic() {
        composeRule.setContent {
            var show by remember { mutableStateOf(false) }
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Settings,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    SettingsScreen(
                        language = "ar",
                        onLanguageChange = {},
                        state = sample,
                        locale = Locale("ar"),
                        onImportBackup = { show = true },
                        modifier = Modifier.padding(padding)
                    )
                }
                if (show) {
                    RestoreConfirmDialog(onDismiss = { show = false }, onConfirm = { show = false })
                }
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasText("استرجاع من نسخة احتياطية"))
        composeRule.onNodeWithText("استرجاع من نسخة احتياطية").performClick()
        // The dialog lives in its own window: capture that root on its own, no scrim.
        composeRule.onAllNodes(isRoot())[1]
            .captureRoboImage("build/screenshots/settings-restore-confirm-card-ar.png")
    }
}
