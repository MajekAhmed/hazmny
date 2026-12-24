package com.majek.hazmny.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * الكروت as a measured grid, not a picture: one width and one edge for the three blocks, one
 * inner padding, equal gaps on the 4dp scale, and the two figures sitting on one edge at a
 * fixed distance from each other.
 *
 * The figures are the mockup's (2,000,000 piastres is 20,000 EGP), so a card that moves a few
 * pixels or pads itself differently is caught before he sees it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class CardsLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val mockup = CardsUiState(
        cardId = 1L,
        cardName = "كارت البنك الأهلي",
        lastFour = "4821",
        limitPiastres = 2_000_000L,
        spentPiastres = 1_245_000L,
        billsPiastres = 320_000L,
        monthlyInstallmentsPiastres = 180_000L,
        remainingInstallmentsPiastres = 1_450_000L
    )

    /** A name and figures long enough to fight for the same room. */
    private val longText = mockup.copy(
        cardName = "كارت البنك الأهلي المصري - الحساب الجاري للبيت",
        spentPiastres = 12_345_678_900L,
        billsPiastres = 1_234_500L,
        monthlyInstallmentsPiastres = 987_654_300L,
        remainingInstallmentsPiastres = 9_876_543_200L
    )

    private fun setScreen(state: CardsUiState = mockup) {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                ) {
                    CardsScreen(state = state)
                }
            }
        }
        composeRule.waitForIdle()
    }

    private val DpRect.w: androidx.compose.ui.unit.Dp get() = right - left
    private val DpRect.h: androidx.compose.ui.unit.Dp get() = bottom - top

    private fun bounds(tag: String): DpRect =
        composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun assertSame(label: String, first: Float, second: Float, delta: Float = 0.5f) {
        assertTrue(
            "$label: $first مقابل $second",
            abs(first - second) < delta
        )
    }

    /**
     * The measurement comes back in dp with float noise (48.000015 for a 16dp gap plus two
     * paddings), so it is compared to the nearest multiple of 4 rather than to zero.
     */
    private fun assertOnTheScale(label: String, value: Float) {
        val nearest = Math.round(value / 4f) * 4f
        assertTrue(
            "$label = ${value}dp مش من مضاعفات ٤ (أقرب مضاعف $nearest)",
            value > 0f && abs(value - nearest) < 0.5f
        )
    }

    /**
     * The padding a block gives its content, whichever side that content starts on: Arabic
     * lays the first child out on the right, so the same 16dp shows up as a right inset on
     * one card and a left inset on another. The smaller of the two is the padding either way.
     */
    private fun inset(block: DpRect, child: DpRect): Float =
        minOf(
            (child.left - block.left).value,
            (block.right - child.right).value
        )

    @Test
    fun theThreeBlocksShareOneWidthAndOneEdge() {
        setScreen()
        val face = bounds("card-face")
        val installments = bounds("card-installments")
        val spent = bounds("card-spent")

        assertSame("بداية الكروت مش على نفس الخط", face.left.value, installments.left.value)
        assertSame("بداية الكروت مش على نفس الخط", face.left.value, spent.left.value)
        assertSame("نهاية الكروت مش على نفس الخط", face.right.value, installments.right.value)
        assertSame("نهاية الكروت مش على نفس الخط", face.right.value, spent.right.value)
        assertSame("عرض الكروت مش واحد", face.w.value, installments.w.value)
        assertSame("عرض الكروت مش واحد", face.w.value, spent.w.value)
    }

    @Test
    fun theGapsBetweenTheBlocksAreEqualAndOnTheScale() {
        setScreen()
        val face = bounds("card-face")
        val installments = bounds("card-installments")
        val spent = bounds("card-spent")

        val firstGap = (installments.top - face.bottom).value
        val secondGap = (spent.top - installments.bottom).value

        assertSame("الفراغين بين الكروت مختلفين", firstGap, secondGap)
        assertOnTheScale("الفراغ بين الكروت", firstGap)
        assertTrue("الفراغ بين الكروت بقى $firstGap", firstGap >= 8f)
    }

    @Test
    fun everyBlockPutsItsContentTheSameDistanceFromItsEdge() {
        setScreen()
        val faceInset = inset(bounds("card-face"), bounds("card-face-name"))
        val installmentsInset = inset(bounds("card-installments"), bounds("card-monthly-value"))
        val spentInset = inset(bounds("card-spent"), bounds("card-spent-value"))

        assertSame("الحشو الداخلي مختلف بين كارت الوش وكارت الأرقام", faceInset, installmentsInset)
        assertSame("الحشو الداخلي مختلف بين كارت الأرقام وكارت المصروف", installmentsInset, spentInset)
        assertOnTheScale("الحشو الداخلي", faceInset)
    }

    @Test
    fun theTwoFiguresSitOnOneEdgeAtAFixedDistance() {
        setScreen()
        val monthly = bounds("card-monthly-value")
        val remaining = bounds("card-remaining-value")

        assertSame("الرقمين مش على نفس الخط", monthly.left.value, remaining.left.value)
        assertSame("الرقمين مش بنفس الارتفاع", monthly.h.value, remaining.h.value)

        val step = (remaining.top - monthly.top).value
        assertOnTheScale("المسافة بين سطري الأرقام", step)
    }

    @Test
    fun aLongNameAndLongFiguresKeepTheGrid() {
        setScreen(longText)
        val face = bounds("card-face")
        val installments = bounds("card-installments")
        val spent = bounds("card-spent")

        assertSame("اسم طويل غيّر عرض الكروت", face.left.value, installments.left.value)
        assertSame("اسم طويل غيّر عرض الكروت", face.right.value, spent.right.value)
        assertSame(
            "أرقام طويلة غيّرت الحشو الداخلي",
            inset(bounds("card-installments"), bounds("card-monthly-value")),
            inset(bounds("card-spent"), bounds("card-spent-value"))
        )
        composeRule.onRoot().captureRoboImage("build/screenshots/cards-long-text-ar.png")
    }

    @Test
    fun cardsAt411() {
        setScreen()
        composeRule.onRoot().captureRoboImage("build/screenshots/cards-411-ar.png")
    }

    @Test
    @Config(qualifiers = "ar-rEG-w360dp-h891dp-xxhdpi")
    fun cardsAt360() {
        setScreen()
        composeRule.onRoot().captureRoboImage("build/screenshots/cards-360-ar.png")
    }
}
