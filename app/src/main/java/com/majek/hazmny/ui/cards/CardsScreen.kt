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
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnyRadii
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
 * Everything the الكروت screen shows, in one value.
 *
 * It is a state of its own rather than five values read inside the screen for the same
 * reason the other screens have one: the layout can be drawn and measured in a test with
 * figures it is given, instead of opening a database to find some.
 */
data class CardsUiState(
    val isLoading: Boolean = false,
    val cardId: Long? = null,
    val cardName: String? = null,
    val lastFour: String? = null,
    val limitPiastres: Long? = null,
    val spentPiastres: Long = 0L,
    val billsPiastres: Long = 0L,
    val monthlyInstallmentsPiastres: Long = 0L,
    val remainingInstallmentsPiastres: Long = 0L
)

/** الكروت: the card he spends from, its ceiling when he sets one, and the bills on it. */
@Composable
fun CardsRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(CardsUiState(isLoading = true)) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        withContext(Dispatchers.IO) {
            val month = repository.getLatestMonth()
            // The same summary the strip on الرئيسية reads: one source, so the two surfaces
            // cannot show two different cards.
            val summary = month?.let { repository.getCardSummary(it.id) }
            state = CardsUiState(
                isLoading = false,
                cardId = summary?.card?.id,
                cardName = summary?.card?.name,
                lastFour = summary?.card?.lastFour,
                limitPiastres = summary?.card?.limitPiastres,
                spentPiastres = summary?.usedThisMonthPiastres ?: 0L,
                billsPiastres = month?.let { repository.getCardBills(it.id) } ?: 0L,
                monthlyInstallmentsPiastres = summary?.installmentsMonthlyPiastres ?: 0L,
                remainingInstallmentsPiastres = summary?.installmentsRemainingPiastres ?: 0L
            )
        }
    }

    CardsScreen(
        state = state,
        onBack = onBack,
        onEdit = { editing = true }
    )

    if (editing) {
        CardEditDialog(
            name = state.cardName,
            lastFour = state.lastFour,
            limitPiastres = state.limitPiastres,
            onDismiss = { editing = false },
            onSave = { name, lastFour, limitText ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        repository.saveCard(
                            id = state.cardId,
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

/**
 * الكروت as it is drawn: one column, three blocks, one radius and one padding across all
 * three, and the figures on fixed slots so a longer number never moves the caption.
 *
 * He reaches it from the كارت المشتريات strip on الرئيسية. Nothing here is guessed: a card
 * with no ceiling says so instead of drawing an empty bar.
 */
@Composable
fun CardsScreen(
    state: CardsUiState,
    onBack: () -> Unit = {},
    onEdit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    Column(
        modifier = modifier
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
                    .padding(horizontal = HazmnySpacing.sm, vertical = HazmnySpacing.xs)
            )
        }

        // The face: the one strong element on the screen, the same gradient as the anchor.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(CardFaceHeight)
                .clip(shape)
                .background(HazmnyStyle.AnchorGradient)
                // The tag sits outside the padding so it measures the whole block: a tag after
                // the padding measures only the content inside it.
                .testTag("card-face")
                .padding(HazmnySpacing.md),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = state.cardName ?: stringResource(R.string.cards_none),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SurfaceWhite,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.testTag("card-face-name")
            )
            Column {
                // The digits read left to right even in an Arabic line, so they are wrapped
                // in the left-to-right marks rather than left to the bidi algorithm.
                Text(
                    text = "\u200E•••• ${state.lastFour ?: "----"}\u200E",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                    color = SurfaceWhite
                )
                Spacer(Modifier.height(HazmnySpacing.xxs))
                Text(
                    text = state.limitPiastres?.let {
                        stringResource(R.string.card_strip_limit, formatPiastres(it))
                    } ?: stringResource(R.string.card_strip_no_limit),
                    style = MaterialTheme.typography.labelSmall,
                    color = SurfaceWhite.copy(alpha = 0.85f)
                )
            }
        }

        // The two figures الرئيسية carries as well, from the same summary.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SurfaceWhite)
                .testTag("card-installments")
                .padding(HazmnySpacing.md),
            verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
        ) {
            FigureRow(
                label = stringResource(R.string.installments_monthly),
                value = formatPiastres(state.monthlyInstallmentsPiastres),
                valueTag = "card-monthly-value"
            )
            FigureRow(
                label = stringResource(R.string.installments_remaining),
                value = formatPiastres(state.remainingInstallmentsPiastres),
                valueTag = "card-remaining-value"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SurfaceWhite)
                .testTag("card-spent")
                .padding(HazmnySpacing.md)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                MoneyText(
                    text = formatPiastres(state.spentPiastres),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = HazmnyHues.Violet.deep,
                    modifier = Modifier.testTag("card-spent-value")
                )
                Spacer(Modifier.width(HazmnySpacing.xs))
                // The caption keeps a line of its own whether or not the figure beside it is
                // long: it sits in a fixed slot, bottom-aligned with the money.
                Box(
                    modifier = Modifier
                        .height(CaptionSlot)
                        .padding(bottom = HazmnySpacing.xxs),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = stringResource(R.string.cards_spent_this_month),
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(HazmnySpacing.xs))
            Text(
                text = stringResource(R.string.card_strip_bills, formatPiastres(state.billsPiastres)),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            val limit = state.limitPiastres
            if (limit != null && limit > 0L) {
                Spacer(Modifier.height(HazmnySpacing.sm))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BarHeight)
                        .clip(CircleShape)
                        .background(HazmnyColors.AppBackground)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(
                                (state.spentPiastres.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                            )
                            .height(BarHeight)
                            .clip(CircleShape)
                            .background(HazmnyHues.Violet.base)
                    )
                }
                Spacer(Modifier.height(HazmnySpacing.xs))
                Text(
                    text = stringResource(
                        R.string.card_strip_available,
                        formatPiastres((limit - state.spentPiastres).coerceAtLeast(0L))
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
                .clickable(onClick = onEdit)
                .padding(horizontal = HazmnySpacing.md, vertical = HazmnySpacing.sm)
                .testTag("card-edit")
        )

        Text(
            text = stringResource(R.string.cards_hint),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
    }
}

/**
 * One figure and its name. Both rows on the card share this shape, so the two values start at
 * the same edge and sit on the same baseline as each other.
 */
@Composable
private fun FigureRow(label: String, value: String, valueTag: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FigureRowHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        MoneyText(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier.testTag(valueTag)
        )
    }
}

/** The card face's height: tall enough for a name and the digits, the same on every phone. */
private val CardFaceHeight = 172.dp

/** One caption line. Fixed, so the money beside it never moves. */
private val CaptionSlot = 20.dp

/** The row a figure and its name sit in, both rows the same height. */
private val FigureRowHeight = 28.dp

/** The ceiling bar. */
private val BarHeight = 8.dp

/** His card's name, its last four digits and its ceiling - three fields, nothing else. */
@Composable
private fun CardEditDialog(
    name: String?,
    lastFour: String?,
    limitPiastres: Long?,
    onDismiss: () -> Unit,
    onSave: (name: String, lastFour: String?, limitText: String) -> Unit
) {
    var nameText by remember { mutableStateOf(name.orEmpty()) }
    var lastFourText by remember { mutableStateOf(lastFour.orEmpty()) }
    var limitText by remember {
        mutableStateOf(
            limitPiastres?.let { piastres ->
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
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text(stringResource(R.string.cards_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("card-name-field"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                TextField(
                    value = lastFourText,
                    onValueChange = { typed -> lastFourText = typed.filter { it.isDigit() }.take(4) },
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
                    value = limitText,
                    onValueChange = { limitText = it },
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
                onClick = {
                    onSave(nameText, lastFourText.takeIf { it.isNotBlank() }, limitText)
                },
                modifier = Modifier.testTag("card-save")
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
