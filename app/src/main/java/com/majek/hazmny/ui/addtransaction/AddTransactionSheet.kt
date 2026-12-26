package com.majek.hazmny.ui.addtransaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.majek.hazmny.R
import com.majek.hazmny.data.PaymentMethod
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.prefs.PrefsAddSheetDefaults
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.theme.HazmnyHues
import com.majek.hazmny.theme.HazmnySpacing
import com.majek.hazmny.theme.SurfaceWhite
import com.majek.hazmny.ui.format.formatDayMonth
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.ui.preview.PreviewMonth
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import com.majek.hazmny.ui.style.paymentMethodAccent
import com.majek.hazmny.ui.style.paymentMethodLabel

/** The sheet on top of the screen, wired to its ViewModel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionRoute(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    initialEnvelopeId: Long? = null
) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val defaults = remember(context) { PrefsAddSheetDefaults(context) }
    val viewModel: AddTransactionViewModel =
        viewModel(factory = AddTransactionViewModel.Factory(repository, defaults))
    val state by viewModel.state.collectAsState()

    // الشيت بيتقفل ويتفتح تاني، والـViewModel بيعيش بعده: من غير الإعادة دي القايمة
    // بتفضل زي أول مرة اتفتح فيها — وكانت بتفضل فاضية لو أول فتحة كانت قبل ما الشهر يتعمل.
    LaunchedEffect(Unit) {
        viewModel.load()
        viewModel.refreshToday()
    }

    // The envelope is applied on every open rather than only when the ViewModel is created.
    LaunchedEffect(initialEnvelopeId) {
        if (initialEnvelopeId != null && initialEnvelopeId > 0L) {
            viewModel.preselectEnvelope(initialEnvelopeId)
        }
    }

    LaunchedEffect(state.savedCount) {
        if (state.savedCount > 0) {
            viewModel.consumeSaved()
            onSaved()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        dragHandle = null
    ) {
        AddTransactionSheetContent(
            state = state,
            onAmountChange = viewModel::onAmountChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onTargetChange = viewModel::setTarget,
            onEnvelopeSelect = viewModel::selectEnvelope,
            onPaymentMethodSelect = viewModel::selectPaymentMethod,
            onDateChoice = viewModel::selectDateChoice,
            onDatePicked = viewModel::pickDate,
            onSave = viewModel::save,
            onDismiss = onDismiss
        )
    }
}

/**
 * The sheet's body: an amount, what it was for, and where the money came from. The same
 * sheet writes an envelope entry or an extra expense, which is the whole point of one
 * add action instead of two screens.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheetContent(
    state: AddTransactionUiState,
    onAmountChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onTargetChange: (AddTarget) -> Unit,
    onEnvelopeSelect: (Long) -> Unit,
    onPaymentMethodSelect: (String) -> Unit,
    onDateChoice: (DateChoice) -> Unit = {},
    onDatePicked: (LocalDate) -> Unit = {},
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            // The sheet grew a payment-method row; on a short screen the save button must
            // stay reachable instead of being pushed below the fold.
            .verticalScroll(rememberScrollState())
            .testTag("add-sheet")
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(SurfaceWhite)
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
                text = stringResource(R.string.add_transaction_title),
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
        // مفيش return بدري جوه Column: نفس المسار في كل composition، وإلا الـ group stack
        // بيختل والتطبيق بيقع (IndexOutOfBounds في ComposerImpl.exitGroup).
        if (state.isMonthClosed) {
            Text(
                text = stringResource(R.string.add_transaction_closed),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
        } else {
        Spacer(Modifier.height(HazmnySpacing.xs))
        // The amount and its currency sit in one pill: digits at the start, ج.م next to
        // them, the way every card in the app writes money. A TextField prefix would put
        // the currency before the digits, and a suffix would strand it across the field.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(HazmnyColors.AppBackground)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            // Packed at the start, so the digits sit at the right edge and the currency
            // follows them instead of drifting to the far side of the pill.
            horizontalArrangement = Arrangement.Start
        ) {
            BasicTextField(
                value = state.amountText,
                onValueChange = onAmountChange,
                modifier = Modifier,
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = HazmnyColors.TextPrimary,
                    textDirection = TextDirection.Ltr
                ),
                cursorBrush = SolidColor(HazmnyColors.NavyPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                decorationBox = { inner ->
                    Box {
                        if (state.amountText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.add_transaction_amount_hint),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = HazmnyColors.TextSecondary.copy(alpha = 0.4f)
                            )
                        }
                        inner()
                    }
                }
            )
            Spacer(Modifier.width(HazmnySpacing.xs))
            Text(
                text = stringResource(R.string.add_transaction_currency),
                style = MaterialTheme.typography.titleMedium,
                color = HazmnyColors.TextSecondary
            )
        }
        // «45+30» -> = 75, so he sees what will be saved before he saves it.
        state.amountPreviewPiastres?.let { preview ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.add_transaction_amount_equals,
                    formatPiastres(preview)
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = HazmnyColors.NavyPrimary
            )
        }
        Spacer(Modifier.height(HazmnySpacing.sm))
        TextField(
            value = state.descriptionText,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = { Text(stringResource(R.string.add_transaction_description_hint)) },
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = HazmnyColors.AppBackground,
                unfocusedContainerColor = HazmnyColors.AppBackground
            )
        )
        Spacer(Modifier.height(HazmnySpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)) {
            TargetPill(
                text = stringResource(R.string.add_transaction_from_envelope),
                isSelected = state.target == AddTarget.Envelope,
                onClick = { onTargetChange(AddTarget.Envelope) }
            )
            TargetPill(
                text = stringResource(R.string.add_transaction_outside),
                isSelected = state.target == AddTarget.Extra,
                onClick = { onTargetChange(AddTarget.Extra) }
            )
        }
        if (state.target == AddTarget.Envelope) {
            Spacer(Modifier.height(HazmnySpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs),
                verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
            ) {
                state.envelopes.forEach { envelope ->
                    EnvelopePill(
                        envelope = envelope,
                        isSelected = envelope.monthEnvelopeId == state.selectedEnvelopeId,
                        onClick = { onEnvelopeSelect(envelope.monthEnvelopeId) }
                    )
                }
                // مفيش أظرف في الشهر ده: بنقولها بالكلام بدل ما نسيب مكان فاضي تحت الزرار.
                if (state.envelopes.isEmpty()) {
                    Text(
                        text = "مفيش أظرف في الشهر ده — وزّع الأظرف الأول، أو اختار «بدون ظرف».",
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.TextSecondary,
                        modifier = Modifier.testTag("add-no-envelopes")
                    )
                }
            }
        }
        // How it was paid. Optional on purpose: a spend he does not label is recorded the
        // way it always was, and nothing is guessed for him.
        Spacer(Modifier.height(HazmnySpacing.sm))
        Text(
            text = stringResource(R.string.payment_method_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(HazmnySpacing.xs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs),
            verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
        ) {
            PaymentMethod.ALL.forEach { method ->
                PaymentMethodPill(
                    label = stringResource(paymentMethodLabel(method)),
                    isSelected = state.paymentMethod == method,
                    accent = paymentMethodAccent(method),
                    onClick = { onPaymentMethodSelect(method) },
                    modifier = Modifier.testTag("payment-$method")
                )
            }
        }
        // أي يوم الحركة بتاعته: النهاردة، امبارح، أو يوم اختاره بنفسه.
        Spacer(Modifier.height(HazmnySpacing.sm))
        Text(
            text = stringResource(R.string.add_transaction_date_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = HazmnyColors.TextPrimary
        )
        Spacer(Modifier.height(HazmnySpacing.xs))
        var showDatePicker by remember { mutableStateOf(false) }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(HazmnySpacing.xs),
            verticalArrangement = Arrangement.spacedBy(HazmnySpacing.xs)
        ) {
            DatePill(
                text = stringResource(R.string.add_transaction_date_today),
                isSelected = state.dateChoice == DateChoice.TODAY,
                onClick = { onDateChoice(DateChoice.TODAY) }
            )
            DatePill(
                text = stringResource(R.string.add_transaction_date_yesterday),
                isSelected = state.dateChoice == DateChoice.YESTERDAY,
                enabled = state.canPickYesterday,
                onClick = { onDateChoice(DateChoice.YESTERDAY) }
            )
            DatePill(
                text = if (state.dateChoice == DateChoice.PICKED) {
                    formatDayMonth(state.chosenDate, Locale.forLanguageTag("ar"))
                } else {
                    stringResource(R.string.add_transaction_date_pick)
                },
                isSelected = state.dateChoice == DateChoice.PICKED,
                onClick = { showDatePicker = true }
            )
        }
        if (showDatePicker) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = state.chosenDate
                    .atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli(),
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val date = Instant.ofEpochMilli(utcTimeMillis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        return !date.isAfter(state.today) && !date.isBefore(state.monthStart)
                    }
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDatePicked(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            )
                        }
                        showDatePicker = false
                    }) {
                        Text(stringResource(R.string.add_transaction_date_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.add_transaction_close))
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
        if (state.showError) {
            Spacer(Modifier.height(HazmnySpacing.xs))
            Text(
                text = stringResource(R.string.add_transaction_error),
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
                text = stringResource(R.string.add_transaction_save),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SurfaceWhite
            )
        }
        }
    }
}

@Composable
private fun PaymentMethodPill(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (isSelected) accent.copy(alpha = 0.14f) else HazmnyColors.AppBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) accent else HazmnyColors.TextSecondary
        )
    }
}

@Composable
private fun TargetPill(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) HazmnyColors.NavyPrimary else HazmnyColors.AppBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) SurfaceWhite else HazmnyColors.TextSecondary
        )
    }
}

@Composable
private fun DatePill(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (isSelected) HazmnyColors.NavyPrimary else HazmnyColors.AppBackground
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> SurfaceWhite
                !enabled -> HazmnyColors.TextSecondary.copy(alpha = 0.4f)
                else -> HazmnyColors.TextSecondary
            }
        )
    }
}

@Composable
private fun EnvelopePill(
    envelope: EnvelopeChoiceUi,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isSelected) HazmnyColors.NavyPrimary.copy(alpha = 0.08f)
                else HazmnyColors.AppBackground
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = envelope.name.removePrefix("ظرف "),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) HazmnyColors.NavyPrimary else HazmnyColors.TextPrimary
        )
        Text(
            text = stringResource(
                R.string.add_transaction_remaining,
                formatPiastres(envelope.remainingPiastres)
            ),
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
    }
}

/** The still: the sheet open on a spend that already has its amount and its envelope. */
val AddTransactionPreviewState = AddTransactionUiState(
    isLoading = false,
    hasMonth = true,
    envelopes = PreviewMonth.envelopes
        .filter { it.allocatedPiastres > 0L }
        .map {
            EnvelopeChoiceUi(
                monthEnvelopeId = it.id,
                name = it.name,
                remainingPiastres = it.allocatedPiastres -
                    (PreviewMonth.spentByEnvelope()[it.name] ?: 0L)
            )
        },
    target = AddTarget.Envelope,
    selectedEnvelopeId = PreviewMonth.envelopes.first().id,
    amountText = "85",
    descriptionText = "بقالة الشهر"
)
