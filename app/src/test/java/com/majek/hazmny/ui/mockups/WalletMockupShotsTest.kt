package com.majek.hazmny.ui.mockups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.theme.BlueAccent
import com.majek.hazmny.theme.EmeraldGreen
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.style.MoneyText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * موك أب المحافظ — صور بس، مفيش كود منتج.
 *
 * The shape Majek has to approve before anything is built: the wallets screen with its
 * balances, the transfer between two wallets, and the opening balance on first run. Every
 * number here is an example, drawn with the app's own theme and type so what he sees is
 * what the real screens would look like, not a sketch of them.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h1200dp-xxhdpi")
class WalletMockupShotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    // ------------------------------------------------------------------ wallets screen

    @Test
    fun walletsScreen() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                MockScreen {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "المحافظ",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = HazmnyColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "⚙",
                                style = MaterialTheme.typography.titleLarge,
                                color = HazmnyColors.TextPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        TotalCard(1_045_000L)
                        Spacer(Modifier.height(10.dp))
                        BridgeLine("متبقي الأظرف 5,500 · في إيدك 2,450 · الفرق 3,050 لسه في البنك")
                        Spacer(Modifier.height(14.dp))
                        WalletCard(
                            name = "كاش",
                            amount = 245_000L,
                            caption = "آخر حركة: بقالة 120 ج.م · 26 ديسمبر",
                            accent = EmeraldGreen
                        )
                        Spacer(Modifier.height(10.dp))
                        WalletCard(
                            name = "حساب البنك",
                            amount = 1_000_000L,
                            caption = "الراتب بينزل هنا · 10,000 ج.م يوم 25",
                            accent = BlueAccent
                        )
                        Spacer(Modifier.height(10.dp))
                        WalletCard(
                            name = "كارت المشتريات",
                            amount = -200_000L,
                            caption = "مستحق 2,000 · متاح من السقف 3,000 من 5,000",
                            accent = HazmnyColors.TextSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HazmnyColors.NavyPrimary
                            )
                        ) {
                            Text("تحويل بين المحافظ", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "كل محفظة ليها رصيد لوحدها، والمجموع فوق هو اللي معاك فعلاً.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/mockup-wallets-ar.png")
    }

    // ------------------------------------------------------------------ transfer sheet

    @Test
    fun transferSheet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                MockScreen(dimBehind = true) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Spacer(Modifier.height(240.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                                .background(HazmnyColors.SurfaceWhite)
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "تحويل بين المحافظ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = HazmnyColors.TextPrimary
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                WalletChip(label = "من", name = "حساب البنك")
                                Text(
                                    text = "  ←  ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HazmnyColors.TextSecondary
                                )
                                WalletChip(label = "إلى", name = "كاش")
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "المبلغ",
                                style = MaterialTheme.typography.labelMedium,
                                color = HazmnyColors.TextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            MoneyText(
                                text = formatPiastres(200_000L),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = HazmnyColors.TextPrimary
                            )
                            Spacer(Modifier.height(12.dp))
                            Field(label = "التاريخ", value = "26 ديسمبر 2026")
                            Spacer(Modifier.height(10.dp))
                            Field(label = "مربوط بظرف (اختياري)", value = "مصروف البيت")
                            Spacer(Modifier.height(10.dp))
                            Field(label = "ملاحظة (اختياري)", value = "سحب للصرف اليومي")
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HazmnyColors.OnlineLight)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "التحويل مش مصروف: بيحرّك فلوس بين محافظك بس، " +
                                        "ومابيتحسبش في المنصرف ولا في الدونات. وربطه بظرف " +
                                        "بيقول الفلوس دي من مخصص إيه — من غير ما يخصم من " +
                                        "الظرف، لأن الخصم بيحصل وقت ما تصرف فعلاً.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HazmnyColors.NavyPrimary
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HazmnyColors.NavyPrimary
                                )
                            ) {
                                Text("سجّل التحويل", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/mockup-transfer-ar.png")
    }

    // ------------------------------------------------------------------ short wallet

    @Test
    fun shortCashWallet() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                MockScreen {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "المحافظ",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = HazmnyColors.TextPrimary
                        )
                        Spacer(Modifier.height(12.dp))
                        TotalCard(790_000L)
                        Spacer(Modifier.height(10.dp))
                        BridgeLine(
                            "متبقي الأظرف 5,500 · الكاش 100− · حوّل من البنك قبل ما تصرف"
                        )
                        Spacer(Modifier.height(14.dp))
                        WalletCard(
                            name = "كاش",
                            amount = -10_000L,
                            caption = "صرفت أكتر من اللي في جيبك · حوّل من البنك",
                            accent = RedAlert,
                            alert = "عليه فلوس"
                        )
                        Spacer(Modifier.height(10.dp))
                        WalletCard(
                            name = "حساب البنك",
                            amount = 1_000_000L,
                            caption = "الراتب بينزل هنا · 10,000 ج.م يوم 25",
                            accent = BlueAccent
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HazmnyColors.NavyPrimary
                            )
                        ) {
                            Text("حوّل 500 من البنك للكاش", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "الكاش بالسالب معناه إنك صرفت من فلوس مش في جيبك. " +
                                "التطبيق بيقولها بصراحة بدل ما يخفيها، والحل تحويل من البنك.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/mockup-short-cash-ar.png")
    }

    // ------------------------------------------------------------------ opening balance

    @Test
    fun openingBalance() {
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                MockScreen {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                        Text(
                            text = "ابدأ بأرصدتك الحالية",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = HazmnyColors.TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "قبل أول حركة، قول عندك كام في كل محفظة. الرقم ده نقطة " +
                                "البداية بس، وتقدر تعدّله في أي وقت من شاشة المحافظ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HazmnyColors.TextSecondary
                        )
                        Spacer(Modifier.height(18.dp))
                        OpeningRow(name = "كاش", amount = "2,000", hint = "اللي في جيبك دلوقتي")
                        Spacer(Modifier.height(12.dp))
                        OpeningRow(
                            name = "حساب البنك",
                            amount = "8,000",
                            hint = "اللي على الحساب اللي الراتب بينزل عليه"
                        )
                        Spacer(Modifier.height(12.dp))
                        OpeningRow(
                            name = "كارت المشتريات",
                            amount = "0",
                            hint = "سقفه 5,000 · سيبه صفر لو مش مستخدم"
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "لو سبت أي محفظة صفر، هتظهر بصفر ومش هتأثر على حسابك.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HazmnyColors.NavyPrimary
                            )
                        ) {
                            Text("يلا نبدأ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screenshots/mockup-opening-ar.png")
    }

    // ------------------------------------------------------------------ pieces

    @Composable
    private fun MockScreen(dimBehind: Boolean = false, content: @Composable () -> Unit) {
        Surface(color = HazmnyColors.AppBackground) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (dimBehind) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HazmnyColors.TextPrimary.copy(alpha = 0.25f))
                    )
                }
                content()
            }
        }
    }

    @Composable
    private fun TotalCard(amount: Long) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HazmnyColors.NavyPrimary)
                .padding(16.dp)
        ) {
            Text(
                text = "إجمالي اللي معاك",
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.SurfaceWhite.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(4.dp))
            MoneyText(
                text = formatPiastres(amount),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = HazmnyColors.SurfaceWhite
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "كاش + بنك − اللي على الكارت",
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.SurfaceWhite.copy(alpha = 0.75f)
            )
        }
    }

    /**
     * السطر اللي بيفرّق بين الميزانية والفلوس: متبقي الأظرف رقم تخطيط، والفلوس اللي
     * في إيدك رقم تاني. بيعرضوا جنب بعض بالكلام، ومابيتجمعوش في رقم واحد.
     */
    @Composable
    private fun BridgeLine(text: String) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HazmnyColors.OnlineLight)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.NavyPrimary
            )
        }
    }

    @Composable
    private fun WalletCard(
        name: String,
        amount: Long,
        caption: String,
        accent: androidx.compose.ui.graphics.Color,
        alert: String? = null
    ) {
        val stripColor = if (alert != null) RedAlert else accent
        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HazmnyColors.SurfaceWhite)
                .drawBehind {
                    if (alert == null) return@drawBehind
                    val width = 4.dp.toPx()
                    val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) {
                        size.width - width
                    } else {
                        0f
                    }
                    drawRect(
                        color = stripColor,
                        topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                        size = androidx.compose.ui.geometry.Size(width, size.height)
                    )
                }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                if (alert != null) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RedAlert.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = alert,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = RedAlert
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            MoneyText(
                text = formatPiastres(amount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }

    @Composable
    private fun WalletChip(label: String, name: String) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(HazmnyColors.AppBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
        }
    }

    @Composable
    private fun Field(label: String, value: String) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HazmnyColors.AppBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextPrimary
            )
        }
    }

    @Composable
    private fun OpeningRow(name: String, amount: String, hint: String) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HazmnyColors.SurfaceWhite)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = amount,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = HazmnyColors.TextPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ج.م",
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
    }
}
