package com.majek.hazmny.ui.income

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.majek.hazmny.R
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyElevation
import com.majek.hazmny.theme.HazmnyRadii
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.preview.PreviewMonth
import java.util.Locale

/** مصادر الدخل on a screen, wired to its ViewModel. */
@Composable
fun IncomeRoute(locale: Locale) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: IncomeViewModel = viewModel(factory = IncomeViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    IncomeScreen(
        state = state,
        locale = locale,
        onAdd = viewModel::openAdd,
        onEdit = viewModel::openEdit,
        onRemove = viewModel::remove,
        onDismissSheet = viewModel::dismissSheet,
        onNameChange = viewModel::onNameChange,
        onAmountChange = viewModel::onAmountChange,
        onSave = viewModel::save
    )
}

/**
 * The month's income, source by source. The salary row is always there and cannot be
 * renamed or removed; the sources he adds are his to change, and every amount is the
 * month's own row, so the total here is the total the hero shows.
 */
@Composable
fun IncomeScreen(
    state: IncomeUiState,
    locale: Locale,
    onAdd: () -> Unit,
    onEdit: (IncomeRowUi) -> Unit,
    onRemove: (Long) -> Unit,
    onDismissSheet: () -> Unit,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    // No early returns here. A composable that returns before its content leaves
    // Compose's group stack unbalanced, and the recomposition that follows the data
    // arriving (loading to loaded) dies at endRoot with IndexOutOfBoundsException.
    // That is the crash he hit on this screen. One structure, always closed.
    if (state.isLoading || !state.hasMonth) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (state.isLoading) {
                CircularProgressIndicator(color = HazmnyColors.NavyPrimary)
            } else {
                Text(
                    text = stringResource(R.string.income_no_month),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary
                )
            }
        }
    } else {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = HazmnySpacing.md,
            end = HazmnySpacing.md,
            top = HazmnySpacing.md,
            bottom = HazmnySpacing.xl
        ),
        verticalArrangement = Arrangement.spacedBy(HazmnySpacing.sm)
    ) {
        item {
            IncomeTotalCard(state = state, locale = locale)
        }
        items(state.rows, key = { it.incomeSourceId }) { row ->
            IncomeRowCard(
                row = row,
                onEdit = { onEdit(row) },
                onRemove = { onRemove(row.incomeSourceId) },
                canChange = !state.isMonthClosed
            )
        }
        item {
            AddSourceButton(enabled = !state.isMonthClosed, onClick = onAdd)
        }
    }

    if (state.sheet.isOpen) {
        IncomeSheet(
            state = state.sheet,
            onNameChange = onNameChange,
            onAmountChange = onAmountChange,
            onSave = onSave,
            onDismiss = onDismissSheet
        )
    }
    }
}

@Composable
private fun IncomeTotalCard(state: IncomeUiState, locale: Locale) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(HazmnyColors.NavyPrimary)
            .padding(HazmnySpacing.md)
    ) {
        Text(
            text = formatMonthYear(state.month, state.year, locale),
            style = MaterialTheme.typography.labelMedium,
            color = SurfaceWhite.copy(alpha = 0.75f)
        )
        Spacer(Modifier.height(HazmnySpacing.xs))
        Text(
            text = stringResource(R.string.income_total),
            style = MaterialTheme.typography.labelLarge,
            color = SurfaceWhite.copy(alpha = 0.85f)
        )
        Spacer(Modifier.height(HazmnySpacing.xs))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = formatPiastres(state.totalPiastres),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = SurfaceWhite
            )
            Spacer(Modifier.width(HazmnySpacing.xs))
            Text(
                text = stringResource(R.string.income_currency),
                style = MaterialTheme.typography.titleSmall,
                color = SurfaceWhite.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun IncomeRowCard(
    row: IncomeRowUi,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    canChange: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(HazmnyElevation.card, RoundedCornerShape(HazmnyRadii.card))
            .clip(RoundedCornerShape(HazmnyRadii.card))
            .background(SurfaceWhite)
            .padding(horizontal = HazmnySpacing.md, vertical = HazmnySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                if (row.isSalary) {
                    Spacer(Modifier.width(HazmnySpacing.xs))
                    Text(
                        text = stringResource(R.string.income_fixed),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HazmnyColors.AppBackground)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = formatPiastres(row.amountPiastres),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = HazmnyColors.NavyPrimary
            )
        }
        if (canChange) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.income_edit),
                    tint = HazmnyColors.TextSecondary
                )
            }
            if (!row.isSalary) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("income-delete")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.income_delete),
                        tint = HazmnyColors.RedAlert
                    )
                }
            }
        }
    }
}

@Composable
private fun AddSourceButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (enabled) HazmnyColors.NavyPrimary else HazmnyColors.NavyPrimary.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.income_add),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SurfaceWhite
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncomeSheet(
    state: IncomeSheetState,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HazmnySpacing.md)
                .padding(top = HazmnySpacing.sm, bottom = HazmnySpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(HazmnyColors.TextSecondary.copy(alpha = 0.3f))
            )
            Spacer(Modifier.height(HazmnySpacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        if (state.editingId == null) R.string.income_add else R.string.income_edit_title
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.add_transaction_close),
                        tint = HazmnyColors.TextSecondary
                    )
                }
            }
            if (!state.isSalaryRow) {
                Spacer(Modifier.height(HazmnySpacing.xs))
                TextField(
                    value = state.nameText,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.income_name_hint)) },
                    shape = RoundedCornerShape(18.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = HazmnyColors.AppBackground,
                        unfocusedContainerColor = HazmnyColors.AppBackground
                    )
                )
            }
            Spacer(Modifier.height(HazmnySpacing.sm))
            TextField(
                value = state.amountText,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text(stringResource(R.string.income_amount_hint)) },
                shape = RoundedCornerShape(18.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = HazmnyColors.AppBackground,
                    unfocusedContainerColor = HazmnyColors.AppBackground
                )
            )
            if (state.showError) {
                Spacer(Modifier.height(HazmnySpacing.xs))
                Text(
                    text = stringResource(R.string.income_error),
                    style = MaterialTheme.typography.labelMedium,
                    color = HazmnyColors.RedAlert
                )
            }
            Spacer(Modifier.height(HazmnySpacing.md))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        if (state.canSave) HazmnyColors.NavyPrimary
                        else HazmnyColors.NavyPrimary.copy(alpha = 0.35f)
                    )
                    .clickable(enabled = state.canSave, onClick = onSave),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.income_save),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
            }
        }
    }
}

/**
 * The still: the month's income exactly as the shared fixture has it, so the hero and this
 * page cannot show two different totals.
 */
val IncomePreviewState = IncomeUiState(
    isLoading = false,
    hasMonth = true,
    month = PreviewMonth.month,
    year = PreviewMonth.year,
    rows = PreviewMonth.incomeSources.map {
        IncomeRowUi(
            incomeSourceId = it.id,
            name = it.name,
            amountPiastres = it.amountPiastres,
            isSalary = it.isSalary
        )
    }
)
