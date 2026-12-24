package com.majek.hazmny.ui.cards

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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.majek.hazmny.R
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.database.entities.Card
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.monthsetup.parsePiastres
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.MoneyText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * الكروت: the card he spends from, its ceiling when he sets one, what went on it this month
 * and the bills due on it. Nothing here is guessed - a card with no ceiling says so.
 *
 * He reaches it from the كارت المشتريات strip on الرئيسية.
 */
@Composable
fun CardsRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val scope = rememberCoroutineScope()
    var card by remember { mutableStateOf<Card?>(null) }
    var spent by remember { mutableLongStateOf(0L) }
    var bills by remember { mutableLongStateOf(0L) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    var monthlyInstallments by remember { mutableLongStateOf(0L) }
    var remainingInstallments by remember { mutableLongStateOf(0L) }

    LaunchedEffect(reload) {
        withContext(Dispatchers.IO) {
            val month = repository.getLatestMonth()
            // The same summary the strip on الرئيسية reads: one source, so the two surfaces
            // cannot show two different cards.
            val summary = month?.let { repository.getCardSummary(it.id) }
            card = summary?.card
            spent = summary?.usedThisMonthPiastres ?: 0L
            bills = month?.let { repository.getCardBills(it.id) } ?: 0L
            monthlyInstallments = summary?.installmentsMonthlyPiastres ?: 0L
            remainingInstallments = summary?.installmentsRemainingPiastres ?: 0L
        }
    }

    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(HazmnySpacing.screen),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.cards_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.back),
                style = MaterialTheme.typography.labelLarge,
                color = HazmnyColors.BlueAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onBack)
                    .padding(horizontal = HazmnySpacing.sm, vertical = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(shape)
                .background(HazmnyStyle.AnchorGradient)
                .padding(HazmnySpacing.md)
                .testTag("card-face"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = card?.name ?: stringResource(R.string.cards_none),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SurfaceWhite
            )
            Column {
                Text(
                    text = "•••• ${card?.lastFour ?: "----"}",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                    color = SurfaceWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (card?.limitPiastres != null) {
                        stringResource(R.string.card_strip_limit, formatPiastres(card?.limitPiastres ?: 0L))
                    } else {
                        stringResource(R.string.card_strip_no_limit)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SurfaceWhite.copy(alpha = 0.85f)
                )
            }
        }

        // The two figures الرئيسية now carries as well, from the same summary: what the
        // installments take every month and what is left of them all.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SurfaceWhite)
                .padding(HazmnySpacing.md)
                .testTag("card-installments"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.installments_monthly),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                MoneyText(
                    text = formatPiastres(monthlyInstallments),
                    style = MaterialTheme.typography.titleMedium,
                    color = HazmnyColors.TextPrimary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.installments_remaining),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                MoneyText(
                    text = formatPiastres(remainingInstallments),
                    style = MaterialTheme.typography.titleMedium,
                    color = HazmnyColors.TextPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SurfaceWhite)
                .padding(HazmnySpacing.md)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                MoneyText(
                    text = formatPiastres(spent),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = HazmnyHues.Violet.deep
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cards_spent_this_month),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.card_strip_bills, formatPiastres(bills)),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            val limit = card?.limitPiastres
            if (limit != null && limit > 0L) {
                Spacer(Modifier.height(HazmnySpacing.sm))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(HazmnyColors.AppBackground)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((spent.toFloat() / limit.toFloat()).coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(HazmnyHues.Violet.base)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.card_strip_available,
                        formatPiastres((limit - spent).coerceAtLeast(0L))
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
        }

        Text(
            text = stringResource(R.string.cards_edit),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = HazmnyColors.BlueAccent,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(HazmnyHues.Blue.tint)
                .clickable { editing = true }
                .padding(horizontal = HazmnySpacing.md, vertical = 10.dp)
                .testTag("card-edit")
        )

        Text(
            text = stringResource(R.string.cards_hint),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
    }

    if (editing) {
        CardEditDialog(
            card = card,
            onDismiss = { editing = false },
            onSave = { name, lastFour, limitText ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        repository.saveCard(
                            id = card?.id,
                            name = name,
                            lastFour = lastFour,
                            limitPiastres = if (limitText.isBlank()) null else parsePiastres(limitText)
                        )
                    }
                    editing = false
                    reload++
                }
            }
        )
    }
}

/** His card's name, its last four digits and its ceiling - three fields, nothing else. */
@Composable
private fun CardEditDialog(
    card: Card?,
    onDismiss: () -> Unit,
    onSave: (name: String, lastFour: String?, limitText: String) -> Unit
) {
    var name by remember { mutableStateOf(card?.name.orEmpty()) }
    var lastFour by remember { mutableStateOf(card?.lastFour.orEmpty()) }
    var limit by remember {
        mutableStateOf(
            card?.limitPiastres?.let { piastres ->
                if (piastres % 100L == 0L) (piastres / 100L).toString()
                else String.format("%.2f", piastres / 100.0)
            }.orEmpty()
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cards_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.cards_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("card-name-field"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                TextField(
                    value = lastFour,
                    onValueChange = { typed -> lastFour = typed.filter { it.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.cards_last_four)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("card-last-four-field"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                TextField(
                    value = limit,
                    onValueChange = { limit = it },
                    label = { Text(stringResource(R.string.cards_limit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("card-limit-field"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, lastFour.takeIf { it.isNotBlank() }, limit) },
                modifier = Modifier.testTag("card-save")
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
