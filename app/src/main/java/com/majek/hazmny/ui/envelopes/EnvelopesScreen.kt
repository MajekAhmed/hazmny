package com.majek.hazmny.ui.envelopes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.format.formatPiastres
import com.majek.hazmny.data.database.entities.Envelope
import com.majek.hazmny.ui.model.EnvelopeRow
import com.majek.hazmny.ui.model.warning
import com.majek.hazmny.ui.motion.HazmnyMotion
import com.majek.hazmny.ui.style.EnvelopeColorChoices
import com.majek.hazmny.ui.style.EnvelopeIconChoices
import com.majek.hazmny.ui.style.HazmnyStyle
import com.majek.hazmny.ui.style.IconTile
import com.majek.hazmny.ui.style.MoneyText
import com.majek.hazmny.ui.style.EnvelopeStatus
import com.majek.hazmny.ui.style.envelopeVisuals
import java.util.Locale

/**
 * Screen 3 — الأظرف. One card per envelope of the current month, with the
 * remaining balance, the spent bar and the three states the owner approved:
 * normal, over budget (red) and zero allocation (غير مفعّل).
 */
/**
 * How «إضافة ظرف» is drawn on the tab. Three shapes were drawn so he can pick one; the shipped
 * build draws [Floating] until he chooses, and the debug build can draw any of them so each can
 * be photographed on the emulator.
 */
enum class EnvelopeAddStyle {
    /** الزرار العائم القديم — سابه للتجربة والمقارنة بس. */
    Floating,

    /** كارت «إضافة ظرف» آخر القايمة. */
    ListCard,

    /** + صغيرة في الهيدر جنب «تعديل». */
    HeaderIcon,

    /** زر عريض تحت فوق التابات. */
    WideButton,

    /** اللي اختاره: الكارت آخر القايمة + الـ+ الصغيرة في الهيدر مع بعض. */
    ListCardAndHeader
}

/** Debug-only: which shape the tab draws, so the alternatives can be captured on the device. */
object EnvelopeAddStylePrefs {
    private const val FILE = "hazmny_debug_ui"
    private const val KEY = "envelope_add_style"

    fun read(context: android.content.Context): EnvelopeAddStyle {
        val stored = context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE)
            .getString(KEY, null)
        return EnvelopeAddStyle.values().firstOrNull { it.name == stored }
            ?: EnvelopeAddStyle.ListCardAndHeader
    }

    fun write(context: android.content.Context, style: EnvelopeAddStyle) {
        context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, style.name)
            .apply()
    }
}

@Composable
fun EnvelopesScreen(
    state: EnvelopesUiState,
    locale: Locale,
    onEnvelopeClick: (Long) -> Unit = {},
    onAddMonth: () -> Unit = {},
    onRetry: () -> Unit = {},
    onToggleEditMode: () -> Unit = {},
    onOpenAddSheet: () -> Unit = {},
    onEditTemplate: (Long) -> Unit = {},
    onMoveTemplate: (Long, Boolean) -> Unit = { _, _ -> },
    onRestoreTemplate: (Long) -> Unit = {},
    onDismissSheet: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onIconSelect: (String?) -> Unit = {},
    onColorSelect: (String?) -> Unit = {},
    onKindSelect: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onSaveTemplate: () -> Unit = {},
    onDeleteTemplate: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    // اللي اختاره: كارت آخر القايمة للاكتشاف، و+ صغيرة في الهيدر للسرعة.
    addStyle: EnvelopeAddStyle = EnvelopeAddStyle.ListCardAndHeader
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EnvelopesHeader(
                state = state,
                locale = locale,
                onToggleEditMode = onToggleEditMode,
                addStyle = addStyle,
                onOpenAddSheet = onOpenAddSheet
            )

            when {
                state.isLoading -> CenterMessage {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                state.hasError -> CenterMessage {
                    Text(
                        text = stringResource(R.string.error_occurred),
                        style = MaterialTheme.typography.bodyLarge,
                        color = HazmnyColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.retry))
                    }
                }

                !state.hasMonth -> EmptyState(
                    text = stringResource(R.string.no_month_yet),
                    action = stringResource(R.string.add_month),
                    onAction = onAddMonth
                )

                state.envelopes.isEmpty() -> EmptyState(
                    text = stringResource(R.string.envelopes_empty),
                    action = stringResource(R.string.add_envelope),
                    onAction = onOpenAddSheet
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        // The FAB's band is kept out of the scrolling area itself, not only
                        // out of the content: with three cards the list is shorter than the
                        // screen, and a content padding at the end cannot lift them off a
                        // button pinned to the bottom. The last card used to sit under it.
                        .padding(bottom = FabInsets.Size + FabInsets.Gap + FabInsets.Margin)
                        .testTag("envelopes-list"),
                    contentPadding = PaddingValues(
                        start = FabInsets.Margin,
                        end = FabInsets.Margin,
                        bottom = FabInsets.Margin
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.isEditMode) {
                        item {
                            Text(
                                text = stringResource(R.string.add_envelope),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HazmnyColors.BlueAccent,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(HazmnyColors.BlueAccent.copy(alpha = 0.08f))
                                    .clickable(onClick = onOpenAddSheet)
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                    items(state.envelopes, key = { it.monthEnvelopeId }) { envelope ->
                        EnvelopeCard(
                            envelope = envelope,
                            onClick = {
                                if (state.isEditMode) {
                                    onEditTemplate(envelope.templateId)
                                } else {
                                    onEnvelopeClick(envelope.monthEnvelopeId)
                                }
                            },
                            editMode = state.isEditMode,
                            onMoveUp = { onMoveTemplate(envelope.templateId, true) },
                            onMoveDown = { onMoveTemplate(envelope.templateId, false) }
                        )
                    }
                    if ((addStyle == EnvelopeAddStyle.ListCard ||
                            addStyle == EnvelopeAddStyle.ListCardAndHeader) &&
                        !state.isEditMode
                    ) {
                        item(key = "add-envelope-card") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(HazmnyColors.SurfaceWhite)
                                    .border(1.dp, HazmnyColors.BarEdge, RoundedCornerShape(18.dp))
                                    .clickable(onClick = onOpenAddSheet)
                                    .padding(vertical = 16.dp),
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
                                    text = stringResource(R.string.add_envelope),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HazmnyColors.BlueAccent
                                )
                            }
                        }
                    }
                    if (state.isEditMode && state.stoppedTemplates.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.stopped_envelopes),
                                style = MaterialTheme.typography.labelMedium,
                                color = HazmnyColors.TextSecondary,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                        }
                        items(state.stoppedTemplates, key = { "stopped-${it.id}" }) { template ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(1.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = template.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HazmnyColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onRestoreTemplate(template.id) }) {
                                    Text(
                                        text = stringResource(R.string.restore),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HazmnyColors.BlueAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom-start in the design: in RTL that is the left corner. In edit mode
        // the list carries its own إضافة ظرف pill, so the FAB would duplicate it
        // and cover the last card.
        if (!state.isEditMode && addStyle == EnvelopeAddStyle.Floating) {
            // + adds an envelope. It used to open شهر جديد, which read as "the app took
            // me somewhere else" the moment he tried to add one.
            FloatingActionButton(
                onClick = onOpenAddSheet,
                shape = CircleShape,
                containerColor = HazmnyColors.BlueAccent,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(FabInsets.Margin)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_envelope)
                )
            }
        }
        if (!state.isEditMode && addStyle == EnvelopeAddStyle.WideButton) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = FabInsets.Margin, vertical = FabInsets.Margin)
                    .clip(RoundedCornerShape(18.dp))
                    .background(HazmnyColors.NavyPrimary)
                    .clickable(onClick = onOpenAddSheet)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.add_envelope),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
        }
        if (state.isSheetOpen) {
            EnvelopeEditSheet(
                state = state,
                onDismiss = onDismissSheet,
                onNameChange = onNameChange,
                onIconSelect = onIconSelect,
                onColorSelect = onColorSelect,
                onKindSelect = onKindSelect,
                onAmountChange = onAmountChange,
                onSave = onSaveTemplate,
                onDelete = onDeleteTemplate
            )
        }
    }
}

/**
 * Two arrows in one rounded control, attached to the card they move. Arrows rather
 * than chevrons so the control reads as ordering, and one surface rather than two
 * loose icon buttons so it reads as one control.
 */
@Composable
private fun ReorderStepper(
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.AppBackground),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = onMoveUp, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = stringResource(R.string.move_up),
                tint = HazmnyColors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(1.dp)
                .background(HazmnyColors.Disabled)
        )
        IconButton(onClick = onMoveDown, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = stringResource(R.string.move_down),
                tint = HazmnyColors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Create or edit one envelope: its name, the icon and the colour he picks. The
 * name is the only required field; icon and colour fall back to what the name
 * suggests when he leaves them alone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EnvelopeEditSheet(
    state: EnvelopesUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onIconSelect: (String?) -> Unit,
    onColorSelect: (String?) -> Unit,
    onKindSelect: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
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
        EnvelopeEditSheetSurface(
            state = state,
            onNameChange = onNameChange,
            onIconSelect = onIconSelect,
            onColorSelect = onColorSelect,
            onKindSelect = onKindSelect,
            onAmountChange = onAmountChange,
            onSave = onSave,
            onDelete = onDelete,
            onDismiss = onDismiss
        )
    }
}

/** The sheet's own surface, split out so a still can render it without a dialog. */
@Composable
internal fun EnvelopeEditSheetSurface(
    state: EnvelopesUiState,
    onNameChange: (String) -> Unit,
    onIconSelect: (String?) -> Unit,
    onColorSelect: (String?) -> Unit,
    onKindSelect: (String) -> Unit = {},
    onAmountChange: (String) -> Unit = {},
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {}
) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                // One more field than before, and the keyboard already takes half the
                // screen: the sheet scrolls instead of hiding حفظ under the fold.
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Same drag handle as the add-expense sheet: one sheet component, one handle.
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
                        if (state.isCreating) R.string.add_envelope else R.string.edit_envelope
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
                value = state.nameText,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(HazmnyStyle.CardRadius),
                label = { Text(stringResource(R.string.envelope_name)) },
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = HazmnyColors.AppBackground,
                    unfocusedContainerColor = HazmnyColors.AppBackground
                )
            )
            Spacer(Modifier.height(14.dp))
            // The kind is his setting, chosen here and changeable later. It decides whether
            // the envelope carries fixed بنود or takes a spend each time he makes one.
            Text(
                text = stringResource(R.string.envelope_kind_label),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnvelopeKindChip(
                    label = stringResource(R.string.envelope_kind_items),
                    selected = state.kind != Envelope.KIND_VARIABLE,
                    onClick = { onKindSelect(Envelope.KIND_ITEMS) }
                )
                EnvelopeKindChip(
                    label = stringResource(R.string.envelope_kind_variable),
                    selected = state.kind == Envelope.KIND_VARIABLE,
                    onClick = { onKindSelect(Envelope.KIND_VARIABLE) }
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (state.kind == Envelope.KIND_VARIABLE) R.string.envelope_kind_variable_hint
                    else R.string.envelope_kind_items_hint
                ),
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(14.dp))
            // A متغير envelope has an amount of its own for the month, so he sets it where
            // he names the envelope. A ببنود one takes its amount from its بنود, and
            // offering a figure that the بنود would then override would be a lie.
            if (state.kind == Envelope.KIND_VARIABLE) {
                TextField(
                    value = state.amountText,
                    onValueChange = onAmountChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(HazmnyStyle.CardRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(stringResource(R.string.envelope_amount)) },
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = HazmnyColors.AppBackground,
                        unfocusedContainerColor = HazmnyColors.AppBackground
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.envelope_amount_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = HazmnyColors.TextSecondary
                )
                Spacer(Modifier.height(14.dp))
            }
            Text(
                text = stringResource(R.string.envelope_icon),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            // The library: one rounded family in tinted squares, six to a row, with the
            // chosen icon carrying its envelope's own colour so the sheet shows the result.
            val choiceColor = EnvelopeColorChoices.firstOrNull { it.first == state.colorKey }?.second
                ?: HazmnyColors.NavyPrimary
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EnvelopeIconChoices.chunked(6).forEach { rowIcons ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowIcons.forEach { (key, icon) ->
                            val selected = state.iconKey == key
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) choiceColor.copy(alpha = 0.16f)
                                        else HazmnyColors.AppBackground
                                    )
                                    .then(
                                        if (selected) Modifier.border(
                                            1.5.dp,
                                            choiceColor.copy(alpha = 0.55f),
                                            RoundedCornerShape(12.dp)
                                        ) else Modifier
                                    )
                                    .clickable { onIconSelect(if (selected) null else key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) choiceColor else HazmnyColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.envelope_color),
                style = MaterialTheme.typography.labelMedium,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EnvelopeColorChoices.forEach { (key, color) ->
                    val selected = state.colorKey == key
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { onColorSelect(if (selected) null else key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            if (state.sheetError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.envelope_name_required),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.RedAlert
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onSave,
                enabled = state.canSaveTemplate,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            ) {
                Text(stringResource(R.string.save))
            }
            if (!state.isCreating) {
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { state.editingTemplateId?.let(onDelete) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.delete_envelope),
                        style = MaterialTheme.typography.labelMedium,
                        color = HazmnyColors.RedAlert
                    )
                }
            }
        }
}

@Composable
private fun EnvelopesHeader(
    state: EnvelopesUiState,
    locale: Locale,
    onToggleEditMode: () -> Unit,
    addStyle: EnvelopeAddStyle = EnvelopeAddStyle.Floating,
    onOpenAddSheet: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.envelopes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            if (state.hasMonth &&
                (addStyle == EnvelopeAddStyle.HeaderIcon ||
                    addStyle == EnvelopeAddStyle.ListCardAndHeader) &&
                !state.isEditMode
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(HazmnyColors.OnlineLight)
                        .clickable(onClick = onOpenAddSheet),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.add_envelope),
                        tint = HazmnyColors.NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            if (state.hasMonth) {
                TextButton(onClick = onToggleEditMode) {
                    Text(
                        text = stringResource(
                            if (state.isEditMode) R.string.done else R.string.edit
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HazmnyColors.BlueAccent
                    )
                }
            }
        }
        if (state.hasMonth) {
            Text(
                text = formatMonthYear(state.month, state.year, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun CenterMessage(content: @Composable () -> Unit) {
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

@Composable
private fun EmptyState(text: String, action: String, onAction: () -> Unit) {
    CenterMessage {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = HazmnyColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onAction) { Text(action) }
    }
}

/**
 * One envelope card.
 *
 * [forcePressed] pins the pressed end state so a still screenshot can show it
 * beside the resting card (DESIGN-MOTION.md §7). The app never sets it.
 */
@Composable
fun EnvelopeCard(
    editMode: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    envelope: EnvelopeRow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    forcePressed: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    val enabled = envelope.isEnabled
    val statusColor = envelopeStatusColor(envelope)
    // The bar is the envelope's own colour now, so it is resolved once here and
    // used both by the tile icon and by the bar underneath.
    val visuals = envelopeVisuals(envelope.name, envelope.iconKey, envelope.colorKey)

    // Pressing really does shrink the card and pull its shadow in
    // (DESIGN-MOTION.md §3); both are animated, so the pressed screenshot shows
    // the same two values the app animates to.
    // شكل ٢: شريط رفيع على حرف الكارت من ناحية البداية (يمين في العربي) بدل سطر
    // تحت الأرقام، وكلمة واحدة في آخر سطر الأرقام. نفس ألوان الشريط بالظبط.
    val layoutDirection = LocalLayoutDirection.current
    val alertColor = EnvelopeStatus.color(envelope.remainingPiastres, envelope.ratio)
    val style = com.majek.hazmny.ui.style.EnvelopeBadgeStyle.current
    val showStrip = enabled && !editMode &&
        style == com.majek.hazmny.ui.style.EnvelopeBadgeStyle.SIDE_STRIP &&
        (envelope.remainingPiastres <= 0L || envelope.ratio >= EnvelopeStatus.NEAR_LIMIT)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (isPressed || forcePressed) 1f else 0f,
        animationSpec = HazmnyMotion.pressSpring(),
        label = "envelopePress"
    )
    val scale = 1f + (HazmnyMotion.PressScale - 1f) * press
    val elevation = (3f + (1f - 3f) * press).dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(
                color = if (enabled) HazmnyColors.SurfaceWhite else MaterialTheme.colorScheme.surfaceVariant
            )
            .drawBehind {
                if (!showStrip) return@drawBehind
                val stripWidth = 4.dp.toPx()
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - stripWidth else 0f
                drawRect(
                    color = alertColor,
                    topLeft = Offset(x, 0f),
                    size = Size(stripWidth, size.height)
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = visuals.first,
                color = if (enabled) visuals.second else HazmnyColors.TextSecondary,
                letter = envelope.name.removePrefix("ظرف ").take(1)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = envelope.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) HazmnyColors.TextPrimary else HazmnyColors.TextSecondary
                    )
                    // A stopped envelope keeps its name and its money in every month
                    // that used it; the pill says it is no longer offered, not that
                    // something went wrong.
                    if (envelope.isStopped) {
                        Spacer(Modifier.width(6.dp))
                        StatePill(stringResource(R.string.envelope_stopped))
                    }
                    if (!enabled) {
                        Spacer(Modifier.width(6.dp))
                        StatePill(stringResource(R.string.envelope_not_enabled))
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (editMode) {
                // In edit mode the card is a row he is arranging, so the money steps
                // aside for the controls that do that. Arrows, not chevrons: a chevron
                // reads as expand/collapse, an arrow reads as "move this".
                ReorderStepper(onMoveUp = onMoveUp, onMoveDown = onMoveDown)
            }
        }

        if (enabled && !editMode) {
            // المتبقي is the figure he asked for first (Telegram 74874254): the
            // headline of the card, with مخصص and المنصرف small beneath it.
            Spacer(modifier = Modifier.height(8.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.remaining_balance),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
                MoneyText(
                    text = formatPiastres(envelope.remainingPiastres),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = statusColor
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.detail_allocated) + " " +
                            formatPiastres(envelope.allocatedPiastres),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                    Text(
                        text = "  ·  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.Disabled
                    )
                    Text(
                        text = stringResource(R.string.detail_spent) + " " +
                            formatPiastres(envelope.spentPiastres),
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary
                    )
                    if (style == com.majek.hazmny.ui.style.EnvelopeBadgeStyle.SIDE_STRIP) {
                        envelope.warning?.let { warning ->
                            Spacer(Modifier.weight(1f))
                            EnvelopeStatusBadge(warning = warning, color = alertColor)
                        }
                    }
                }
                // Up or down against the same envelope last month, and by how much. One
                // sentence, because a bare arrow leaves him to work out which figure moved.
                val delta = envelope.spendDeltaPiastres
                if (delta != null) {
                    Text(
                        text = when {
                            delta < 0L ->
                                stringResource(R.string.spend_less_than_last_month) + " " +
                                    formatPiastres(-delta)
                            delta > 0L ->
                                stringResource(R.string.spend_more_than_last_month) + " " +
                                    formatPiastres(delta)
                            else -> stringResource(R.string.spend_same_as_last_month)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = HazmnyColors.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (style == com.majek.hazmny.ui.style.EnvelopeBadgeStyle.STATUS_LINE) {
                envelope.warning?.let { warning ->
                    Spacer(modifier = Modifier.height(6.dp))
                    EnvelopeStatusLine(warning = warning, color = alertColor)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            EnvelopeBar(
                progress = envelope.progress,
                color = EnvelopeStatus.color(envelope.remainingPiastres, envelope.ratio)
            )
        } else if (enabled) {
            Spacer(modifier = Modifier.height(6.dp))
            MoneyText(
                text = stringResource(R.string.detail_allocated) + " " +
                    formatPiastres(envelope.allocatedPiastres),
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary
            )
        } else {
            Text(
                text = stringResource(R.string.envelope_disabled_hint),
                style = MaterialTheme.typography.bodySmall,
                color = HazmnyColors.TextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/**
 * One treatment for every state pill, always beside the name: غير مفعل (nothing
 * allocated) and متوقف (the template was retired) are the same kind of fact and
 * must not sit in two different places.
 */
@Composable
private fun StatePill(label: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HazmnyColors.TextSecondary
        )
    }
}

/** شكل ١: نقطة ملوّنة وكلمتين في سطر تحت الأرقام. */
@Composable
private fun EnvelopeStatusLine(
    warning: com.majek.hazmny.ui.model.EnvelopeWarning,
    color: androidx.compose.ui.graphics.Color
) {
    val label = when (warning) {
        com.majek.hazmny.ui.model.EnvelopeWarning.NEAR_LIMIT ->
            stringResource(R.string.envelope_warning_near)
        com.majek.hazmny.ui.model.EnvelopeWarning.OVER ->
            stringResource(R.string.envelope_warning_over)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/**
 * شكل ٢: كلمة واحدة في كبسولة على آخر سطر الأرقام، بنفس لون الشريط الجانبي،
 * فمستحيل يقولوا حاجتين مختلفين. الاسم والأرقام كاملين زي ما هما.
 */
@Composable
private fun EnvelopeStatusBadge(
    warning: com.majek.hazmny.ui.model.EnvelopeWarning,
    color: androidx.compose.ui.graphics.Color
) {
    val label = when (warning) {
        com.majek.hazmny.ui.model.EnvelopeWarning.NEAR_LIMIT ->
            stringResource(R.string.envelope_warning_near)
        com.majek.hazmny.ui.model.EnvelopeWarning.OVER ->
            stringResource(R.string.envelope_warning_over)
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun EnvelopeBar(progress: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

/**
 * PROJECT.md §8's colour for the money figure: under 70% emerald, 70–90% amber, 90% and
 * over red. It no longer colours the bar, which keeps the envelope's own colour; the
 * «running low» pill says the same thing in words.
 */
internal fun envelopeStatusColor(envelope: EnvelopeRow): Color = when {
    envelope.progress >= 0.9f -> HazmnyColors.RedAlert
    envelope.progress >= 0.7f -> HazmnyColors.Amber
    else -> HazmnyColors.EmeraldGreen
}

/** One of the envelope's two kinds, as a pill you can see is chosen. */
@Composable
private fun EnvelopeKindChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) HazmnyColors.NavyPrimary else HazmnyColors.AppBackground
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color.White else HazmnyColors.TextSecondary
        )
    }
}
