package com.majek.hazmny.ui.dashboard

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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

        val cards = listOf(
            context.getString(R.string.dashboard_kpi_envelopes) to "envelopes",
            context.getString(R.string.dashboard_kpi_cards) to "cards",
            context.getString(R.string.dashboard_kpi_installments) to "installments",
            context.getString(R.string.dashboard_kpi_spend) to "transactions"
        )

        cards.forEach { (label, screen) ->
            opened.clear()
            composeRule.onNodeWithText(label, substring = true).performClick()
            composeRule.waitForIdle()
            assertEquals("كارت «$label» لازم يفتح $screen", listOf(screen), opened)
        }
    }
}
