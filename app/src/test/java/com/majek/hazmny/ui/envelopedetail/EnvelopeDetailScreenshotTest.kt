package com.majek.hazmny.ui.envelopedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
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

/**
 * Renders screen 4 off-device. The bars are a test-only stand-in for
 * HazmnyNavHost, which wires the real route.
 * Output: app/build/screenshots/envelope-detail-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class EnvelopeDetailScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val itemsSample = EnvelopeDetailUiState(
        isLoading = false,
        hasEnvelope = true,
        name = "المرافق",
        month = 11,
        year = 2026,
        manualAllocatedPiastres = 120_000L,
        kind = "items",
        // His own example of what a بند is: named lines, each with a value and a
        // paid mark of its own. The total comes from these, not from the manual
        // number above.
        items = listOf(
            ItemRow(1, "بقالة الشهر", 120_000L, isPaid = true),
            ItemRow(2, "فاكهة وخضار", 80_000L, isPaid = true),
            ItemRow(3, "منظفات", 45_000L, isPaid = false),
            ItemRow(4, "غاز", 30_000L, isPaid = false)
        ),
        // Deliberately out of order: the screen must draw them newest first.
        entries = listOf(
            ExpenseRow(1, "بقالة الأسبوع", 45_000L, LocalDate.of(2026, 11, 7)),
            ExpenseRow(2, "فاكهة وخضار", 32_000L, LocalDate.of(2026, 11, 7)),
            ExpenseRow(3, "منظفات", 18_000L, LocalDate.of(2026, 11, 12))
        )
    )

    /**
     * مصروف البيت as he described it now: a variable envelope, so no بنود at all - just the
     * money, and the spends he enters one at a time. The screen must not draw an empty بنود
     * section or an add-بند button for it.
     */
    private val variableSample = EnvelopeDetailUiState(
        isLoading = false,
        hasEnvelope = true,
        name = "مصروف البيت",
        month = 11,
        year = 2026,
        manualAllocatedPiastres = 300_000L,
        kind = "variable",
        items = emptyList(),
        entries = listOf(
            ExpenseRow(1, "بقالة الأسبوع", 45_000L, LocalDate.of(2026, 11, 7)),
            ExpenseRow(2, "فاكهة وخضار", 32_000L, LocalDate.of(2026, 11, 12)),
            ExpenseRow(3, "منظفات", 18_000L, LocalDate.of(2026, 11, 18))
        )
    )

    @Test
    fun envelopeDetailEmpty() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome(title = itemsSample.name) { padding ->
                    EnvelopeDetailScreen(
                        state = itemsSample.copy(entries = emptyList()),
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot()
            .captureRoboImage("build/screenshots/envelope-detail-empty-ar.png")
    }

    @Test
    fun envelopeDetailArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome(title = variableSample.name) { padding ->
                    EnvelopeDetailScreen(
                        state = variableSample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/envelope-detail-ar.png")
    }
    /** The other shape: an envelope with بنود, like المرافق and الأقساط. */
    @Test
    fun envelopeDetailItems() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome(title = itemsSample.name) { padding ->
                    EnvelopeDetailScreen(
                        state = itemsSample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot()
            .captureRoboImage("build/screenshots/envelope-detail-items-ar.png")
    }

    @Test
    fun envelopeDetailScrolledToEnd() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome(title = itemsSample.name) { padding ->
                    EnvelopeDetailScreen(
                        state = itemsSample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("envelope-detail-list").performScrollToIndex(9)
        composeRule.onRoot()
            .captureRoboImage("build/screenshots/envelope-detail-end-ar.png")
    }

    @Test
    fun envelopeDetailItemSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome(title = itemsSample.name) { padding ->
                    Box(modifier = Modifier.padding(padding).fillMaxSize().background(HazmnyColors.SurfaceWhite)) {
                        ItemSheetSurface(
                            state = itemsSample.copy(
                                isItemSheetOpen = true,
                                editingItemId = 3L,
                                itemNameText = "منظفات",
                                itemAmountText = "450"
                            ),
                            onDismiss = {},
                            onNameChange = {},
                            onAmountChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/envelope-item-sheet-ar.png")
    }
}

/**
 * The stills run inside the app's real shell, not a stand-in: the same bar and the same
 * gooey bottom bar he sees, so a still cannot show a title the app itself would not.
 */
@Composable
private fun HazmnyChrome(
    title: String? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    HazmnyScaffold(
        currentRoute = Routes.EnvelopeDetailRoute,
        onNavigate = {},
        bottomInset = 24.dp,
        titleOverride = title,
        content = content
    )
}
