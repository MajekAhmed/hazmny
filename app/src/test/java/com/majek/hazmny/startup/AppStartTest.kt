package com.majek.hazmny.startup

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.majek.hazmny.theme.HazmnyActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The real launcher activity, not a screen: splash, then the app shell, with the real
 * ViewModels and a real database behind them. This is the closest thing to a cold start
 * that can run without a phone.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class AppStartTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<HazmnyActivity>()

    @Test
    fun splashHandsOverToTheShell() {
        composeRule.mainClock.advanceTimeBy(2_500)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("الرئيسية").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("الرئيسية").assertExists()

        // The shell appearing is not enough: the dashboard can be sitting in its error
        // state behind the bar. If it is, fail with the reason it shows on screen.
        val inError = composeRule.onAllNodesWithText("حدث خطأ").fetchSemanticsNodes().isNotEmpty()
        if (inError) {
            val detail = composeRule.onAllNodes(hasText("java.", substring = true))
                .fetchSemanticsNodes()
                .joinToString("\n") { node ->
                    node.config.getOrNull(SemanticsProperties.Text)
                        ?.joinToString(" ") { it.text }.orEmpty()
                }
            throw AssertionError("the dashboard came up in its error state:\n$detail")
        }
    }
}
