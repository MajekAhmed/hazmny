package com.majek.hazmny.ui.envelopedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.envelopes.EnvelopeEditSheet
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.components.UndoBar
import com.majek.hazmny.ui.format.formatDayMonth
import com.majek.hazmny.ui.format.formatNumber
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.MoneyText
import com.majek.hazmny.ui.style.PaidSwitch
import java.util.Locale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable

/**
 * Screen 4 — تفاصيل الظرف: the envelope's balance on a navy card, then every
 * expense inside it. Tapping a card in الأظرف leads here.
 */
@Composable
fun EnvelopeDetailScreen(
    state: EnvelopeDetailUiState,
    locale: Locale,
    onAddExpense: () -> Unit = {},
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
    onAddItem: () -> Unit = {},
    onItemClick: (Long) -> Unit = {},
    onToggleItemPaid: (Long) -> Unit = {},
    /** «مسدد» على بند متكرر: بيتكتب على صف الشهر، مش على التعريف. */
    onToggleRecurringPaid: (Long) -> Unit = {},
    onDismissItemSheet: () -> Unit = {},
    onItemNameChange: (String) -> Unit = {},
    onItemAmountChange: (String) -> Unit = {},
    onSaveItem: () -> Unit = {},
    onDeleteItem: (Long) -> Unit = {},
    onUndoDelete: () -> Unit = {},
    // One expense: its own sheet, where it can be removed from the app at all.
    onExpenseClick: (Long) -> Unit = {},
    onDismissExpenseSheet: () -> Unit = {},
    onDeleteExpense: (Long) -> Unit = {},
    // The envelope's own settings, edited here through the same sheet الأظرف uses.
    onEditEnvelope: () -> Unit = {},
    onDismissEditSheet: () -> Unit = {},
    onEditNameChange: (String) -> Unit = {},
    onEditIconSelect: (String?) -> Unit = {},
    onEditColorSelect: (String?) -> Unit = {},
    onEditKindSelect: (String) -> Unit = {},
    onEditAmountChange: (String) -> Unit = {},
    onUseItemSum: () -> Unit = {},
    onSaveEdit: () -> Unit = {},
    onDeleteEnvelope: () -> Unit = {},
    // تسوية: he counted what is left, and the difference goes in as its own row.
    onReconcile: () -> Unit = {},
    onDismissReconcile: () -> Unit = {},
    onReconcileAmountChange: (String) -> Unit = {},
    onSaveReconcile: () -> Unit = {},
    /** «كمّل الفرق من المتاح»: الظرف الناقص بيتغطّى من المتاح بقرار منه. */
    onCoverShortfall: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> Centered {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                state.hasError -> Centered {
                    Text(
                        text = stringResource(R.string.error_occurred),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HazmnyColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }

                !state.hasEnvelope -> Centered {
                    Text(
                        text = stringResource(R.string.no_data),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HazmnyColors.TextSecondary
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("envelope-detail-list"),
                    contentPadding = PaddingValues(
                        start = FabInsets.Margin,
                        end = FabInsets.Margin,
                        bottom = FabInsets.ListBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        DetailHeader(state = state, locale = locale, onEdit = onEditEnvelope)
                    }
                    item {
                        BalanceCard(state = state, onReconcile = onReconcile)
                    }
                    if (state.shortfallPiastres > 0L && !state.isMonthClosed) {
                        item {
                            ShortfallRow(
                                shortfallPiastres = state.shortfallPiastres,
                                availablePiastres = state.availablePiastres,
                                onCover = onCoverShortfall
                            )
                        }
                    }
                    // ببنود envelopes show their بنود; a variable one has none by design.
                    if (state.showsItems) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.items_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HazmnyColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            val itemsCount = state.items.size + state.recurringItems.size
                            if (itemsCount > 0) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.items_count,
                                        itemsCount,
                                        formatNumber(itemsCount)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HazmnyColors.TextSecondary
                                )
                            }
                        }
                    }
                    if (state.items.isEmpty() && state.recurringItems.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.items_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HazmnyColors.TextSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp)
                            )
                        }
                    } else {
                        // البنود المتكررة الأول: دي اللي ماجيك بيدخل الظرف عشانها كل شهر.
                        items(state.recurringItems, key = { "recurring-" + it.id }) { item ->
                            RecurringItemCard(
                                name = item.name,
                                amountPiastres = item.amountPiastres,
                                isPaid = item.isPaid,
                                enabled = !state.isMonthClosed,
                                onTogglePaid = { onToggleRecurringPaid(item.id) }
                            )
                        }
                        items(state.items, key = { "item-" + it.id }) { item ->
                            ItemCard(
                                item = item,
                                enabled = !state.isMonthClosed,
                                onClick = { onItemClick(item.id) },
                                onTogglePaid = { onToggleItemPaid(item.id) }
                            )
                        }
                    }
                    if (!state.isMonthClosed) {
                        item {
                            AddItemPill(onClick = onAddItem)
                        }
                    }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.detail_expenses),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HazmnyColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.detail_operations,
                                    state.entries.size,
                                    formatNumber(state.entries.size)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = HazmnyColors.TextSecondary
                            )
                        }
                    }
                    if (state.sortedEntries.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.detail_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HazmnyColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(state.sortedEntries, key = { it.id }) { expense ->
                            ExpenseCard(
                                expense = expense,
                                locale = locale,
                                onClick = { onExpenseClick(expense.id) }
                            )
                        }
                    }
                }
            }
        }

        // A closed month takes no new expenses, so the button that adds one is not offered:
        // a button that silently refuses to save is worse than no button.
        if (state.hasEnvelope && !state.isMonthClosed && !state.isLoading) {
            ExtendedFloatingActionButton(
                onClick = onAddExpense,
                containerColor = HazmnyColors.BlueAccent,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(FabInsets.Margin),
                // The merged button carries no text of its own, so a screen reader (and any
                // UI test) saw an unnamed button. The icon names it.
                icon = {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(R.string.add_expense)
                    )
                },
                text = { Text(stringResource(R.string.add_expense)) }
            )
        }

        if (state.isEditSheetOpen) {
            EnvelopeEditSheet(
                state = state.editSheetState,
                onDismiss = onDismissEditSheet,
                onNameChange = onEditNameChange,
                onIconSelect = onEditIconSelect,
                onColorSelect = onEditColorSelect,
                onKindSelect = onEditKindSelect,
                onAmountChange = onEditAmountChange,
                onUseItemSum = onUseItemSum,
                onSave = onSaveEdit,
                onDelete = { onDeleteEnvelope() }
            )
        }
        if (state.isItemSheetOpen) {
            ItemSheet(
                state = state,
                onDismiss = onDismissItemSheet,
                onNameChange = onItemNameChange,
                onAmountChange = onItemAmountChange,
                onSave = onSaveItem,
                onDelete = onDeleteItem
            )
        }
        if (state.isReconcileOpen) {
            ReconcileDialog(
                state = state,
                onAmountChange = onReconcileAmountChange,
                onSave = onSaveReconcile,
                onDismiss = onDismissReconcile
            )
        }
        if (state.isExpenseSheetOpen) {
            ExpenseSheet(
                state = state,
                onDismiss = onDismissExpenseSheet,
                onDelete = onDeleteExpense
            )
        }
        UndoBar(
            undo = state.undo,
            onUndo = onUndoDelete,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = FabInsets.Margin,
                    end = FabInsets.Margin,
                    bottom = FabInsets.ListBottomPadding
                )
        )
    }
}

@Composable
private fun DetailHeader(
    state: EnvelopeDetailUiState,
    locale: Locale,
    onEdit: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The envelope's name is the bar's title now, so this line carries only the month.
        Text(
            text = formatMonthYear(state.month, state.year, locale),
            style = MaterialTheme.typography.bodySmall,
            color = HazmnyColors.TextSecondary,
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp)
        )
        // Its name, icon, colour and kind live on الأظرف; they belong here too, so the
        // envelope can be changed from inside itself.
        if (!state.isMonthClosed) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onEdit)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("envelope-edit"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = HazmnyColors.NavyPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.edit_envelope),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BalanceCard(
    state: EnvelopeDetailUiState,
    onReconcile: () -> Unit = {}
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 3.dp, shape = shape, clip = false)
            .clip(shape)
            .background(HazmnyStyle.AnchorGradient)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.remaining_balance),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        MoneyText(
            text = formatPiastres(state.remainingPiastres),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.detail_allocated) + " " +
                    formatPiastres(state.allocatedPiastres),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
            Text(
                text = "  ·  ",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.5f)
            )
            Text(
                text = stringResource(R.string.detail_spent) + " " +
                    formatPiastres(state.spentPiastres),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
        // العدد الحقيقي في إيده مش زي اللي في التطبيق؟ «تسوية» بتسجل الفرق بدل ما يفتكر
        // كل حركة. مقفولة في الشهر المقفول زي أي كتابة تانية.
        if (!state.isMonthClosed) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.detail_reconcile),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .clickable(onClick = onReconcile)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("envelope-reconcile")
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            if (state.progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(state.progress)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun ExpenseCard(expense: ExpenseRow, locale: Locale, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = shape, clip = false)
            .clip(shape)
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // A spend he typed has no category to infer an icon from, so it gets the one icon
        // that means "money went out" rather than a letter standing in for an icon.
        IconTile(icon = Icons.Rounded.Receipt, color = HazmnyColors.TextSecondary)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.description,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = formatDayMonth(expense.date, locale),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        MoneyText(
            text = formatPiastres(expense.amountPiastres),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = HazmnyColors.RedAlert
        )
    }
}

/**
 * One بند: its name and value, with the paid mark as a pill on the trailing edge.
 * Tapping the pill flips the mark; tapping the rest of the row edits the بند.
 */
@Composable
private fun ItemCard(
    item: ItemRow,
    enabled: Boolean,
    onClick: () -> Unit,
    onTogglePaid: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = shape, clip = false)
            .clip(shape)
            .background(HazmnyColors.SurfaceWhite)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            MoneyText(
                text = formatPiastres(item.amountPiastres),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        PaidSwitch(
            isPaid = item.isPaid,
            enabled = enabled,
            onToggle = onTogglePaid
        )
    }
}

/**
 * بند متكرر: زي كارت البند بالظبط، وبفرق واحد — شيب صغير «كل شهر» بيقول إنه مش بند
 * الشهر ده لوحده، وإنه بيتولد تاني الشهر الجاي غير مدفوع.
 */
@Composable
private fun RecurringItemCard(
    name: String,
    amountPiastres: Long,
    isPaid: Boolean,
    enabled: Boolean,
    onTogglePaid: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = shape, clip = false)
            .clip(shape)
            .background(HazmnyColors.SurfaceWhite)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.item_recurring),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.BlueAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HazmnyColors.OnlineLight)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            MoneyText(
                text = formatPiastres(amountPiastres),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        PaidSwitch(isPaid = isPaid, enabled = enabled, onToggle = onTogglePaid)
    }
}

/**
 * الظرف ناقص: بنوده أكتر من مخصصاته.
 *
 * مفيش فلوس بتتنقل لوحدها — السطر بيقول الرقم، والزرار هو اللي بيغطّي الفرق من المتاح.
 * ولو المتاح نفسه مش كفاية، الزرار بيتقفل والشاشة بتقول يعمل إيه.
 */
@Composable
private fun ShortfallRow(
    shortfallPiastres: Long,
    availablePiastres: Long,
    onCover: () -> Unit
) {
    val canCover = availablePiastres >= shortfallPiastres
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HazmnyColors.RemainingLight)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("envelope-shortfall")
    ) {
        Text(
            text = stringResource(
                R.string.envelope_shortfall,
                formatPiastres(shortfallPiastres)
            ),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.Amber
        )
        Text(
            text = if (canCover) {
                stringResource(R.string.envelope_shortfall_cover_hint)
            } else {
                stringResource(R.string.envelope_shortfall_no_available)
            },
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        if (canCover) {
            TextButton(
                onClick = onCover,
                modifier = Modifier.testTag("cover-shortfall")
            ) {
                Text(stringResource(R.string.envelope_cover_shortfall))
            }
        }
    }
}

/** The إضافة بند pill, same shape as إضافة ظرف on the envelopes screen. */
@Composable
private fun AddItemPill(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HazmnyColors.OnlineLight)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = HazmnyColors.BlueAccent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.item_add),
            style = MaterialTheme.typography.labelLarge,
            color = HazmnyColors.BlueAccent
        )
    }
}

/** Add or edit one بند: name, value, save, and delete when it already exists. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemSheet(
    state: EnvelopeDetailUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(
            topStart = HazmnyStyle.HeroRadius,
            topEnd = HazmnyStyle.HeroRadius
        )
    ) {
        ItemSheetSurface(
            state = state,
            onDismiss = onDismiss,
            onNameChange = onNameChange,
            onAmountChange = onAmountChange,
            onSave = onSave,
            onDelete = onDelete
        )
    }
}

/** The بند sheet's surface, split out so a still can render it without a dialog. */
@Composable
internal fun ItemSheetSurface(
    state: EnvelopeDetailUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 10.dp, bottom = 12.dp)
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HazmnyColors.Disabled)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    if (state.isCreatingItem) R.string.item_new_title else R.string.item_edit_title
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.cancel),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        TextField(
            value = state.itemNameText,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(HazmnyStyle.CardRadius),
            label = { Text(stringResource(R.string.item_name)) },
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = HazmnyColors.AppBackground,
                unfocusedContainerColor = HazmnyColors.AppBackground
            )
        )
        Spacer(Modifier.height(10.dp))
        TextField(
            value = state.itemAmountText,
            onValueChange = onAmountChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = state.itemError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(HazmnyStyle.CardRadius),
            label = { Text(stringResource(R.string.item_amount)) },
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = HazmnyColors.AppBackground,
                unfocusedContainerColor = HazmnyColors.AppBackground
            )
        )
        if (state.itemError) {
            Text(
                text = stringResource(R.string.item_amount_required),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.RedAlert,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(HazmnyColors.NavyPrimary)
                .clickable(onClick = onSave)
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.save),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
        if (!state.isCreatingItem) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable { state.editingItemId?.let(onDelete) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.item_delete),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.RedAlert
                )
            }
        }
    }
}

/**
 * One expense on its own sheet: what it was for, how much, and when. The delete lives here
 * because an expense has no other way out of the app, and a wrong entry he cannot remove
 * would sit in his envelope for good.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseSheet(
    state: EnvelopeDetailUiState,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val expense = state.editingExpense ?: return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(
            topStart = HazmnyStyle.HeroRadius,
            topEnd = HazmnyStyle.HeroRadius
        )
    ) {
        ExpenseSheetSurface(expense = expense, onDismiss = onDismiss, onDelete = onDelete)
    }
}

/** The expense sheet's surface, split out so a still can render it without a dialog. */
@Composable
internal fun ExpenseSheetSurface(
    expense: ExpenseRow,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 10.dp, bottom = 12.dp)
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HazmnyColors.Disabled)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.expense_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.cancel),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = expense.description,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MoneyText(
                text = formatPiastres(expense.amountPiastres),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = HazmnyColors.RedAlert
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatDayMonth(expense.date, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable { onDelete(expense.id) }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.expense_delete),
                style = MaterialTheme.typography.labelLarge,
                color = HazmnyColors.RedAlert
            )
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        content()
    }
}

/**
 * تسوية: he types what he actually counted. The app writes the difference as its own row,
 * so nothing recorded is rewritten and the balance matches the money in his hand again.
 */
@Composable
private fun ReconcileDialog(
    state: EnvelopeDetailUiState,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reconcile_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.reconcile_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                TextField(
                    value = state.reconcileAmountText,
                    onValueChange = onAmountChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reconcile-amount"),
                    singleLine = true,
                    isError = state.reconcileError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text(stringResource(R.string.reconcile_hint)) },
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = HazmnyColors.AppBackground,
                        unfocusedContainerColor = HazmnyColors.AppBackground
                    )
                )
                if (state.reconcileError) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.reconcile_error),
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.RedAlert
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(stringResource(R.string.reconcile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_transaction_close))
            }
        }
    )
}
