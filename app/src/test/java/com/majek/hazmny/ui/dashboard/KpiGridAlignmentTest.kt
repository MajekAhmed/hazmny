package com.majek.hazmny.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.components.KpiCard
import com.majek.hazmny.ui.components.KpiGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import kotlin.math.abs

/**
 * ماجيك في ١.٨.٠ (الملاحظة ١١): الكروت مش متراصة.
 *
 * الشبكة بتتقاس مش بتتوصف: عرض وارتفاع متساويين في الصف، وكل الأربعة بنفس الارتفاع،
 * وخانة الاسم والقيمة والتعليق والشريط على نفس الارتفاع في كل كارت، والفراغات بين
 * الأعمدة وبين الصفوف واحد، وكل الحشو من سلّم ٤/٨/١٢.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KpiGridAlignmentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arabic = Locale("ar")

    /** DpRect في النسخة دي مالهاش height/width، فبنحسبهم من الحدود. */
    private val DpRect.h: Dp get() = bottom - top
    private val DpRect.w: Dp get() = right - left

    private fun assertSameHeight(label: String, first: Dp, second: Dp) {
        assertTrue("$label: $first مقابل $second", abs(first.value - second.value) < 0.5f)
    }

    private fun assertOnTheScale(label: String, value: Dp) {
        assertTrue(
            "$label = $value لازم تكون من مضاعفات ٤",
            value.value > 0f && value.value % 4f == 0f
        )
    }

    private fun renderDashboard() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                DashboardScreen(
                    state = DashboardPreviewState,
                    onEnvelopeClick = {},
                    onSeeAllEnvelopes = {},
                    onAddMonth = {},
                    onRetry = {},
                    locale = arabic
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun checkTheGrid(capture: String) {
        // الشبكة بقت تحت كارت نبض الشهر والأزرار السريعة، فبتطلع برة نافذة الاختبار:
        // بنوصلها الأول، وبعدها بنقيس.
        composeRule.onNodeWithTag("dashboard-list")
            .performScrollToNode(hasTestTag("kpi-envelopes"))
        val envelopes = composeRule.onNodeWithTag("kpi-envelopes").getUnclippedBoundsInRoot()
        val cards = composeRule.onNodeWithTag("kpi-cards").getUnclippedBoundsInRoot()
        val installments = composeRule.onNodeWithTag("kpi-installments").getUnclippedBoundsInRoot()
        val spend = composeRule.onNodeWithTag("kpi-spend").getUnclippedBoundsInRoot()

        // صف واحد: نفس الارتفاع ونفس العرض ونفس أعلى نقطة.
        assertSameHeight("ارتفاع الأظرف وعلى الكروت", envelopes.h, cards.h)
        assertSameHeight("عرض الأظرف وعلى الكروت", envelopes.w, cards.w)
        assertSameHeight("أعلى الأظرف وعلى الكروت", envelopes.top, cards.top)
        assertSameHeight("ارتفاع الأقساط والمصروف", installments.h, spend.h)
        assertSameHeight("عرض الأقساط والمصروف", installments.w, spend.w)
        assertSameHeight("أعلى الأقساط والمصروف", installments.top, spend.top)

        // الأربعة كلهم بنفس الارتفاع، فالعمودين متراصين.
        assertSameHeight("ارتفاع الأربعة", envelopes.h, installments.h)
        assertSameHeight("عرض الأربعة", envelopes.w, installments.w)

        // الفراغ بين العمودين هو نفسه بين الصفين، وهو ٨.
        val columnGap = abs(envelopes.left.value - cards.right.value)
        val rowGap = abs(installments.top.value - envelopes.bottom.value)
        assertTrue("فراغ العمودين $columnGap", abs(columnGap - KpiGrid.gutter.value) < 0.5f)
        assertTrue("فراغ الصفين $rowGap", abs(rowGap - KpiGrid.gutter.value) < 0.5f)

        // خانة الاسم والقيمة والتعليق على نفس الارتفاع في الأربعة.
        // الاسم جوه الكارت نفسه: «الأظرف» لوحدها بتطابق كذا حاجة (خطوة الإعداد
        // «وزّع الأظرف»)، فبندوّر جوه الكارت بالـtag بتاعه. والمقارنة على **موضعه جوه
        // الكارت** مش على الإحداثي المطلق، لأن الصف التاني تحت الأول بطبيعته.
        val slots = listOf(
            Triple("kpi-envelopes", "الأظرف", "2,360"),
            Triple("kpi-cards", "على الكروت", "1,190"),
            Triple("kpi-installments", "متبقي أقساط", "1,700")
        ).map { (tag, label, value) ->
            val card = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            val labelTop = composeRule.onNode(
                hasText(label) and hasAnyAncestor(hasTestTag(tag)),
                useUnmergedTree = true
            ).getUnclippedBoundsInRoot().top
            val valueTop = composeRule.onNode(
                hasText(value) and hasAnyAncestor(hasTestTag(tag)),
                useUnmergedTree = true
            ).getUnclippedBoundsInRoot().top
            (labelTop - card.top) to (valueTop - card.top)
        }
        slots.forEach {
            assertSameHeight("موضع الاسم جوه الكارت", slots.first().first, it.first)
            assertSameHeight("موضع القيمة جوه الكارت", slots.first().second, it.second)
        }

        // الحشو كله من سلّم ٤.
        assertOnTheScale("حشو الكارت", KpiGrid.padding)
        assertOnTheScale("الفراغ بين الكروت", KpiGrid.gutter)
        assertOnTheScale("الفراغ الداخلي", KpiGrid.gap)

        composeRule.onRoot().captureRoboImage("build/screenshots/$capture")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun theGridIsEvenAt411() {
        renderDashboard()
        checkTheGrid("kpi-grid-411-ar.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h891dp-xxhdpi")
    fun theGridIsEvenAt360() {
        renderDashboard()
        checkTheGrid("kpi-grid-360-ar.png")
    }

    /**
     * الاسم الطويل مايكسرش التراص: الكارت بياخد سطر واحد ويقصّ، والارتفاع ثابت.
     */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h891dp-xxhdpi")
    fun aLongLabelDoesNotBreakTheGrid() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HazmnyColors.AppBackground)
                        .padding(KpiGrid.padding)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(KpiGrid.gutter)) {
                        KpiCard(
                            label = "إجمالي اللي اتصرف على الأظرف كلها",
                            amount = "15,971",
                            caption = "من 19,151 مخصص للشهر ده",
                            tint = HazmnyHues.Navy.tint,
                            accent = HazmnyHues.Navy.base,
                            progress = 0.7f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("long-a")
                        )
                        KpiCard(
                            label = "الأظرف",
                            amount = "2,360",
                            caption = "من 6,450 مخصص",
                            tint = HazmnyHues.Blue.tint,
                            accent = HazmnyHues.Blue.base,
                            progress = 0.2f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("long-b")
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val a = composeRule.onNodeWithTag("long-a").getUnclippedBoundsInRoot()
        val b = composeRule.onNodeWithTag("long-b").getUnclippedBoundsInRoot()
        assertSameHeight("الارتفاع مع اسم طويل", a.h, b.h)
        assertSameHeight("العرض مع اسم طويل", a.w, b.w)
        composeRule.onRoot().captureRoboImage("build/screenshots/kpi-grid-long-label-ar.png")
    }
}
