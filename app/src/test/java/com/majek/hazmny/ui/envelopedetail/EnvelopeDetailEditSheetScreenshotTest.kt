package com.majek.hazmny.ui.envelopedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.envelopes.EnvelopeEditSheetSurface
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renaming from inside one envelope. The sheet is the same one الأظرف edits with, drawn here
 * from the detail screen's own state, so the still shows what he gets after tapping تعديل on
 * تفاصيل الظرف: name, icon, colour, kind and delete, all in place.
 *
 * Output: app/build/screenshots/envelope-detail-edit-sheet-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class EnvelopeDetailEditSheetScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val detail = EnvelopeDetailUiState(
        isLoading = false,
        hasEnvelope = true,
        name = "ظرف مصروف البيت",
        month = 11,
        year = 2026,
        manualAllocatedPiastres = 300_000L,
        kind = "items",
        templateId = 3L,
        iconKey = "home",
        colorKey = "emerald",
        isEditSheetOpen = true,
        editNameText = "ظرف مصروف البيت",
        editIconKey = "home",
        editColorKey = "emerald",
        editKind = "items"
    )

    @Test
    fun envelopeEditSheetFromDetailArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFFEFEFF4))) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(Color.White)
                    ) {
                        EnvelopeEditSheetSurface(
                            state = detail.editSheetState,
                            onNameChange = {},
                            onIconSelect = {},
                            onColorSelect = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot()
            .captureRoboImage("build/screenshots/envelope-detail-edit-sheet-ar.png")
    }
}
