package com.majek.hazmny.ui.extra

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.components.UndoBar
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.MoneyText
import java.util.Locale

/**
 * Screen 7 — المصاريف الإضافية. Expenses paid out of the month's leftover, with what is
 * left of that leftover after them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtraScreen(
    state: ExtraUiState,
    locale: Locale,
    onRetry: () -> Unit = {},
    onAdd: () -> Unit = {},
    onOpen: (Long) -> Unit = {},
    onDismissSheet: () -> Unit = {},
    onDescriptionChange: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onSave: () -> Unit = {},
    onDelete: (Long) -> Unit = {},
    onUndoDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
        when {
            state.isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            state.hasError -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.error_occurred),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HazmnyColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            }

            !state.hasMonth -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_month_yet),
                    style = MaterialTheme.typography.bodyLarge,
                    color = HazmnyColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = FabInsets.Margin,
                    end = FabInsets.Margin,
                    top = 8.dp,
                    bottom = FabInsets.ListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) {
                        Text(
                            text = stringResource(R.string.extra_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = HazmnyColors.TextPrimary
                        )
                        Text(
                            text = formatMonthYear(state.month, state.year, locale),
                            style = MaterialTheme.typography.bodySmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
                item { SummaryCard(state) }
                if (state.rows.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.extra_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(state.rows, key = { it.id }) { row ->
                        ExtraCard(
                            row = row,
                            enabled = !state.isMonthClosed,
                            onClick = { onOpen(row.id) }
                        )
                    }
                }
                if (!state.isMonthClosed) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(HazmnyColors.NavyPrimary.copy(alpha = 0.08f))
                                .clickable(onClick = onAdd)
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = HazmnyColors.NavyPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.extra_add),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HazmnyColors.NavyPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.isSheetOpen) {
            ModalBottomSheet(
                onDismissRequest = onDismissSheet,
                containerColor = HazmnyColors.SurfaceWhite,
                dragHandle = null
            ) {
                ExtraSheetSurface(
                    state = state,
                    onDismiss = onDismissSheet,
                    onDescriptionChange = onDescriptionChange,
                    onAmountChange = onAmountChange,
                    onSave = onSave,
                    onDelete = onDelete
                )
            }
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
private fun SummaryCard(state: ExtraUiState) {
    val remainingColor = when {
        state.remainingPiastres < 0L -> HazmnyColors.RedAlert
        else -> Color.White
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.HeroRadius))
            .background(HazmnyStyle.AnchorGradient)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.extra_remaining),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f)
        )
        MoneyText(
            text = formatPiastres(state.remainingPiastres),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = remainingColor
        )
        Text(
            text = stringResource(R.string.extra_spent) + " " + formatPiastres(state.spentPiastres) +
                "  ·  " + stringResource(R.string.extra_available) + " " +
                formatPiastres(state.availablePiastres),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f)
        )
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f)
        )
    }
}

@Composable
private fun ExtraCard(row: ExtraRow, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.description,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = HazmnyColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        MoneyText(
            text = formatPiastres(row.amountPiastres),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = HazmnyColors.TextPrimary
        )
    }
}

/** The sheet, drawn on its own so a still can render it without the sheet host. */
@Composable
fun ExtraSheetSurface(
    state: ExtraUiState,
    onDismiss: () -> Unit,
    onDescriptionChange: (String) -> Unit,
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
                    if (state.isCreating) R.string.extra_new else R.string.extra_edit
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
        SheetField(
            value = state.descriptionText,
            onValueChange = onDescriptionChange,
            label = stringResource(R.string.extra_description)
        )
        Spacer(Modifier.height(10.dp))
        SheetField(
            value = state.amountText,
            onValueChange = onAmountChange,
            label = stringResource(R.string.obligation_amount),
            numeric = true,
            isError = state.sheetError
        )
        if (state.sheetError) {
            Text(
                text = stringResource(R.string.extra_error),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.RedAlert,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(HazmnyColors.NavyPrimary)
                .clickable(onClick = onSave)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.save),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
        if (!state.isCreating) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable { state.editingExtraId?.let(onDelete) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.extra_delete),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.RedAlert
                )
            }
        }
    }
}

@Composable
private fun SheetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    numeric: Boolean = false,
    isError: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        isError = isError,
        keyboardOptions = if (numeric) {
            KeyboardOptions(keyboardType = KeyboardType.Number)
        } else {
            KeyboardOptions.Default
        },
        shape = RoundedCornerShape(HazmnyStyle.CardRadius),
        label = { Text(label) },
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = HazmnyColors.AppBackground,
            unfocusedContainerColor = HazmnyColors.AppBackground
        )
    )
}
