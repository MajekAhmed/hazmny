package com.majek.hazmny.ui.online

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.components.UndoBar
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.MoneyText
import com.majek.hazmny.ui.style.PaidSwitch
import com.majek.hazmny.ui.style.PickerField
import java.util.Locale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import com.majek.hazmny.data.reminder.OnlineReminders
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.style.TextOverflow

/**
 * Screen 5 — الأون لاين. Every online obligation that belongs to this month, with
 * its own paid mark: paying it in December says nothing about January.
 */
@Composable
fun OnlineScreen(
    state: OnlineUiState,
    locale: Locale,
    onTogglePaid: (Long) -> Unit = {},
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
    onAddObligation: () -> Unit = {},
    onOpenObligation: (Long) -> Unit = {},
    onDismissSheet: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onCategoryChange: (String) -> Unit = {},
    onToolChange: (String) -> Unit = {},
    onSaveObligation: () -> Unit = {},
    onReminderToggle: () -> Unit = {},
    onEnvelopeChange: (Long?) -> Unit = {},
    onReminderDate: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onReminderTime: (Int, Int) -> Unit = { _, _ -> },
    onDeleteObligation: (Long) -> Unit = {},
    onUndoDelete: () -> Unit = {},
    onOpenInstallments: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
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

            !state.hasMonth -> Centered {
                Text(
                    text = stringResource(R.string.no_month_yet),
                    style = MaterialTheme.typography.bodyLarge,
                    color = HazmnyColors.TextSecondary
                )
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("online-list"),
                contentPadding = PaddingValues(
                    start = FabInsets.Margin,
                    end = FabInsets.Margin,
                    bottom = FabInsets.ListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) {
                        Text(
                            text = stringResource(R.string.online),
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
                // كارت الملخص بيتكلم عن اللي لسه بره الأظرف بس: الباقي بيتدفع من جوه ظرفه.
                if (state.outsideRows.isNotEmpty()) {
                    item { SummaryCard(state) }
                }
                if (state.decisions.isNotEmpty()) {
                    item { MergeDecisionCard(state.decisions) }
                }
                item {
                    InstallmentsEntryCard(
                        count = state.installmentCount,
                        monthlyPiastres = state.installmentMonthlyPiastres,
                        onClick = onOpenInstallments
                    )
                }
                if (state.rows.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.online_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(state.rows, key = { it.paymentId }) { row ->
                        OnlineCard(
                            row = row,
                            enabled = !state.isMonthClosed,
                            onClick = { onOpenObligation(row.obligationId) },
                            onTogglePaid = { onTogglePaid(row.paymentId) }
                        )
                    }
                    if (!state.isMonthClosed) {
                        item { AddObligationPill(onClick = onAddObligation) }
                    }
                }
            }
        }

        if (state.isSheetOpen) {
            ObligationSheet(
                state = state,
                onDismiss = onDismissSheet,
                onNameChange = onNameChange,
                onAmountChange = onAmountChange,
                onCategoryChange = onCategoryChange,
                onToolChange = onToolChange,
                onSave = onSaveObligation,
                onReminderToggle = onReminderToggle,
                onEnvelopeChange = onEnvelopeChange,
                onReminderDate = onReminderDate,
                onReminderTime = onReminderTime,
                onDelete = onDeleteObligation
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

/**
 * «محتاج قرار»: فاتورة أون لاين اسمها زي بند جوه ظرف، والمبلغ مختلف.
 *
 * التطبيق سابها زي ما هي ومغيّرش رقم من نفسه — السطر بيقول الرقمين والقرار لماجيك.
 * بتظهر بس لما يكون فيه اختلاف، فالشهر اللي كل حاجة فيه متطابقة بيفضل زي الديزاين.
 */
@Composable
private fun MergeDecisionCard(decisions: List<MergeDecisionRow>) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = shape, clip = false)
            .clip(shape)
            .background(HazmnyColors.RemainingLight)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("merge-decisions")
    ) {
        Text(
            text = stringResource(R.string.merge_decision_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HazmnyColors.Amber
        )
        Text(
            text = stringResource(R.string.merge_decision_body),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        decisions.forEach { decision ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = decision.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = stringResource(
                    R.string.merge_decision_online,
                    formatPiastres(decision.onlineAmountPiastres)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            Text(
                text = stringResource(
                    R.string.merge_decision_envelope,
                    decision.envelopeName,
                    formatPiastres(decision.envelopeAmountPiastres)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
        }
    }
}

/** The إضافة التزام pill, same shape as إضافة بند inside an envelope. */
@Composable
private fun AddObligationPill(onClick: () -> Unit) {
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
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.obligation_add),
            style = MaterialTheme.typography.labelLarge,
            color = HazmnyColors.BlueAccent
        )
    }
}

/**
 * Add or edit one online obligation. Same sheet pattern as the بند sheet: drag
 * handle, title, the fields, a navy save pill and a red delete for an existing
 * one. The paid mark is not in here - that belongs to the month, not the
 * obligation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ObligationSheet(
    state: OnlineUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onToolChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
    onReminderToggle: () -> Unit = {},
    onEnvelopeChange: (Long?) -> Unit = {},
    onReminderDate: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onReminderTime: (Int, Int) -> Unit = { _, _ -> }
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(
            topStart = HazmnyStyle.HeroRadius,
            topEnd = HazmnyStyle.HeroRadius
        )
    ) {
        ObligationSheetSurface(
            state = state,
            onDismiss = onDismiss,
            onNameChange = onNameChange,
            onAmountChange = onAmountChange,
            onCategoryChange = onCategoryChange,
            onToolChange = onToolChange,
            onSave = onSave,
            onDelete = onDelete,
            onReminderToggle = onReminderToggle,
            onEnvelopeChange = onEnvelopeChange,
            onReminderDate = onReminderDate,
            onReminderTime = onReminderTime
        )
    }
}

/** The sheet's own surface, split out so a still can render it without a dialog. */
@Composable
internal fun ObligationSheetSurface(
    state: OnlineUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onToolChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onReminderToggle: () -> Unit = {},
    onEnvelopeChange: (Long?) -> Unit = {},
    onReminderDate: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onReminderTime: (Int, Int) -> Unit = { _, _ -> }
) {
    var confirmDelete by remember { mutableStateOf(false) }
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
                    if (state.isCreatingObligation) R.string.obligation_new
                    else R.string.obligation_edit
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
        PickerField(
            value = state.categoryText,
            onSelect = onCategoryChange,
            label = stringResource(R.string.obligation_category),
            emptyLabel = stringResource(R.string.obligation_category_empty),
            options = stringArrayResource(R.array.obligation_categories).toList(),
            testTag = "obligation-category"
        )
        Spacer(Modifier.height(10.dp))
        PickerField(
            value = state.toolText,
            onSelect = onToolChange,
            label = stringResource(R.string.obligation_tool),
            emptyLabel = stringResource(R.string.obligation_tool_empty),
            options = stringArrayResource(R.array.obligation_tools).toList(),
            testTag = "obligation-tool"
        )
        Spacer(Modifier.height(10.dp))
        // الظرف اختياري: قائمة أظرفه، و«من غير ظرف» لو مش عايز يحمّله على ظرف.
        PickerField(
            value = state.envelopeOptions.firstOrNull { it.first == state.envelopeId }?.second ?: "",
            onSelect = { name ->
                onEnvelopeChange(state.envelopeOptions.firstOrNull { it.second == name }?.first)
            },
            label = "الظرف",
            emptyLabel = "من غير ظرف",
            options = state.envelopeOptions.map { it.second },
            testTag = "obligation-envelope"
        )
        Spacer(Modifier.height(10.dp))
        MonthStartReminderSwitch(checked = state.reminderOn, onToggle = onReminderToggle)
        if (state.sheetError) {
            Text(
                text = stringResource(R.string.obligation_required),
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
        if (!state.isCreatingObligation) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable { confirmDelete = true }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.obligation_delete),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.RedAlert
                )
            }
        }
    }

    if (confirmDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(text = "تمسح الالتزام؟") },
            text = {
                Text(
                    text = "هيتشال من الشهور الجاية. اللي اتدفع منه في الشهور اللي فاتت " +
                        "هيفضل في الحركات كتاريخ."
                )
            },
            confirmButton = {
                Text(
                    text = "امسح الالتزام",
                    color = HazmnyColors.RedAlert,
                    modifier = Modifier
                        .clickable {
                            confirmDelete = false
                            state.editingObligationId?.let(onDelete)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("obligation-delete-confirm")
                )
            },
            dismissButton = {
                Text(
                    text = stringResource(R.string.cancel),
                    modifier = Modifier
                        .clickable { confirmDelete = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        )
    }
}

/** «يفكرني أول الشهر»: سويتش واحد، مفعّل افتراضيًا، بدل تاريخ وساعة. */
@Composable
private fun MonthStartReminderSwitch(checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("obligation-month-reminder"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "يفكرني أول الشهر",
                style = MaterialTheme.typography.bodyLarge,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = "يظهر في تذكير أول الشهر",
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = { onToggle() }
        )
    }
}


/**
 * The way into كارت المشتريات. Installments are part of the online obligations
 * (PROJECT.md §3), so the door sits on this screen rather than in the bottom bar.
 */
@Composable
private fun InstallmentsEntryCard(count: Int, monthlyPiastres: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.installments),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HazmnyColors.TextPrimary
            )
            Text(
                text = stringResource(
                    R.string.installments_link_sub,
                    count.toString(),
                    formatPiastres(monthlyPiastres)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.TextSecondary
            )
        }
        Icon(
            imageVector = Icons.Filled.ChevronLeft,
            contentDescription = null,
            tint = HazmnyColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
/**
 * The reminder, under the name and the amount: a switch, and once it is on, the day and
 * the time he picked. Both open the phone's own pickers, and both are shown before saving
 * so he sees the exact moment the notification will come.
 */
@Composable
private fun ReminderSection(
    state: OnlineUiState,
    onToggle: () -> Unit,
    onDate: (Int, Int, Int) -> Unit,
    onTime: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    // The phone only shows a notification once he has allowed it, so the first time he
    // switches the reminder on, the app asks. Either answer, the reminder is still his
    // to set: refusing the permission only keeps the phone quiet, and the switch says so
    // by staying exactly where he put it.
    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onToggle() }
    val moment = state.reminderAtMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.AppBackground)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.obligation_reminder),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.TextPrimary
                )
                Text(
                    text = stringResource(R.string.obligation_reminder_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
            Switch(
                checked = state.reminderOn,
                onCheckedChange = {
                    if (!state.reminderOn && !OnlineReminders.canNotify(context)) {
                        askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onToggle()
                    }
                }
            )
        }
        if (state.reminderOn && moment != null) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReminderPill(
                    label = stringResource(R.string.obligation_reminder_date),
                    value = moment.format(REMINDER_DATE),
                    modifier = Modifier.weight(1f)
                ) {
                    DatePickerDialog(
                        context,
                        { _, year, month, day -> onDate(year, month + 1, day) },
                        moment.year,
                        moment.monthValue - 1,
                        moment.dayOfMonth
                    ).show()
                }
                ReminderPill(
                    label = stringResource(R.string.obligation_reminder_time),
                    value = String.format(Locale.US, "%02d:%02d", moment.hour, moment.minute),
                    modifier = Modifier.weight(1f)
                ) {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onTime(hour, minute) },
                        moment.hour,
                        moment.minute,
                        true
                    ).show()
                }
            }
        }
        if (state.reminderPastError) {
            Text(
                text = stringResource(R.string.obligation_reminder_past),
                style = MaterialTheme.typography.labelSmall,
                color = HazmnyColors.RedAlert,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun ReminderPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = HazmnyColors.TextPrimary
        )
    }
}

private val REMINDER_DATE: DateTimeFormatter = DateTimeFormatter
    .ofPattern("d MMMM yyyy", Locale("ar", "EG"))
    .withDecimalStyle(DecimalStyle.STANDARD)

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

@Composable
private fun SummaryCard(state: OnlineUiState) {
    val shape = RoundedCornerShape(HazmnyStyle.HeroRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HazmnyStyle.AnchorGradient)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.online_remaining),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f)
        )
        MoneyText(
            text = formatPiastres(state.remainingPiastres),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.online_due) + " " + formatPiastres(state.totalDuePiastres),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
            Text(
                text = "  ·  ",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.5f)
            )
            Text(
                text = stringResource(R.string.online_paid) + " " + formatPiastres(state.totalPaidPiastres),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = pluralStringResource(
                R.plurals.online_paid_count,
                state.outsideRows.size,
                state.paidCount,
                state.outsideRows.size
            ),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
        Spacer(Modifier.height(10.dp))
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
private fun OnlineCard(
    row: OnlineRow,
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
                text = row.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoneyText(
                    text = formatPiastres(row.amountPiastres),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary
                )
                row.envelopeName?.let { envelope ->
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = envelope,
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.BlueAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(HazmnyColors.OnlineLight)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        // «مسدد» بتتعلّم من جوه الظرف لما الالتزام يبقى جواه: مصدر واحد للفلوس.
        if (row.envelopeName == null) {
            Spacer(Modifier.width(10.dp))
            PaidSwitch(isPaid = row.isPaid, enabled = enabled, onToggle = onTogglePaid)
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
