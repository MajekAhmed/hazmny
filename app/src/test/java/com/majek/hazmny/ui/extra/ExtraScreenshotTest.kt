package com.majek.hazmny.ui.extra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.components.PendingUndo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** Screen 7 — المصاريف الإضافية, spending out of the month's leftover. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class ExtraScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sample = ExtraUiState(
        isLoading = false,
        hasMonth = true,
        month = 11,
        year = 2026,
        availablePiastres = 236_000L,
        rows = listOf(
            ExtraRow(1, "دكتور أسنان", 45_000L),
            ExtraRow(2, "هدية عيد ميلاد", 30_000L),
            ExtraRow(3, "قطع غيار العربية", 62_000L)
        )
    )

    @Test
    fun extraArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Extra,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    ExtraScreen(
                        state = sample,
                        locale = Locale("ar"),
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/extra-ar.png")
    }

    @Test
    fun extraSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Extra,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .background(HazmnyColors.SurfaceWhite)
                    ) {
                        ExtraSheetSurface(
                            state = sample.copy(
                                isSheetOpen = true,
                                editingExtraId = 1L,
                                descriptionText = "دكتور أسنان",
                                amountText = "450"
                            ),
                            onDismiss = {},
                            onDescriptionChange = {},
                            onAmountChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/extra-sheet-ar.png")
    }

    /** A deleted expense leaves the list and offers one word to put it back. */
    @Test
    fun extraUndo() {
        var undone = 0
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Extra,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    ExtraScreen(
                        state = sample.copy(
                            rows = sample.rows.dropLast(1),
                            undo = PendingUndo(3, R.string.undo_deleted_extra)
                        ),
                        locale = Locale("ar"),
                        onUndoDelete = { undone++ },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/extra-undo-ar.png")
        composeRule.onNodeWithTag("undo-action").performClick()
        assertEquals(1, undone)
    }
}
