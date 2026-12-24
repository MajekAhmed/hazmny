package com.majek.hazmny.ui.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.data.Wallet
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * شاشة المحافظ أول مرة تترسم في صورة: الإجمالي، سطر الجسر، التلات محافظ، والتحويل.
 *
 * الأرقام هي أرقام الموكاب المعتمد (10,450 = 2,450 كاش + 10,000 بنك − 2,000 كارت)،
 * فالصورة تتقارن بالموكاب مباشرة.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class WalletsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arabic = Locale("ar")

    private val mockup = WalletsUiState(
        isLoading = false,
        lines = listOf(
            WalletLine(Wallet.CASH, piastres = 245_000L, openingPiastres = 200_000L, inPiastres = 145_000L, outPiastres = 100_000L),
            WalletLine(Wallet.BANK, piastres = 1_000_000L, openingPiastres = 900_000L, inPiastres = 1_200_000L, outPiastres = 1_100_000L),
            WalletLine(Wallet.CARD, piastres = -200_000L, openingPiastres = 0L, inPiastres = 0L, outPiastres = 200_000L)
        ),
        totalPiastres = 1_045_000L,
        envelopeRemainingPiastres = 550_000L,
        unspecifiedCount = 0,
        unspecifiedPiastres = 0L,
        hasCutOff = true,
        salaryPiastres = 1_000_000L,
        payday = 25,
        cardDuePiastres = 200_000L,
        cardAvailablePiastres = 300_000L,
        cardLimitPiastres = 500_000L,
        lastMovements = mapOf(
            Wallet.CASH to HazmnyRepository.WalletMovement(
                description = "بقالة",
                piastres = 12_000L,
                date = java.time.LocalDate.of(2026, 12, 26)
            ),
            Wallet.BANK to HazmnyRepository.WalletMovement(
                description = "إيجار",
                piastres = 500_000L,
                date = java.time.LocalDate.of(2026, 12, 25)
            )
        )
    )

    @Test
    fun walletsArabic() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                        .padding(16.dp)
                ) {
                    WalletsScreen(
                        state = mockup,
                        locale = arabic,
                        onBack = {},
                        onTransfer = {},
                        onOpenOpening = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/wallets-ar.png")
    }

    @Test
    fun walletsWithNegativeAndNoCutOff() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazmnyColors.AppBackground)
                        .padding(16.dp)
                ) {
                    WalletsScreen(
                        state = mockup.copy(
                            hasCutOff = false,
                            unspecifiedCount = 3,
                            unspecifiedPiastres = 45_000L
                        ),
                        locale = arabic,
                        onBack = {},
                        onTransfer = {},
                        onOpenOpening = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/wallets-no-cutoff-ar.png")
    }
}
