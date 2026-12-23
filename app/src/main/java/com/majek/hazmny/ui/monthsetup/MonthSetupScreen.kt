package com.majek.hazmny.ui.monthsetup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.majek.hazmny.R
import com.majek.hazmny.theme.BlueAccent
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.NavyPrimary
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.MoneyText
import com.majek.hazmny.theme.RedAlert
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.motion.pressable
import com.majek.hazmny.ui.format.formatNumber
import com.majek.hazmny.ui.format.formatPiastres
import java.util.Locale

/**
 * Screen 2 — إعداد الشهر. Stateless: the ViewModel owns the numbers, this file
 * draws them, which also lets the screenshot test render it without a database.
 */
@Composable
fun MonthSetupScreen(
    state: MonthSetupUiState,
    onSalaryChange: (String) -> Unit,
    onPaydayChange: (Int) -> Unit,
    onPaydayStep: (Int) -> Unit,
    onAllocationChange: (Long, String) -> Unit,
    onCopyPrevious: () -> Unit,
    onStartMonth: () -> Unit,
    onRetry: () -> Unit,
    onCarryOverChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
    onAddEnvelope: () -> Unit = {},
    onEditEnvelope: (Long) -> Unit = {},
    onEnvelopeNameChange: (String) -> Unit = {},
    onSaveEnvelope: () -> Unit = {},
    onDeleteEnvelope: (Long) -> Unit = {},
    onDismissEnvelopeSheet: () -> Unit = {}
) {
    when {
        state.isLoading -> Column(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = BlueAccent)
        }

        state.hasError -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.error_occurred),
                color = RedAlert,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRetry) {
                Text(text = stringResource(R.string.retry), color = BlueAccent)
            }
        }

        else -> MonthSetupContent(
            state = state,
            onSalaryChange = onSalaryChange,
            onPaydayChange = onPaydayChange,
            onPaydayStep = onPaydayStep,
            onAllocationChange = onAllocationChange,
            onCopyPrevious = onCopyPrevious,
            onStartMonth = onStartMonth,
            onCarryOverChange = onCarryOverChange,
            locale = locale,
            modifier = modifier,
            onAddEnvelope = onAddEnvelope,
            onEditEnvelope = onEditEnvelope,
            onEnvelopeNameChange = onEnvelopeNameChange,
            onSaveEnvelope = onSaveEnvelope,
            onDeleteEnvelope = onDeleteEnvelope,
            onDismissEnvelopeSheet = onDismissEnvelopeSheet
        )
    }
}

@Composable
private fun MonthSetupContent(
    state: MonthSetupUiState,
    onSalaryChange: (String) -> Unit,
    onPaydayChange: (Int) -> Unit,
    onPaydayStep: (Int) -> Unit,
    onAllocationChange: (Long, String) -> Unit,
    onCopyPrevious: () -> Unit,
    onStartMonth: () -> Unit,
    onCarryOverChange: (Boolean) -> Unit = {},
    locale: Locale,
    modifier: Modifier = Modifier,
    onAddEnvelope: () -> Unit = {},
    onEditEnvelope: (Long) -> Unit = {},
    onEnvelopeNameChange: (String) -> Unit = {},
    onSaveEnvelope: () -> Unit = {},
    onDeleteEnvelope: (Long) -> Unit = {},
    onDismissEnvelopeSheet: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.month_setup_title),
            style = MaterialTheme.typography.headlineMedium,
            color = HazmnyColors.TextPrimary
        )
        Text(
            text = stringResource(
                R.string.month_setup_for,
                formatMonthYear(state.label.monthValue, state.label.year, locale)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = HazmnyColors.TextSecondary
        )
        Text(
            text = stringResource(R.string.month_setup_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )

        Spacer(Modifier.height(16.dp))
        SalaryCard(state = state, onSalaryChange = onSalaryChange)

        Spacer(Modifier.height(12.dp))
        PaydayCard(state = state, onPaydayStep = onPaydayStep)

        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            text = stringResource(R.string.copy_from_previous),
            onClick = onCopyPrevious
        )

        // ترحيل الفايض: سويتش هو اللي بيقرر، والافتراضي مقفول. مقفول = الشهر الجديد
        // بيبدأ بمخصص الشهر اللي فات بالحرف زي ما كان.
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceWhite)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("carry-over-row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.carry_over_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Text(
                    text = stringResource(R.string.carry_over_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = HazmnyColors.TextSecondary
                )
            }
            Switch(
                checked = state.carryOver,
                onCheckedChange = onCarryOverChange,
                modifier = Modifier.testTag("carry-over-switch")
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.envelope_allocation),
                style = MaterialTheme.typography.titleLarge,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            MoneyText(
                text = stringResource(
                    R.string.total_amount,
                    formatPiastres(state.totalAllocatedPiastres)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }

        // What is still unallocated, next to the total: the number he needs before
        // committing the month. Over-allocation is stated, not silently allowed.
        val unallocated = state.salaryPiastres - state.totalAllocatedPiastres
        if (state.salaryPiastres > 0L) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(
                        if (unallocated >= 0L) R.string.unallocated_remaining
                        else R.string.over_allocated
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unallocated >= 0L) HazmnyColors.TextSecondary else RedAlert
                )
                Spacer(modifier = Modifier.width(4.dp))
                MoneyText(
                    text = formatPiastres(if (unallocated >= 0L) unallocated else -unallocated),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unallocated >= 0L) HazmnyColors.TextPrimary else RedAlert
                )
            }
        }

        // The envelopes themselves are managed here too: he is deciding what this month's
        // money goes into, and being sent to another screen to add one is a detour that also
        // loses whatever he had already typed.
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onAddEnvelope,
                modifier = Modifier.testTag("month-setup-add-envelope")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = BlueAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.add_envelope),
                    style = MaterialTheme.typography.labelLarge,
                    color = BlueAccent
                )
            }
        }
        if (state.envelopes.isEmpty()) {
            Text(
                text = stringResource(R.string.month_setup_no_envelopes),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        state.envelopes.forEach { envelope ->
            AllocationRow(
                envelope = envelope,
                onAmountChange = { text -> onAllocationChange(envelope.envelopeId, text) },
                onEdit = { onEditEnvelope(envelope.envelopeId) }
            )
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(12.dp))
        if (state.showSalaryError) {
            Text(
                text = stringResource(R.string.salary_required),
                color = RedAlert,
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(Modifier.height(8.dp))
        }

        PrimaryButton(
            text = stringResource(R.string.start_month),
            enabled = state.canStart,
            loading = state.isSaving,
            onClick = onStartMonth
        )
        Spacer(Modifier.height(24.dp))

        if (state.isEnvelopeSheetOpen) {
            Dialog(onDismissRequest = onDismissEnvelopeSheet) {
                EnvelopeNameDialog(
                    name = state.envelopeNameText,
                    isEditing = state.editingEnvelopeId != null,
                    hasError = state.envelopeNameError,
                    isSaving = state.isEnvelopeSaving,
                    onNameChange = onEnvelopeNameChange,
                    onSave = onSaveEnvelope,
                    onDelete = {
                        state.editingEnvelopeId?.let(onDeleteEnvelope)
                    },
                    onDismiss = onDismissEnvelopeSheet
                )
            }
        }
    }
}

@Composable
private fun SalaryCard(state: MonthSetupUiState, onSalaryChange: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .padding(14.dp)
    ) {
        // The currency lives in the field's label, once, instead of floating at the
        // far edge with a gap between it and the figure.
        TextField(
            value = state.salaryText,
            onValueChange = onSalaryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = state.showSalaryError,
            shape = RoundedCornerShape(14.dp),
            label = {
                Text(
                    text = stringResource(R.string.salary_label_with_currency),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
            colors = moneyFieldColors()
        )
        // If the salary is typed down after the allocations are set, the over-allocation
        // shows directly under the field being edited, so it cannot be scrolled past.
        val unallocated = state.salaryPiastres - state.totalAllocatedPiastres
        if (state.salaryPiastres > 0L && unallocated < 0L) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.over_allocated) + " " + formatPiastres(-unallocated),
                color = RedAlert,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun PaydayCard(state: MonthSetupUiState, onPaydayStep: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.salary_day),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
            Text(
                text = state.payday.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = HazmnyColors.TextPrimary
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(
                R.string.payday_range,
                formatNumber(PAYDAY_OPTIONS.first()),
                formatNumber(PAYDAY_OPTIONS.last())
            ),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        Spacer(Modifier.width(8.dp))
        StepButton(
            icon = Icons.Filled.Remove,
            enabled = true,
            onClick = { onPaydayStep(-1) }
        )
        Spacer(Modifier.width(4.dp))
        StepButton(
            icon = Icons.Filled.Add,
            enabled = true,
            onClick = { onPaydayStep(1) }
        )
    }
}

@Composable
private fun StepButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(HazmnyColors.OnlineLight)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = NavyPrimary)
    }
}

@Composable
private fun AllocationRow(
    envelope: EnvelopeAllocationUi,
    onAmountChange: (String) -> Unit,
    onEdit: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = envelope.name,
            style = MaterialTheme.typography.titleLarge,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onEdit)
                .padding(vertical = 4.dp, horizontal = 2.dp)
        )
        Spacer(Modifier.weight(1f))
        TextField(
            value = envelope.amountText,
            onValueChange = onAmountChange,
            modifier = Modifier.width(120.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = moneyFieldColors(),
            placeholder = {
                Text(
                    text = "0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary
                )
            }
        )
    }
}

/** Adding an envelope, or renaming one, without leaving the month he is setting up. */
@Composable
private fun EnvelopeNameDialog(
    name: String,
    isEditing: Boolean,
    hasError: Boolean,
    isSaving: Boolean = false,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HazmnyStyle.CardRadius),
        color = SurfaceWhite,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(
                start = 20.dp,
                end = 20.dp,
                top = 20.dp,
                bottom = 6.dp
            )
        ) {
            Text(
                text = stringResource(
                    if (isEditing) R.string.envelope_rename else R.string.add_envelope
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = name,
                onValueChange = onNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("month-envelope-name"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.envelope_name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HazmnyColors.TextSecondary
                    )
                },
                colors = moneyFieldColors()
            )
            if (hasError) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.envelope_name_required),
                    style = MaterialTheme.typography.labelSmall,
                    color = RedAlert
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditing) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("month-envelope-delete")
                    ) {
                        Text(
                            text = stringResource(R.string.delete),
                            style = MaterialTheme.typography.labelLarge,
                            color = RedAlert
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = HazmnyColors.TextSecondary
                    )
                }
                TextButton(
                    onClick = onSave,
                    enabled = !isSaving,
                    modifier = Modifier.testTag("month-envelope-save")
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        color = NavyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** The numbers of the approved design: 8,500 salary, payday 25, four envelopes. */
val MonthSetupPreviewState = MonthSetupUiState(
    isLoading = false,
    month = 12,
    year = 2026,
    salaryText = "8,500",
    payday = 25,
    envelopes = listOf(
        EnvelopeAllocationUi(1L, "ظرف مصروف البيت", "3,000"),
        EnvelopeAllocationUi(2L, "ظرف التعليم", "1,550"),
        EnvelopeAllocationUi(3L, "ظرف المواصلات", "500"),
        EnvelopeAllocationUi(4L, "ظرف المرافق", "300")
    )
)

/** Filled pill field: no underline, soft grey surface (DESIGN-MOTION.md §3). */
@Composable
private fun moneyFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = HazmnyColors.AppBackground,
    unfocusedContainerColor = HazmnyColors.AppBackground,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = RedAlert,
    focusedTextColor = HazmnyColors.TextPrimary,
    unfocusedTextColor = HazmnyColors.TextPrimary
)

/** Primary action: full-width, spring press scale, no ripple. */
@Composable
private fun PrimaryButton(text: String, enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) BlueAccent else HazmnyColors.Disabled)
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = SurfaceWhite,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text,
                color = SurfaceWhite,
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

/** Secondary action: outlined, same press feel. */
@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(HazmnyStyle.tint(BlueAccent, 0.10f))
            .border(1.dp, BlueAccent.copy(alpha = 0.35f), CircleShape)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = BlueAccent,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
