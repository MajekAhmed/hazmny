package com.majek.hazmny.ui.installments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

/** Screen 6 — كارت المشتريات, with installments at different points of their run. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class InstallmentsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    // The same fixture feeds both stills, and every number is derived from the dates
    // the way the screen derives it, so the list and the sheet cannot disagree.
    private val today = LocalDate.of(2026, 12, 7)

    private fun row(id: Long, name: String, amount: Long, start: LocalDate, months: Int) =
        InstallmentMath.rowFor(
            id = id,
            name = name,
            monthlyPiastres = amount,
            start = start,
            end = InstallmentMath.endFor(start, months),
            today = today
        )

    private val deviceRow = row(1, "قسط الأجهزة", 40_000L, LocalDate.of(2026, 1, 1), 12)

    private val sample = InstallmentsUiState(
        isLoading = false,
        rows = listOf(
            deviceRow,
            row(2, "قسط فوري كاوتش", 33_600L, LocalDate.of(2026, 11, 1), 18),
            row(3, "قسط المراوح العربي", 15_500L, LocalDate.of(2026, 12, 1), 6)
        )
    )

    @Test
    fun installmentsArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Installments,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    InstallmentsScreen(
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/installments-ar.png")
    }

    @Test
    fun installmentsEmpty() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Installments,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    InstallmentsScreen(
                        state = InstallmentsUiState(isLoading = false),
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/installments-empty-ar.png")
    }

    @Test
    fun installmentsSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Installments,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .background(HazmnyColors.SurfaceWhite)
                    ) {
                        InstallmentSheetSurface(
                            locale = Locale("ar"),
                            state = sample.copy(
                                isSheetOpen = true,
                                editingInstallmentId = 1L,
                                nameText = deviceRow.name,
                                amountText = (deviceRow.monthlyPiastres / 100).toString(),
                                monthsText = deviceRow.totalMonths.toString(),
                                startYear = 2026,
                                startMonth = 1
                            ),
                            onDismiss = {},
                            onNameChange = {},
                            onAmountChange = {},
                            onMonthsChange = {},
                            onStartMonthChange = { _, _ -> },
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/installments-sheet-ar.png")
    }
}
