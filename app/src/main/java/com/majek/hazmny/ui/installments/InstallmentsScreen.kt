package com.majek.hazmny.ui.installments

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import com.majek.hazmny.ui.style.PickerField
import java.time.LocalDate
import java.util.Locale

/**
 * Screen 6 — كارت المشتريات. The installments still running: what each one takes a
 * month, and how many months are left on it before it ends on its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsScreen(
    state: InstallmentsUiState,
    locale: Locale,
    onRetry: () -> Unit = {},
    onAdd: () -> Unit = {},
    onOpen: (Long) -> Unit = {},
    onDismissSheet: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onMonthsChange: (String) -> Unit = {},
    onStartMonthChange: (Int, Int) -> Unit = { _, _ -> },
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

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = FabInsets.ListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.installments),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = HazmnyColors.TextPrimary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                item { TotalCard(state) }
                if (state.rows.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.installments_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                }
                items(state.rows, key = { it.id }) { row ->
                    InstallmentCard(row = row, onClick = { onOpen(row.id) })
                }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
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
                                text = stringResource(R.string.installment_add),
                                style = MaterialTheme.typography.labelLarge,
                                color = HazmnyColors.NavyPrimary
                            )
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
                InstallmentSheetSurface(
                    state = state,
                    locale = locale,
                    onDismiss = onDismissSheet,
                    onNameChange = onNameChange,
                    onAmountChange = onAmountChange,
                    onMonthsChange = onMonthsChange,
                    onStartMonthChange = onStartMonthChange,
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
private fun TotalCard(state: InstallmentsUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.HeroRadius))
            .background(HazmnyStyle.AnchorGradient)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.installments_monthly),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f)
        )
        MoneyText(
            text = formatPiastres(state.monthlyTotalPiastres),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = stringResource(R.string.installments_remaining) + " " +
                formatPiastres(state.remainingTotalPiastres),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun InstallmentCard(row: InstallmentRow, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HazmnyColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.installment_months_left,
                        row.monthsRemaining.toString(),
                        row.totalMonths.toString()
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
            MoneyText(
                text = formatPiastres(row.monthlyPiastres),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = HazmnyColors.TextPrimary
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { row.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = HazmnyColors.NavyPrimary,
            trackColor = HazmnyColors.AppBackground
        )
    }
}

/** The installment sheet, drawn on its own so a still can render it without the sheet host. */
@Composable
fun InstallmentSheetSurface(
    state: InstallmentsUiState,
    locale: Locale,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onMonthsChange: (String) -> Unit,
    onStartMonthChange: (Int, Int) -> Unit,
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
                    if (state.isCreating) R.string.installment_new else R.string.installment_edit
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
        // الحقول في منطقة ليها أقصى ارتفاع وبتتسكرول، و«حفظ» و«حذف القسط» تحتها على طول.
        // الارتفاع هنا محسوب عشان مجموع الشيت كله يفضل جوه الشاشة: العنوان + الحقول +
        // «حفظ» + «حذف القسط». بـ320dp الشيت كان لسه بيطلع أطول من الشاشة والزرارين تحت
        // الحافة، فالحقول بقيت 150dp (بتتسكرول) والأزرار ظاهرة دايمًا.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 150.dp)
                .verticalScroll(rememberScrollState())
        ) {
        SheetField(
            value = state.nameText,
            onValueChange = onNameChange,
            label = stringResource(R.string.obligation_name)
        )
        Spacer(Modifier.height(10.dp))
        SheetField(
            value = state.amountText,
            onValueChange = onAmountChange,
            label = stringResource(R.string.obligation_amount),
            numeric = true,
            isError = state.sheetError
        )
        Spacer(Modifier.height(10.dp))
        // The start month is what makes an existing plan enterable: without it every
        // installment would start counting from the month it was typed in.
        // من مرساة الشهر المفتوح، مش من أول الشهر الميلادي: أول اختيار لازم يطابق
        // الشهر اللي الشيت فاتح عليه، وإلا الشهر المختار مايبقاش في القايمة.
        val monthOptions = (0 until 25).map {
            state.anchor.minusMonths(it.toLong())
        }
        val startLabel = if (state.startMonth in 1..12) {
            formatMonthYear(state.startMonth, state.startYear, locale)
        } else {
            ""
        }
        PickerField(
            value = startLabel,
            onSelect = { chosen ->
                monthOptions
                    .firstOrNull { formatMonthYear(it.monthValue, it.year, locale) == chosen }
                    ?.let { onStartMonthChange(it.year, it.monthValue) }
            },
            label = stringResource(R.string.installment_start),
            emptyLabel = stringResource(R.string.installment_start_empty),
            options = monthOptions.map { formatMonthYear(it.monthValue, it.year, locale) },
            testTag = "installment-start"
        )
        Spacer(Modifier.height(10.dp))
        SheetField(
            value = state.monthsText,
            onValueChange = onMonthsChange,
            label = stringResource(R.string.installment_months),
            numeric = true,
            isError = state.sheetError
        )
        val monthsEntered = state.monthsText.trim().toIntOrNull()
        if (monthsEntered != null && monthsEntered in 1..120 && state.startMonth in 1..12) {
            val end = LocalDate.of(state.startYear, state.startMonth, 1)
                .plusMonths((monthsEntered - 1).toLong())
            Text(
                text = stringResource(
                    R.string.installment_ends,
                    formatMonthYear(end.monthValue, end.year, locale)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (state.sheetError) {
            Text(
                text = stringResource(R.string.installment_error),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.RedAlert,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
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
                    .clickable { state.editingInstallmentId?.let(onDelete) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.installment_delete),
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
