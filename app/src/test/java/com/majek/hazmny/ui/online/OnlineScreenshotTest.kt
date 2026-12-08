package com.majek.hazmny.ui.online

import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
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
import com.majek.hazmny.theme.HazmnyColors
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText

/** Screen 5 — الأون لاين, with paid and unpaid rows in the same month. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class OnlineScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sample = OnlineUiState(
        isLoading = false,
        hasMonth = true,
        month = 11,
        year = 2026,
        rows = listOf(
            OnlineRow(1, 1, "اشتراك الإنترنت", 20_000L, "اتصالات", "حساب بنكي", true),
            OnlineRow(2, 2, "باقة الموبايل", 15_000L, "اتصالات", "حساب بنكي", true),
            OnlineRow(3, 3, "قسط الأجهزة", 40_000L, "مشتريات منزلية", "كارت المشتريات", false),
            OnlineRow(4, 4, "تأمين طبي", 25_000L, "تأمين", "حساب بنكي", true),
            OnlineRow(5, 5, "اشتراك تطبيقات", 6_000L, "اشتراكات", "كارت المشتريات", false),
            OnlineRow(6, 6, "غاز", 10_000L, "مرافق", "نقدي", true),
            OnlineRow(7, 7, "كهرباء", 18_000L, "مرافق", "حساب بنكي", false),
            OnlineRow(8, 8, "صدقة شهرية", 10_000L, "صدقة", "حساب بنكي", true),
            OnlineRow(9, 9, "صيانة السيارة", 12_000L, "صيانة", "نقدي", false)
        )
    )

    @Test
    fun onlineArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Online,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    OnlineScreen(
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/online-ar.png")
    }

    @Test
    fun onlineScrolledToEnd() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Online,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    OnlineScreen(
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("online-list").performScrollToIndex(10)
        composeRule.onRoot().captureRoboImage("build/screenshots/online-end-ar.png")
    }

    @Test
    fun onlineObligationSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Online,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .background(HazmnyColors.SurfaceWhite)
                    ) {
                        ObligationSheetSurface(
                            state = sample.copy(
                                isSheetOpen = true,
                                editingObligationId = 3L,
                                nameText = "قسط الأجهزة",
                                amountText = "400",
                                categoryText = "مشتريات منزلية",
                                toolText = "كارت المشتريات"
                            ),
                            onDismiss = {},
                            onNameChange = {},
                            onAmountChange = {},
                            onCategoryChange = {},
                            onToolChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/online-sheet-ar.png")
    }

    @Test
    fun onlineSheetEmptyPickers() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Online,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .background(HazmnyColors.SurfaceWhite)
                    ) {
                        ObligationSheetSurface(
                            state = sample.copy(
                                isSheetOpen = true,
                                editingObligationId = null,
                                nameText = "",
                                amountText = "",
                                categoryText = "",
                                toolText = ""
                            ),
                            onDismiss = {},
                            onNameChange = {},
                            onAmountChange = {},
                            onCategoryChange = {},
                            onToolChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/online-sheet-empty-ar.png")
    }

    @Test
    fun onlineSheetReminderOn() {
        // A moment picked by hand: 20 December 2026 at nine in the evening, Cairo time.
        val moment = java.time.LocalDateTime.of(2026, 12, 20, 21, 0)
            .atZone(java.time.ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Online,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .background(HazmnyColors.SurfaceWhite)
                    ) {
                        ObligationSheetSurface(
                            state = sample.copy(
                                isSheetOpen = true,
                                editingObligationId = 3L,
                                nameText = "اشتراك الإنترنت",
                                amountText = "200",
                                categoryText = "اتصالات",
                                toolText = "كارت المشتريات",
                                reminderOn = true,
                                reminderAtMillis = moment
                            ),
                            onDismiss = {},
                            onNameChange = {},
                            onAmountChange = {},
                            onCategoryChange = {},
                            onToolChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/online-sheet-reminder-ar.png")
    }

    @Test
    fun onlinePickerOpensItsList() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ObligationSheetSurface(
                        state = sample.copy(
                            isSheetOpen = true,
                            editingObligationId = null,
                            nameText = "اشتراك الإنترنت",
                            amountText = "200",
                            categoryText = "",
                            toolText = ""
                        ),
                        onDismiss = {},
                        onNameChange = {},
                        onAmountChange = {},
                        onCategoryChange = {},
                        onToolChange = {},
                        onSave = {},
                        onDelete = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("obligation-category").performClick()
        composeRule.onNodeWithText("اتصالات").assertExists()
        composeRule.onNodeWithText("مرافق").assertExists()
    }
}
