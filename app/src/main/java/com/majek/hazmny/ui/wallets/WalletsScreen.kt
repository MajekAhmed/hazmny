package com.majek.hazmny.ui.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R
import com.majek.hazmny.data.Wallet
import com.majek.hazmny.data.WalletMath
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.ui.format.formatDayMonth
import com.majek.hazmny.ui.format.formatNumber
import com.majek.hazmny.ui.format.formatPiastres
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToLong

/** رصيد محفظة واحدة، بأجزائه: الافتتاحي + اللي دخل − اللي خرج. */
data class WalletLine(
    val wallet: Wallet,
    val piastres: Long,
    val openingPiastres: Long,
    val inPiastres: Long,
    val outPiastres: Long
)

/**
 * كل اللي شاشة المحافظ بتعرضه. الأرقام كلها جاية من نفس الحساب اللي بيغذّي الرئيسية،
 * فالمحفظة والظرف مايقدروش يقولو حاجة مختلفة عن السجل.
 */
data class WalletsUiState(
    val isLoading: Boolean = true,
    val lines: List<WalletLine> = emptyList(),
    val totalPiastres: Long = 0L,
    val envelopeRemainingPiastres: Long = 0L,
    val unspecifiedCount: Int = 0,
    val unspecifiedPiastres: Long = 0L,
    val hasCutOff: Boolean = false,
    val salaryPiastres: Long = 0L,
    val payday: Int = 0,
    val cardDuePiastres: Long = 0L,
    val cardAvailablePiastres: Long? = null,
    val cardLimitPiastres: Long? = null,
    /** آخر حركة في كل محفظة، لسطر تحت الاسم. */
    val lastMovements: Map<Wallet, HazmnyRepository.WalletMovement> = emptyMap()
) {
    fun line(wallet: Wallet): WalletLine? = lines.firstOrNull { it.wallet == wallet }

    val cashPiastres: Long get() = line(Wallet.CASH)?.piastres ?: 0L

    /** الفرق بين فلوس الأظرف والكاش اللي في إيده: اللي لسه في البنك منها. */
    val bridgePiastres: Long get() = envelopeRemainingPiastres - cashPiastres
}

@Composable
fun WalletsRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    var state by remember { mutableStateOf(WalletsUiState()) }
    var reload by remember { mutableIntStateOf(0) }
    var transferring by remember { mutableStateOf(false) }
    var settingOpening by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        state = withContext(Dispatchers.IO) { loadWallets(repository) }
    }

    WalletsScreen(
        state = state,
        locale = locale,
        onBack = onBack,
        onTransfer = { transferring = true },
        onOpenOpening = { settingOpening = true }
    )

    if (settingOpening) {
        OpeningDialog(
            state = state,
            onDismiss = { settingOpening = false },
            onSave = { amounts ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        // تاريخ واحد لكل المحافظ: الرصيد صحيح لحد آخر النهاردة، وأي حركة
                        // بعد النهاردة بتحرّكه، وأي حركة قبله جوّه الرقم اللي كتبه.
                        repository.setWalletOpenings(amounts, LocalDate.now())
                    }
                    settingOpening = false
                    reload++
                }
            }
        )
    }

    if (transferring) {
        TransferDialog(
            onDismiss = { transferring = false },
            onSave = { from, to, amount, note ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        repository.addWalletTransfer(from = from, to = to, amountPiastres = amount, note = note)
                    }
                    transferring = false
                    reload++
                }
            }
        )
    }
}

private suspend fun loadWallets(repository: HazmnyRepository): WalletsUiState {
    val balances = repository.walletBalances()
    val month = repository.getLatestMonth()
    val envelopeRemaining = month?.let { m ->
        val allocated = repository.getMonthEnvelopes(m.id).sumOf { it.allocatedAmount }
        val spent = repository.getEnvelopeSpentTotals(m.id).values.sum()
        allocated - spent
    } ?: 0L
    val unspecified = repository.unspecifiedWalletSpend()
    val summary = month?.let { repository.getCardSummary(it.id) }
    return WalletsUiState(
        isLoading = false,
        lines = balances.map {
            WalletLine(
                wallet = it.wallet,
                piastres = it.piastres,
                openingPiastres = it.openingPiastres,
                inPiastres = it.inPiastres,
                outPiastres = it.outPiastres
            )
        },
        totalPiastres = WalletMath.total(balances),
        envelopeRemainingPiastres = envelopeRemaining,
        unspecifiedCount = unspecified.first,
        unspecifiedPiastres = unspecified.second,
        hasCutOff = repository.walletCutOff() != null,
        salaryPiastres = month?.salaryAmount ?: 0L,
        payday = month?.salaryDay ?: 0,
        cardDuePiastres = summary?.usedThisMonthPiastres ?: 0L,
        cardAvailablePiastres = summary?.availablePiastres,
        cardLimitPiastres = summary?.limitPiastres,
        lastMovements = repository.lastWalletMovements()
    )
}

@Composable
fun WalletsScreen(
    state: WalletsUiState,
    locale: Locale,
    onBack: () -> Unit,
    onTransfer: () -> Unit,
    onOpenOpening: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HazmnySpacing.md, vertical = HazmnySpacing.md),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.wallets_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.back), color = HazmnyHues.Blue.base)
            }
        }

        TotalHero(state = state)

        BridgeLine(state = state)

        // محفظة بالسالب معناها إنه صرف من فلوس مش في المحفظة. الحركة بتتسجل زي ما هي،
        // والتنبيه هو اللي بيقول، مش منع الحركة.
        val negative = state.lines.filter { it.piastres < 0L }
        if (negative.isNotEmpty()) {
            Text(
                text = stringResource(
                    R.string.wallets_negative_banner,
                    negative.joinToString(" · ") { formatPiastres(it.piastres) }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyHues.Red.deep,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HazmnyRadii.chip))
                    .background(HazmnyHues.Red.tint)
                    .padding(HazmnySpacing.sm)
            )
        }

        if (!state.hasCutOff) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HazmnyRadii.chip))
                    .background(HazmnyHues.Amber.tint)
                    .padding(HazmnySpacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.wallets_no_cutoff),
                    style = MaterialTheme.typography.bodySmall,
                    color = HazmnyHues.Amber.deep
                )
                Text(
                    text = stringResource(R.string.wallets_opening_set),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyHues.Amber.deep,
                    modifier = Modifier
                        .clickable(onClick = onOpenOpening)
                        .padding(top = HazmnySpacing.xs)
                )
            }
        }

        Wallet.entries.forEach { wallet ->
            WalletCard(
                wallet = wallet,
                line = state.line(wallet),
                state = state,
                locale = locale
            )
        }

        Text(
            text = stringResource(R.string.wallets_transfer),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HazmnyRadii.pill))
                .background(HazmnyColors.NavyPrimary)
                .clickable(onClick = onTransfer)
                .padding(vertical = HazmnySpacing.md)
        )

        if (state.unspecifiedCount > 0) {
            Text(
                text = stringResource(
                    R.string.wallets_unspecified,
                    formatNumber(state.unspecifiedCount),
                    formatPiastres(state.unspecifiedPiastres)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.padding(horizontal = HazmnySpacing.xs)
            )
        }

        if (state.hasCutOff) {
            Text(
                text = stringResource(R.string.wallets_opening_edit),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyHues.Blue.base,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenOpening)
                    .padding(vertical = HazmnySpacing.xs)
            )
        }

        Text(
            text = stringResource(R.string.wallets_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HazmnySpacing.sm, vertical = HazmnySpacing.xs)
        )
        Spacer(Modifier.height(HazmnySpacing.xxl))
    }
}

@Composable
private fun TotalHero(state: WalletsUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(HazmnyColors.NavyPrimary)
            .padding(HazmnySpacing.lg),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = stringResource(R.string.wallets_total),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stringResource(R.string.egp),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(bottom = HazmnySpacing.xs, end = HazmnySpacing.xxs)
            )
            Text(
                text = formatPiastres(state.totalPiastres),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Text(
            text = stringResource(R.string.wallets_total_hint),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.75f)
        )
    }
}

/**
 * سطر الجسر: فلوس الأظرف مش كلها في جيبه. الرقم التالت هو الفرق بين الاتنين، وده اللي
 * بيمنع إن «متبقي الأظرف» يبان كأنه كاش في إيده.
 */
@Composable
private fun BridgeLine(state: WalletsUiState) {
    Text(
        text = stringResource(
            R.string.wallets_bridge,
            formatPiastres(state.envelopeRemainingPiastres),
            formatPiastres(state.cashPiastres),
            formatPiastres(state.bridgePiastres)
        ),
        style = MaterialTheme.typography.bodySmall,
        color = HazmnyHues.Navy.deep,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.chip))
            .background(HazmnyHues.Navy.tint)
            .padding(HazmnySpacing.sm)
    )
}

@Composable
private fun WalletCard(
    wallet: Wallet,
    line: WalletLine?,
    state: WalletsUiState,
    locale: Locale
) {
    val piastres = line?.piastres ?: 0L
    val hue = when (wallet) {
        Wallet.CASH -> HazmnyHues.Green
        Wallet.BANK -> HazmnyHues.Blue
        Wallet.CARD -> HazmnyHues.Slate
    }
    val lastMovement = state.lastMovements[wallet]
    val caption = when (wallet) {
        Wallet.CASH -> if (lastMovement != null) {
            stringResource(
                R.string.wallets_last_movement,
                lastMovement.description,
                formatPiastres(lastMovement.piastres),
                formatDayMonth(lastMovement.date, locale)
            ) + " · " + stringResource(
                R.string.wallets_cash_caption,
                formatPiastres(line?.inPiastres ?: 0L),
                formatPiastres(line?.outPiastres ?: 0L)
            )
        } else {
            stringResource(
                R.string.wallets_cash_caption,
                formatPiastres(line?.inPiastres ?: 0L),
                formatPiastres(line?.outPiastres ?: 0L)
            )
        }
        Wallet.BANK -> if (lastMovement != null) {
            stringResource(
                R.string.wallets_last_movement,
                lastMovement.description,
                formatPiastres(lastMovement.piastres),
                formatDayMonth(lastMovement.date, locale)
            )
        } else if (state.salaryPiastres > 0L) {
            stringResource(
                R.string.wallets_bank_caption,
                formatPiastres(state.salaryPiastres),
                formatNumber(state.payday)
            )
        } else {
            stringResource(R.string.wallets_bank_caption_empty)
        }
        Wallet.CARD -> {
            val available = state.cardAvailablePiastres
            val limit = state.cardLimitPiastres
            if (available != null && limit != null) {
                stringResource(
                    R.string.wallets_card_caption,
                    formatPiastres(state.cardDuePiastres),
                    formatPiastres(available),
                    formatPiastres(limit)
                )
            } else {
                stringResource(
                    R.string.wallets_card_caption_no_limit,
                    formatPiastres(state.cardDuePiastres)
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(HazmnyColors.SurfaceWhite)
            .padding(HazmnySpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(hue.tint),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = walletMark(wallet),
                color = hue.deep,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(HazmnySpacing.sm))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                text = walletName(wallet),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Text(
            // علامة السالب بتتزحلق لآخر الرقم في التخطيط العربي، والـLRM قبلها
            // بتخلّيها في أول الرقم زي أي رقم سالب في الدنيا.
            text = if (piastres < 0L) "\u200E" + formatPiastres(piastres) else formatPiastres(piastres),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (piastres < 0L) HazmnyHues.Red.deep else hue.deep
        )
    }
}

@Composable
private fun walletName(wallet: Wallet): String = when (wallet) {
    Wallet.CASH -> stringResource(R.string.wallet_cash)
    Wallet.BANK -> stringResource(R.string.wallet_bank)
    Wallet.CARD -> stringResource(R.string.wallet_card)
}

private fun walletMark(wallet: Wallet): String = when (wallet) {
    Wallet.CASH -> "ك"
    Wallet.BANK -> "ب"
    Wallet.CARD -> "ك"
}

/** تحويل بين محفظتين: بيحرّك فلوس، ومش مصروف، فمابيلمسش أي ظرف. */
@Composable
private fun TransferDialog(
    onDismiss: () -> Unit,
    onSave: (Wallet, Wallet, Long, String?) -> Unit
) {
    var from by remember { mutableStateOf(Wallet.CASH) }
    var to by remember { mutableStateOf(Wallet.BANK) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wallets_transfer)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)) {
                Text(stringResource(R.string.wallets_transfer_from), color = HazmnyColors.TextSecondary)
                WalletChoices(selected = from, onSelect = { from = it })
                Text(stringResource(R.string.wallets_transfer_to), color = HazmnyColors.TextSecondary)
                WalletChoices(selected = to, onSelect = { to = it })
                TextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.wallets_transfer_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = HazmnyColors.PressedOverlay,
                        unfocusedContainerColor = HazmnyColors.PressedOverlay
                    )
                )
                error?.let {
                    Text(it, color = HazmnyHues.Red.deep, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val piastres = parseAmount(amount)
                when {
                    from == to -> error = "اختار محفظتين مختلفتين"
                    piastres <= 0L -> error = "اكتب مبلغ أكبر من صفر"
                    else -> onSave(from, to, piastres, null)
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun WalletChoices(selected: Wallet, onSelect: (Wallet) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
        Wallet.entries.forEach { wallet ->
            val isSelected = wallet == selected
            Text(
                text = walletName(wallet),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) Color.White else HazmnyColors.TextPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(HazmnyRadii.chip))
                    .background(if (isSelected) HazmnyColors.NavyPrimary else HazmnyColors.PressedOverlay)
                    .clickable { onSelect(wallet) }
                    .padding(horizontal = HazmnySpacing.sm, vertical = HazmnySpacing.xs)
            )
        }
    }
}

/**
 * أرصدة البداية: الرقم اللي كان في كل محفظة يوم ما بدأ يستخدم التطبيق. تاريخ واحد
 * للثلاثة، والحركة اللي بتاريخه أو أقدم جوّه الرقم، واللي بعده بتحرّكه.
 */
@Composable
private fun OpeningDialog(
    state: WalletsUiState,
    onDismiss: () -> Unit,
    onSave: (Map<Wallet, Long>) -> Unit
) {
    val initial = Wallet.entries.associateWith { wallet ->
        val line = state.line(wallet)
        if (state.hasCutOff && line != null) formatPiastres(line.openingPiastres).replace(",", "") else ""
    }
    var values by remember { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wallets_opening_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)) {
                Text(
                    text = stringResource(R.string.wallets_opening_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = HazmnyColors.TextSecondary
                )
                Wallet.entries.forEach { wallet ->
                    TextField(
                        value = values[wallet] ?: "",
                        onValueChange = { values = values + (wallet to it) },
                        label = { Text(walletName(wallet)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = HazmnyColors.PressedOverlay,
                            unfocusedContainerColor = HazmnyColors.PressedOverlay
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(Wallet.entries.associateWith { parseAmount(values[it] ?: "") })
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** "1,250.50" أو "1250" → قروش. أي حاجة مش رقم بترجع صفر، والرسالة بتقول. */
internal fun parseAmount(text: String): Long {
    val cleaned = text.replace(",", "").replace("٫", ".").trim()
    val value = cleaned.toDoubleOrNull() ?: return 0L
    if (value <= 0.0) return 0L
    return (value * 100).roundToLong()
}
