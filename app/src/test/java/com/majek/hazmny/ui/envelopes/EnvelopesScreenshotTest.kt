package com.majek.hazmny.ui.envelopes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.model.EnvelopeRow
import com.majek.hazmny.ui.style.EnvelopeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Renders screen 3 off-device. The navy bar and the bottom bar here are a
 * test-only stand-in for HazmnyNavHost, which wires the real route.
 * Output: app/build/screenshots/envelopes-ar.png and
 *         app/build/screenshots/envelopes-press-pair-ar.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class EnvelopesScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arabic = Locale("ar")

    private fun envelope(
        id: Long,
        name: String,
        allocated: Long,
        spent: Long,
        stopped: Boolean = false,
        previousSpent: Long? = null
    ) = EnvelopeRow(
        monthEnvelopeId = id,
        name = name,
        allocatedPiastres = allocated * 100,
        spentPiastres = spent * 100,
        isStopped = stopped,
        previousSpentPiastres = previousSpent?.times(100)
    )

    /** The five states of the approved design, in the design's order. */
    private val sample = EnvelopesUiState(
        isLoading = false,
        hasMonth = true,
        month = 11,
        year = 2026,
        envelopes = listOf(
            // Three directions of the month-over-month line: down, up and unchanged.
            // The rest carry no comparison, which is what a first month looks like.
            envelope(1, "مصروف البيت", 3_000, 1_800, previousSpent = 2_050),
            envelope(2, "التعليم", 1_550, 1_240, previousSpent = 1_000),
            envelope(3, "المواصلات", 500, 200, previousSpent = 200),
            envelope(4, "المرافق", 300, 0),
            envelope(5, "الأقساط", 700, 700),
            envelope(6, "ظرف الطوارئ", 0, 0),
            // A template he deleted after using it: it keeps its name and its money
            // in this month, marked stopped rather than dropped.
            envelope(7, "ظرف العمارة", 400, 150, stopped = true)
        )
    )

    @Test
    fun envelopesArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome { padding ->
                    EnvelopesScreen(
                        state = sample,
                        locale = arabic,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/envelopes-ar.png")
    }

    /**
     * A still image cannot prove motion, so this pair shows the two end states
     * of the press: the card at rest, and the same card pinned in its pressed
     * state (scale 0.97, shadow 3dp -> 1dp). No in-between frame is faked.
     */
    @Test
    fun envelopePressPair() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                ) {
                Column(
                    modifier = Modifier
                        .testTag("press-pair")
                        .padding(20.dp)
                ) {
                    Text(text = "resting", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    EnvelopeCard(envelope = sample.envelopes[0], onClick = {})
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(text = "pressed", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    EnvelopeCard(
                        envelope = sample.envelopes[0],
                        onClick = {},
                        forcePressed = true
                    )
                }
                }
            }
        }
        composeRule.onNodeWithTag("press-pair")
            .captureRoboImage("build/screenshots/envelopes-press-pair-ar.png")
    }
    /**
     * ماجيك في ١.٨.٠ (الملاحظة ٩): ظرف منصرفه صفر كان بيطلع شريطه رمادي فاضي.
     *
     * الصورة بتورّي الكارت اللي شكله زي اللي في صورته بالظبط: مخصص 1,005، منصرف 0،
     * متبقي 1,005 — الشريط تحت أخضر دلوقتي، ومفيش كبسولة ولا شريط على الحرف، لأنه
     * ساكت. الاختبار بيقيس الحالة كمان، مش بس بيرسم.
     */
    @Test
    fun zeroSpendCardIsGreenAndSilent() {
        val fresh = envelope(20, "ظرف الفواتير", 1_005, 0)
        assertEquals(0f, fresh.progress, 0.001f)
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(fresh))
        assertNull(EnvelopeStatus.warning(fresh.remainingPiastres, fresh.ratio))

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .testTag("zero-spend")
                            .padding(20.dp)
                    ) {
                        EnvelopeCard(envelope = fresh, onClick = {})
                    }
                }
            }
        }
        composeRule.onNodeWithTag("zero-spend")
            .captureRoboImage("build/screenshots/envelopes-zero-spend-bar-ar.png")
    }

    /**
     * نفس الكارت قبل وبعد تعديل التخصيص: متخطي (أحمر) وبعده بقى أخضر. الحالة بتتغيّر
     * على الشاشة من غير تنقّل، والصورة بتورّي الحالتين جنب بعض.
     */
    @Test
    fun raisingTheAllocationTurnsTheCardGreenOnTheSameScreen() {
        val before = envelope(21, "ظرف الفواتير", 1_000, 1_000)
        val after = envelope(21, "ظرف الفواتير", 2_000, 1_000)
        assertEquals(HazmnyColors.RedAlert, envelopeStatusColor(before))
        assertNotNull(EnvelopeStatus.warning(before.remainingPiastres, before.ratio))
        assertEquals(HazmnyColors.EmeraldGreen, envelopeStatusColor(after))
        assertNull(EnvelopeStatus.warning(after.remainingPiastres, after.ratio))

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .testTag("allocation-edit")
                            .padding(20.dp)
                    ) {
                        Text(text = "قبل", style = MaterialTheme.typography.labelSmall)
                        EnvelopeCard(envelope = before, onClick = {})
                        Spacer(Modifier.height(24.dp))
                        Text(text = "بعد", style = MaterialTheme.typography.labelSmall)
                        EnvelopeCard(envelope = after, onClick = {})
                    }
                }
            }
        }
        composeRule.onNodeWithTag("allocation-edit")
            .captureRoboImage("build/screenshots/envelopes-allocation-edit-ar.png")
    }

    /** Edit mode: the list becomes something he arranges, with add and restore. */
    @Test
    fun envelopesEditMode() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyChrome { padding ->
                    EnvelopesScreen(
                        state = sample.copy(
                            isEditMode = true,
                            templates = sample.envelopes.map {
                                EnvelopeTemplateUi(
                                    id = it.monthEnvelopeId,
                                    name = it.name,
                                    iconKey = it.iconKey,
                                    colorKey = it.colorKey,
                                    isStopped = it.isStopped
                                )
                            }
                        ),
                        locale = arabic,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/envelopes-edit-mode-ar.png")
    }

    /**
     * The edit sheet, drawn as the same surface the modal draws. A still cannot
     * capture a dialog window, so this composes the sheet's own surface over the
     * screen rather than approximating app behaviour.
     */
    @Test
    fun envelopesEditSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HazmnyChrome { padding ->
                        EnvelopesScreen(
                            state = sample.copy(isEditMode = true),
                            locale = arabic,
                            modifier = Modifier.padding(padding)
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x66000000)))
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(Color.White)
                    ) {
                        EnvelopeEditSheetSurface(
                            state = sample.copy(
                                isEditMode = true,
                                isSheetOpen = true,
                                editingTemplateId = 1L,
                                nameText = "مصروف البيت",
                                iconKey = "home",
                                colorKey = "emerald",
                                // The same envelope the detail still draws: مصروف البيت is
                                // متغير now, so the sheet must not claim it is ببنود.
                                kind = "variable",
                                amountText = "3,000"
                            ),
                            onNameChange = {},
                            onIconSelect = {},
                            onColorSelect = {},
                            onAmountChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/envelopes-edit-sheet-ar.png")
    }

    /**
     * The sheet he meets when he taps +: a name, the kind, and - for a متغير envelope -
     * the amount it gets this month. Rendered as the create sheet, which is what 1.3.0
     * showed him while the envelope it saved never reached the month.
     */
    @Test
    fun envelopesAddSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HazmnyChrome { padding ->
                        EnvelopesScreen(
                            state = sample.copy(envelopes = emptyList(), isEditMode = false),
                            locale = arabic,
                            modifier = Modifier.padding(padding)
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x66000000)))
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(Color.White)
                    ) {
                        EnvelopeEditSheetSurface(
                            state = sample.copy(
                                isSheetOpen = true,
                                editingTemplateId = null,
                                nameText = "مصاريف البيت",
                                kind = "variable",
                                amountText = "3,000",
                                iconKey = "home",
                                colorKey = "navy"
                            ),
                            onNameChange = {},
                            onIconSelect = {},
                            onColorSelect = {},
                            onAmountChange = {},
                            onSave = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/envelopes-add-sheet-ar.png")
    }
}

/** Test-only copy of the app chrome, with الأظرف selected. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HazmnyChrome(content: @Composable (PaddingValues) -> Unit) {
    val tabs = listOf(
        R.string.dashboard to Icons.Filled.Home,
        R.string.envelopes to Icons.AutoMirrored.Filled.List,
        R.string.online to Icons.Filled.ShoppingCart,
        R.string.history to Icons.Filled.DateRange
    )
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, (labelRes, icon: ImageVector) ->
                    NavigationBarItem(
                        selected = index == 1,
                        onClick = {},
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = HazmnyColors.OnlineLight,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        icon = { Icon(imageVector = icon, contentDescription = null) },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }
        }
    ) { padding: PaddingValues ->
        content(padding)
    }
}
