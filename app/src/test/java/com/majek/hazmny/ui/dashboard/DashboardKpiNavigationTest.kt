package com.majek.hazmny.ui.dashboard

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * ماجيك في ١.٨.٠ (الملاحظة ١٠): الأربع كروت في الرئيسية لازم تفتح الشاشات بتاعتها.
 *
 * الكارت كله هو اللي بيتضغط (مش زرار جواه)، وكل واحد بيروح لحتة مختلفة:
 * الأظرف ← الأظرف · على الكروت ← الكروت · متبقي أقساط ← الأقساط · مصروف الشهر ← المعاملات.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class DashboardKpiNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arabic = Locale("ar")

    @Test
    fun everyKpiCardOpensItsOwnScreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opened = mutableListOf<String>()

        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                DashboardScreen(
                    state = DashboardPreviewState,
                    onEnvelopeClick = {},
                    onSeeAllEnvelopes = { opened += "envelopes" },
                    onAddMonth = {},
                    onRetry = {},
                    locale = arabic,
                    onOpenCard = { opened += "cards" },
                    onOpenInstallments = { opened += "installments" },
                    onOpenTransactions = { opened += "transactions" },
                    onOpenWallets = { opened += "wallets" }
                )
            }
        }

        composeRule.onRoot().captureRoboImage("build/screenshots/dashboard-kpi-affordance-ar.png")

        // بالـtag بتاع الكارت نفسه: النص لوحده بيطابق كذا حاجة (خطوة الإعداد «وزّع الأظرف»).
        val cards = listOf(
            "kpi-envelopes" to "envelopes",
            "kpi-cards" to "cards",
            "kpi-installments" to "installments",
            "kpi-spend" to "transactions"
        )

        cards.forEach { (tag, screen) ->
            opened.clear()
            // الشاشة بقت أطول (أزرار سريعة فوق الكروت)، فالصف التاني من الشبكة بيطلع
            // برة نافذة الاختبار: بنوصّله الأول، وبعدين بنضغطه.
            composeRule.onNodeWithTag("dashboard-list").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).performClick()
            composeRule.waitForIdle()
            assertEquals("كارت $tag لازم يفتح $screen", listOf(screen), opened)
        }
    }
}
