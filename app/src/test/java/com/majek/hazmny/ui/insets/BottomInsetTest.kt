package com.majek.hazmny.ui.insets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import com.majek.hazmny.ui.dashboard.DashboardPreviewState
import com.majek.hazmny.ui.dashboard.DashboardScreen
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.envelopes.EnvelopesScreen
import com.majek.hazmny.ui.envelopes.EnvelopesUiState
import com.majek.hazmny.ui.model.EnvelopeRow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * الترتيب السفلي: آخر حاجة في أي قايمة لازم تبان كاملة فوق شريط التنقل.
 *
 * ماجيك في ١.٧.٠: آخر ظرف في تبويب الأظرف بيتقطع تحت الشريط ومش عارف يوصل له. السبب
 * إن القايمة كانت `fillMaxSize()` جوه Column تحته هيدر، فكانت بتطلب طول الشاشة كلها
 * وتدفع نهايتها تحت الشاشة، والشِل مكانش بيحجز ارتفاع الشريط من مكان واحد.
 *
 * الاختبار بيقيس من الشِل الحقيقي: مساحة المحتوى بتخلص فوق الشريط، وآخر كارت في الأظرف
 * بيتسحب كامل ويقف فوقه. الصورة بتتحفظ كدليل قبل/بعد.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class BottomInsetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arabic = Locale("ar")

    private fun envelope(id: Long, name: String) = EnvelopeRow(
        monthEnvelopeId = id,
        name = name,
        allocatedPiastres = 300_000L,
        spentPiastres = 100_000L
    )

    @Test
    fun theContentAreaStopsAboveTheBottomBar() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Envelopes,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(Color.Red)
                            .testTag("content-area")
                    )
                }
            }
        }

        val content = composeRule.onNodeWithTag("content-area").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag("bottom-bar").getUnclippedBoundsInRoot()
        assertTrue(
            "مساحة المحتوى بتخلص عند ${content.bottom} والشريط بيبدأ عند ${bar.top}",
            content.bottom.value <= bar.top.value
        )
    }

    @Test
    fun theLastEnvelopeCardIsFullyVisibleAboveTheBar() {
        val rows = (1..7).map { envelope(it.toLong(), "ظرف $it") } +
            envelope(8L, "بطاقة أخيرة")

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Envelopes,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    EnvelopesScreen(
                        state = EnvelopesUiState(
                            isLoading = false,
                            hasMonth = true,
                            month = 2,
                            year = 2027,
                            envelopes = rows
                        ),
                        locale = arabic,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("envelopes-list")
            .performScrollToNode(hasText("بطاقة أخيرة", substring = true))
        composeRule.waitForIdle()

        // الدليل: صورة الشاشة بعد السحب لآخر القايمة.
        composeRule.onRoot().captureRoboImage("build/screenshots/inset-envelopes-bottom.png")

        val card = composeRule.onNodeWithText("بطاقة أخيرة").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag("bottom-bar").getUnclippedBoundsInRoot()
        assertTrue(
            "آخر كارت بينتهي عند ${card.bottom} والشريط بيبدأ عند ${bar.top}",
            card.bottom.value <= bar.top.value
        )
    }

    @Test
    fun theLastDashboardCardIsFullyVisibleAboveTheBar() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Dashboard,
                    onNavigate = {},
                    bottomInset = 24.dp
                ) { padding ->
                    DashboardScreen(
                        state = DashboardPreviewState,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        modifier = Modifier.padding(padding),
                        locale = arabic
                    )
                }
            }
        }

        // كروت الـKPI اللي بتظهر مقطوعة في صورة أول القايمة: هنا كاملة بعد السكرول.
        composeRule.onNodeWithTag("dashboard-list")
            .performScrollToNode(hasTestTag("dashboard-kpi-cards"))
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/inset-dashboard-kpi.png")
        val kpi = composeRule.onNodeWithTag("dashboard-kpi-cards").getUnclippedBoundsInRoot()
        val barTop = composeRule.onNodeWithTag("bottom-bar").getUnclippedBoundsInRoot().top
        assertTrue(
            "كروت الـKPI بينتهي عند ${kpi.bottom} والشريط بيبدأ عند $barTop",
            kpi.bottom.value <= barTop.value
        )

        // آخر القايمة: مفيش حاجة تحت الشريط.
        composeRule.onNodeWithTag("dashboard-list")
            .performScrollToNode(hasTestTag("dashboard-last-card"))
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/inset-dashboard-bottom.png")

        val last = composeRule.onNodeWithTag("dashboard-last-card").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag("bottom-bar").getUnclippedBoundsInRoot()
        assertTrue(
            "آخر كارت في الرئيسية بينتهي عند ${last.bottom} والشريط بيبدأ عند ${bar.top}",
            last.bottom.value <= bar.top.value
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xxhdpi")
    fun aSmallPhoneWithAThreeButtonNavBarAlsoClears() {
        val rows = (1..7).map { envelope(it.toLong(), "ظرف $it") } +
            envelope(8L, "بطاقة أخيرة")

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                HazmnyScaffold(
                    currentRoute = Routes.Envelopes,
                    onNavigate = {},
                    // A three-button navigation bar: the tallest inset the bar has to clear.
                    bottomInset = 48.dp
                ) { padding ->
                    EnvelopesScreen(
                        state = EnvelopesUiState(
                            isLoading = false,
                            hasMonth = true,
                            month = 2,
                            year = 2027,
                            envelopes = rows
                        ),
                        locale = arabic,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("envelopes-list")
            .performScrollToNode(hasText("بطاقة أخيرة", substring = true))
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/inset-envelopes-bottom-small.png")

        val card = composeRule.onNodeWithText("بطاقة أخيرة").getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag("bottom-bar").getUnclippedBoundsInRoot()
        assertTrue(
            "على شاشة صغيرة بثلاث أزرار: ${card.bottom} مقابل ${bar.top}",
            card.bottom.value <= bar.top.value
        )
    }
}
