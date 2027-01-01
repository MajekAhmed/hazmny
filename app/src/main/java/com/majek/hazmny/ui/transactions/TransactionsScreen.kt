package com.majek.hazmny.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.preview.PreviewMonth
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.MoneyText
import com.majek.hazmny.ui.style.envelopeVisuals
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * المعاملات: every spend in the month, with three chips that narrow it to the envelope
 * spends or to the extras. The rows are the same shape as the dashboard's, so a spend
 * looks the same wherever it appears.
 */
@Composable
fun TransactionsScreen(
    state: TransactionsUiState,
    onFilterChange: (TransactionFilter) -> Unit,
    onOpenMonths: () -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale("ar"),
    onQueryChange: (String) -> Unit = {},
    /** الضغط على أي حركة بيفتح تعديلها. */
    onEdit: (TransactionRow) -> Unit = {},
    onEditDescription: (String) -> Unit = {},
    onEditAmount: (String) -> Unit = {},
    onSaveEdit: () -> Unit = {},
    onDismissEdit: () -> Unit = {}
) {
    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = HazmnyColors.NavyPrimary)
        }
        state.hasError -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.transactions_error),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        !state.hasMonth -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.transactions_no_month),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        else -> Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen, vertical = HazmnySpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    // Searching reaches past the month he is in, so the month's name there
                    // would claim the results are its own. It says what the list is instead.
                    text = if (state.query.isNotBlank()) {
                        stringResource(R.string.transactions_search_title)
                    } else {
                        state.monthLabel
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenMonths) {
                    Text(
                        text = stringResource(R.string.transactions_full_history),
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.BlueAccent
                    )
                }
            }
            FilterChips(selected = state.filter, onSelect = onFilterChange)
            SearchField(query = state.query, onQueryChange = onQueryChange)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HazmnySpacing.screen, vertical = HazmnySpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.transactions_total),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                MoneyText(
                    text = formatPiastres(state.totalPiastres),
                    style = MaterialTheme.typography.titleMedium,
                    color = HazmnyColors.TextPrimary
                )
            }
            if (state.visibleRows.isEmpty()) {
                Text(
                    text = stringResource(
                        if (state.noSearchResults) R.string.transactions_search_empty
                        else R.string.transactions_empty
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary,
                    modifier = Modifier.padding(HazmnySpacing.screen)
                )
            } else {
                val dayFormat = DateTimeFormatter.ofPattern("d MMMM", locale)
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = HazmnySpacing.screen,
                        end = HazmnySpacing.screen,
                        bottom = HazmnySpacing.xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
                ) {
                    // One month's rows are already named by the title and summed by
                    // الإجمالي above, so the header is drawn only when it adds something: the
                    // rows span months, or he is searching and the results may come from a
                    // month that is not the one he is in.
                    val showMonthHeaders =
                        state.monthGroups.size > 1 || state.query.isNotBlank()
                    state.monthGroups.forEach { group ->
                        if (showMonthHeaders) {
                            item(key = "month-" + group.label) {
                                MonthHeaderRow(group = group)
                            }
                        }
                        items(group.rows, key = { "${it.kind}-${it.id}" }) { row ->
                            TransactionRowCard(
                                row = row,
                                dayFormat = dayFormat,
                                onClick = { onEdit(row) }
                            )
                        }
                    }
                }
            }
            if (state.editing != null) {
                TransactionEditSheet(
                    state = state,
                    onDescriptionChange = onEditDescription,
                    onAmountChange = onEditAmount,
                    onSave = onSaveEdit,
                    onDismiss = onDismissEdit
                )
            }
        }
    }
}

/**
 * شيت تعديل الحركة. الاسم والمبلغ للحركة العادية، والفاتورة الأون لاين بمبلغها بس لأن
 * اسمها ملك الالتزام نفسه مش الشهر ده.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditSheet(
    state: TransactionsUiState,
    onDescriptionChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val row = state.editing ?: return
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceWhite) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.transaction_edit_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary,
                modifier = Modifier.testTag("transaction-edit-title")
            )
            if (row.kind != TransactionKind.Online) {
                OutlinedTextField(
                    value = state.editDescription,
                    onValueChange = onDescriptionChange,
                    label = { Text(stringResource(R.string.transaction_edit_description)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction-edit-description")
                )
            }
            OutlinedTextField(
                value = state.editAmountText,
                onValueChange = onAmountChange,
                label = { Text(stringResource(R.string.transaction_edit_amount)) },
                singleLine = true,
                isError = state.editError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction-edit-amount")
            )
            if (state.editError) {
                Text(
                    text = stringResource(R.string.transaction_edit_error),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.RedAlert,
                    modifier = Modifier.testTag("transaction-edit-error")
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(HazmnyColors.NavyPrimary)
                    .clickable(onClickLabel = "حفظ", onClick = onSave)
                    .padding(vertical = 14.dp)
                    .testTag("transaction-edit-save"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.save),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }
}

/** Three chips, one selected: the row never wraps, so the labels stay short. */
@Composable
private fun FilterChips(selected: TransactionFilter, onSelect: (TransactionFilter) -> Unit) {
    val options = listOf(
        TransactionFilter.All to stringResource(R.string.transactions_filter_all),
        TransactionFilter.Envelopes to stringResource(R.string.transactions_filter_envelopes),
        TransactionFilter.Extras to stringResource(R.string.transactions_filter_extras),
        TransactionFilter.Online to stringResource(R.string.transactions_filter_online)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HazmnySpacing.screen),
        horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
    ) {
        options.forEach { (filter, label) ->
            val isSelected = selected == filter
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(HazmnyRadii.pill))
                    .background(if (isSelected) HazmnyColors.NavyPrimary else SurfaceWhite)
                    .clickable { onSelect(filter) }
                    .padding(horizontal = HazmnySpacing.sm, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) SurfaceWhite else HazmnyColors.TextSecondary
                )
            }
        }
    }
}

/** The month's name over its rows, with what those rows add up to. */
@Composable
private fun MonthHeaderRow(group: TransactionMonthGroup) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = HazmnySpacing.sm, bottom = HazmnySpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = group.label,
            style = MaterialTheme.typography.labelLarge,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${group.rows.size} · " + formatPiastres(group.totalPiastres),
            style = MaterialTheme.typography.labelMedium,
            color = HazmnyColors.TextSecondary
        )
    }
}

@Composable
private fun TransactionRowCard(
    row: TransactionRow,
    dayFormat: DateTimeFormatter,
    onClick: () -> Unit = {}
) {
    val visuals = envelopeVisuals(row.envelopeName ?: "", row.iconKey, row.colorKey)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .clickable(onClickLabel = "تعديل الحركة", onClick = onClick)
            .padding(HazmnySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(
            icon = when (row.kind) {
                TransactionKind.Extra -> Icons.Rounded.AddCircle
                TransactionKind.Online -> Icons.Rounded.ReceiptLong
                // An envelope with no icon of its own gets the same neutral receipt the
                // dashboard uses: a blank tile looks like an icon that failed to load.
                TransactionKind.Envelope -> visuals.first ?: Icons.Rounded.Receipt
            },
            color = when (row.kind) {
                TransactionKind.Extra -> HazmnyHues.Orange.base
                TransactionKind.Online -> HazmnyHues.Blue.base
                TransactionKind.Envelope -> visuals.second
            },
            size = 36.dp,
            radius = 12.dp
        )
        Spacer(Modifier.width(HazmnySpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.description,
                style = MaterialTheme.typography.bodyLarge,
                color = HazmnyColors.TextPrimary,
                maxLines = 1
            )
            Text(
                text = listOfNotNull(
                    row.envelopeName ?: stringResource(
                        if (row.kind == TransactionKind.Online) R.string.transactions_online_label
                        else R.string.transactions_extra_label
                    ),
                    row.date.format(dayFormat)
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary,
                maxLines = 1
            )
        }
        MoneyText(
            text = formatPiastres(row.amountPiastres),
            style = MaterialTheme.typography.titleMedium,
            color = HazmnyColors.TextPrimary
        )
    }
}

/** Preview data for the still: the same rows every other screen's preview reads. */
val TransactionsPreviewState = TransactionsUiState(
    isLoading = false,
    hasMonth = true,
    monthLabel = "نوفمبر 2026",
    filter = TransactionFilter.All,
    rows = PreviewMonth.entries.map { entry ->
        TransactionRow(
            id = entry.id,
            description = entry.description,
            envelopeName = entry.envelopeName,
            date = entry.date,
            amountPiastres = entry.amountPiastres,
            kind = when (entry.kind) {
                PreviewMonth.Kind.Envelope -> TransactionKind.Envelope
                PreviewMonth.Kind.Extra -> TransactionKind.Extra
                PreviewMonth.Kind.Online -> TransactionKind.Online
            }
        )
    }
)

/** The search field: a pill on the page, with the hint in place of an empty box. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val shape = RoundedCornerShape(HazmnyRadii.card)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HazmnySpacing.screen, vertical = HazmnySpacing.xs)
            .clip(shape)
            .background(HazmnyColors.SurfaceWhite)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = HazmnyColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.transactions_search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = HazmnyColors.TextPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.transactions_search_clear),
                tint = HazmnyColors.TextSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}
