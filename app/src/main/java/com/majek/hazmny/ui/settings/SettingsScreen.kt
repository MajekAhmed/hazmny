package com.majek.hazmny.ui.settings

import com.majek.hazmny.data.backup.BackupSummary
import com.majek.hazmny.ui.format.formatNumber
import android.app.Activity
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.majek.hazmny.R
import com.majek.hazmny.data.prefs.LanguagePrefs
import com.majek.hazmny.data.prefs.FontScalePrefs
import com.majek.hazmny.data.prefs.NotificationPrefs
import com.majek.hazmny.data.reminder.ReminderBook
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.UndoBar
import com.majek.hazmny.ui.components.FabInsets
import com.majek.hazmny.ui.format.formatMonthYear
import com.majek.hazmny.ui.style.HazmnyStyle
import java.util.Locale

/**
 * الإعدادات: the language, the envelopes themselves, the online bills (managed on their
 * own screen) and closing the month.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    language: String,
    onLanguageChange: (String) -> Unit,
    state: SettingsUiState = SettingsUiState(isLoading = false),
    locale: Locale = Locale.getDefault(),
    onAddEnvelope: () -> Unit = {},
    onOpenEnvelope: (Long) -> Unit = {},
    onDismissSheet: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onActiveChange: (Boolean) -> Unit = {},
    onSaveEnvelope: () -> Unit = {},
    onDeleteEnvelope: (Long) -> Unit = {},
    onUndoDelete: () -> Unit = {},
    onMoveEnvelope: (Long, Int) -> Unit = { _, _ -> },
    onOpenOnline: () -> Unit = {},
    onOpenIncome: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenLegacyImport: () -> Unit = {},
    onOpenAppLock: () -> Unit = {},
    fontScale: Float = 1f,
    onFontScaleChange: (Float) -> Unit = {},
    notificationsEnabled: Boolean = true,
    paydayNoticeEnabled: Boolean = true,
    onPaydayNoticeChange: (Boolean) -> Unit = {},
    onNotificationsChange: (Boolean) -> Unit = {},
    onShareBackup: () -> Unit = {},
    onShareSafetyCopy: () -> Unit = {},
    onShareMonthSummary: () -> Unit = {},
    onAskCloseMonth: () -> Unit = {},
    // Opening a month is something he starts: the dashboard only offers it when there is
    // no month at all, which left a month already open with no way to open the next one.
    onOpenMonthSetup: () -> Unit = {},
    onOpenPayday: () -> Unit = {},
    onDismissPayday: () -> Unit = {},
    onStepPayday: (Int) -> Unit = {},
    onSavePayday: () -> Unit = {},
    onDismissCloseConfirm: () -> Unit = {},
    onCloseMonth: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    profileName: String = "",
    hasPhoto: Boolean = false,
    onChangeName: () -> Unit = {},
    onPickPhoto: () -> Unit = {},
    onRemovePhoto: () -> Unit = {},
    /**
     * زرار «نسخة احتياطية» في الرئيسية بيفتح الشاشة دي على قسم النسخة، مش على أولها:
     * القسم تحت سبع أقسام تانية، فالوصول ليه بالسحب كان بيضيّع الضغطة.
     */
    focusBackup: Boolean = false,
    modifier: Modifier = Modifier
) {
    val backupRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(focusBackup) {
        if (focusBackup) {
            // بعد أول إطار، عشان القائمة تكون اتكوّنت قبل ما نطلب الوصول للعنصر.
            kotlinx.coroutines.delay(80)
            backupRequester.bringIntoView()
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HazmnyColors.AppBackground)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings-list"),
            contentPadding = PaddingValues(
                start = FabInsets.Margin,
                end = FabInsets.Margin,
                top = 14.dp,
                bottom = FabInsets.ListBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // ==================== الشهر ====================
            item {
                SectionTitle(stringResource(R.string.settings_month), Modifier.padding(top = 8.dp))
            }
            if (state.hasMonth) {
                item {
                    SectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatMonthYear(state.month, state.year, locale),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = HazmnyColors.TextPrimary
                                )
                                Text(
                                    text = if (state.isMonthClosed) {
                                        stringResource(R.string.history_closed)
                                    } else {
                                        stringResource(R.string.settings_month_open_hint)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HazmnyColors.TextSecondary
                                )
                            }
                            if (!state.isMonthClosed) {
                                Text(
                                    text = stringResource(R.string.settings_close_month),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HazmnyColors.RedAlert,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onAskCloseMonth)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            // The day he is really paid on. He could not say it while the range started at
            // the 21st, so the month he is in may still carry a day that is not his.
            if (state.hasMonth && !state.isMonthClosed) {
                item {
                    SectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onOpenPayday)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("settings-payday"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_payday),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = HazmnyColors.TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.settings_payday_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HazmnyColors.TextSecondary
                                )
                            }
                            Text(
                                text = formatNumber(state.payday),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = HazmnyColors.TextPrimary
                            )
                        }
                    }
                }
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenMonthSetup)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.month_setup),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = HazmnyColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_month_setup_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = HazmnyColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // ==================== الأظرف ====================
            item {
                SectionTitle(stringResource(R.string.settings_envelopes), Modifier.padding(top = 8.dp))
            }
            items(state.envelopes, key = { it.id }) { envelope ->
                EnvelopeRow(
                    row = envelope,
                    canMoveUp = state.envelopes.firstOrNull()?.id != envelope.id,
                    canMoveDown = state.envelopes.lastOrNull()?.id != envelope.id,
                    onClick = { onOpenEnvelope(envelope.id) },
                    onMove = { direction -> onMoveEnvelope(envelope.id, direction) }
                )
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(HazmnyColors.NavyPrimary.copy(alpha = 0.08f))
                        .clickable(onClick = onAddEnvelope)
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
                            text = stringResource(R.string.settings_add_envelope),
                            style = MaterialTheme.typography.labelLarge,
                            color = HazmnyColors.NavyPrimary
                        )
                    }
                }
            }

            // ==================== الالتزامات أون لاين ====================
            item {
                SectionTitle(stringResource(R.string.settings_obligations), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenOnline)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_manage_obligations),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.settings_manage_obligations_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }

            // ==================== المحافظ ====================
            // المحفظة مكان الفلوس، والظرف ميزانية: عشان كده ليهم شاشة لوحدهم، والأرقام
            // فيها بتتجمع من نفس الحركات اللي الرئيسية بتقراها.
            item {
                SectionTitle(stringResource(R.string.wallets_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenWallets)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.wallets_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.wallets_settings_caption),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }

            // ==================== مصادر الدخل ====================
            item {
                SectionTitle(stringResource(R.string.income_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenIncome)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.income_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.income_settings_caption),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }

            // ==================== الإشعارات ====================
            item {
                SectionTitle(stringResource(R.string.notifications_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("settings-notifications"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.notifications_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = HazmnyColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.notifications_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = HazmnyColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsChange
                        )
                    }
                    // «الشهر خلص» is not a bill reminder, so it has its own switch under the
                    // master one and its own channel in the phone's settings.
                    if (notificationsEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(HazmnyColors.BarEdge.copy(alpha = 0.5f))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("settings-payday-notice"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_payday_notice),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = HazmnyColors.TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.settings_payday_notice_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HazmnyColors.TextSecondary
                                )
                            }
                            Switch(
                                checked = paydayNoticeEnabled,
                                onCheckedChange = onPaydayNoticeChange
                            )
                        }
                    }
                }
            }

            // ==================== النسخة الاحتياطية ====================
            item {
                SectionTitle(
                    stringResource(R.string.settings_backup),
                    Modifier
                        .padding(top = 8.dp)
                        .bringIntoViewRequester(backupRequester)
                )
            }
            item {
                SectionCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_backup_export),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.NavyPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onExportBackup)
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_share_month),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.NavyPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onShareMonthSummary)
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_backup_share),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.NavyPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onShareBackup)
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_backup_restore),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.NavyPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onImportBackup)
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                        if (state.backupMessage != null) {
                            Text(
                                text = state.backupMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = HazmnyColors.TextSecondary,
                                modifier = Modifier.padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    bottom = 12.dp
                                )
                            )
                        }
                    }
                }
            }

            // ==================== الملف الشخصي ====================
            item {
                SectionTitle(stringResource(R.string.settings_profile), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_profile_name),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)
                        )
                        Text(
                            text = profileName.ifBlank {
                                stringResource(R.string.settings_profile_name_empty)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.NavyPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onChangeName)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_profile_photo),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_profile_photo_pick),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.NavyPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onPickPhoto)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        if (hasPhoto) {
                            Text(
                                text = stringResource(R.string.settings_profile_photo_remove),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HazmnyColors.RedAlert,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .clickable(onClick = onRemovePhoto)
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }

            // ==================== قفل التطبيق ====================
            item {
                SectionTitle(stringResource(R.string.lock_settings_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAppLock)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("settings-lock"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.lock_settings_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.lock_settings_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }

            // ==================== اللغة ====================
            item { SectionTitle(stringResource(R.string.settings_language)) }
            item {
                SectionCard {
                    LanguageRow(
                        label = stringResource(R.string.language_arabic),
                        selected = language == LanguagePrefs.ARABIC,
                        onClick = { onLanguageChange(LanguagePrefs.ARABIC) }
                    )
                    LanguageRow(
                        label = stringResource(R.string.language_english),
                        selected = language == LanguagePrefs.ENGLISH,
                        onClick = { onLanguageChange(LanguagePrefs.ENGLISH) }
                    )
                }
            }

            // ==================== حجم الخط ====================
            item {
                SectionTitle(stringResource(R.string.font_size_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    FontScaleRow(
                        label = stringResource(R.string.font_size_small),
                        scale = FontScalePrefs.SMALL,
                        selected = fontScale == FontScalePrefs.SMALL,
                        onClick = onFontScaleChange
                    )
                    FontScaleRow(
                        label = stringResource(R.string.font_size_normal),
                        scale = FontScalePrefs.NORMAL,
                        selected = fontScale == FontScalePrefs.NORMAL,
                        onClick = onFontScaleChange
                    )
                    FontScaleRow(
                        label = stringResource(R.string.font_size_large),
                        scale = FontScalePrefs.LARGE,
                        selected = fontScale == FontScalePrefs.LARGE,
                        onClick = onFontScaleChange
                    )
                    FontScaleRow(
                        label = stringResource(R.string.font_size_largest),
                        scale = FontScalePrefs.LARGEST,
                        selected = fontScale == FontScalePrefs.LARGEST,
                        onClick = onFontScaleChange
                    )
                }
            }

            // ==================== الاستيراد من النسخة القديمة ====================
            item {
                SectionTitle(stringResource(R.string.legacy_import_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLegacyImport)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.legacy_import_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.legacy_import_caption),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }

            // ==================== عن التطبيق ====================
            item {
                SectionTitle(stringResource(R.string.about_title), Modifier.padding(top = 8.dp))
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.about_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.about_settings_caption),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }

            // ==================== الخصوصية والشروط ====================
            // Two pages, not a dialog: each one is read to the end once, so it gets a screen
            // with its own back arrow instead of a sheet that can be swiped away.
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPrivacy)
                            .testTag("settings_privacy_row")
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.legal_privacy_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.legal_privacy_caption),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
                    }
                }
            }
            item {
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenTerms)
                            .testTag("settings_terms_row")
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.legal_terms_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HazmnyColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.legal_terms_caption),
                            style = MaterialTheme.typography.labelSmall,
                            color = HazmnyColors.TextSecondary
                        )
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
                EnvelopeSheetSurface(
                    state = state,
                    onDismiss = onDismissSheet,
                    onNameChange = onNameChange,
                    onActiveChange = onActiveChange,
                    onSave = onSaveEnvelope,
                    onDelete = onDeleteEnvelope
                )
            }
        }

        if (state.isCloseConfirmOpen) {
            Dialog(onDismissRequest = onDismissCloseConfirm) {
                CloseMonthConfirmCard(
                    onDismiss = onDismissCloseConfirm,
                    onConfirm = onCloseMonth
                )
            }
        }

        if (state.isPaydayOpen) {
            Dialog(onDismissRequest = onDismissPayday) {
                PaydayDialog(
                    payday = state.paydayDraft,
                    onDismiss = onDismissPayday,
                    onStep = onStepPayday,
                    onSave = onSavePayday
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

/**
 * The confirmation itself. Kept out of the dialog window so the card can also be
 * rendered on its own, in the app's own colours, for review.
 */
@Composable
fun CloseMonthConfirmCard(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HazmnyStyle.CardRadius),
        color = HazmnyColors.SurfaceWhite,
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
                text = stringResource(R.string.settings_close_confirm_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_close_confirm_body),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close-month-cancel")
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = HazmnyColors.TextSecondary
                    )
                }
                TextButton(
                    onClick = onConfirm,
                    modifier = Modifier.testTag("close-month-confirm")
                ) {
                    Text(
                        text = stringResource(R.string.settings_close_month),
                        color = HazmnyColors.RedAlert,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * The payday of the month he is in, moved a day at a time. The month runs from the payday to
 * the day before the next one, so this moves its start and, with it, the name it goes by.
 */
@Composable
fun PaydayDialog(
    payday: Int,
    onDismiss: () -> Unit,
    onStep: (Int) -> Unit,
    onSave: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HazmnyStyle.CardRadius),
        color = HazmnyColors.SurfaceWhite,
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
                text = stringResource(R.string.settings_payday),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HazmnyColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_payday_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
                color = HazmnyColors.TextSecondary
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { onStep(-1) },
                    modifier = Modifier.testTag("payday-minus")
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleLarge,
                        color = HazmnyColors.NavyPrimary
                    )
                }
                Text(
                    text = formatNumber(payday),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .testTag("payday-value")
                )
                TextButton(
                    onClick = { onStep(1) },
                    modifier = Modifier.testTag("payday-plus")
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleLarge,
                        color = HazmnyColors.NavyPrimary
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = HazmnyColors.TextSecondary
                    )
                }
                TextButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("payday-save")
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        color = HazmnyColors.NavyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** His name, typed once in الإعدادات; the header shows it and its first letter. */
@Composable
internal fun NameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var typed by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = HazmnyColors.SurfaceWhite,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.settings_profile_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.settings_profile_name_hint)) },
                    modifier = Modifier.fillMaxWidth().testTag("profile-name-field")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.cancel), color = HazmnyColors.TextSecondary)
                    }
                    TextButton(onClick = { onSave(typed) }, modifier = Modifier.testTag("profile-name-save")) {
                        Text(
                            text = stringResource(R.string.save),
                            color = HazmnyColors.NavyPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Restoring throws away what is there now, so it asks first. */
@Composable
internal fun RestoreConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onSafetyCopy: () -> Unit = {}
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = HazmnyColors.SurfaceWhite,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.settings_restore_confirm_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HazmnyColors.TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_restore_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                // A restore has no undo, so the dialog offers the one thing that does: a copy
                // of what is on the phone right now, shared somewhere he keeps it.
                TextButton(
                    onClick = onSafetyCopy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore-safety-copy")
                ) {
                    Text(
                        text = stringResource(R.string.settings_restore_safety_copy),
                        color = HazmnyColors.BlueAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("restore-cancel")
                    ) {
                        Text(text = stringResource(R.string.cancel), color = HazmnyColors.TextSecondary)
                    }
                    TextButton(
                        onClick = onConfirm,
                        modifier = Modifier.testTag("restore-confirm")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_restore_confirm_action),
                            color = HazmnyColors.RedAlert,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = HazmnyColors.TextPrimary,
        modifier = modifier
    )
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
    ) {
        content()
    }
}

@Composable
private fun EnvelopeRow(
    row: SettingsEnvelopeRow,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMove: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
            .background(HazmnyColors.SurfaceWhite)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Reorder without a drag: two arrows, in the reading order of the list.
        Column {
            MoveArrow(Icons.Filled.KeyboardArrowUp, enabled = canMoveUp) { onMove(-1) }
            MoveArrow(Icons.Filled.KeyboardArrowDown, enabled = canMoveDown) { onMove(1) }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = HazmnyColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!row.isActive) {
                Text(
                    text = stringResource(R.string.settings_envelope_stopped),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MoveArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) HazmnyColors.TextSecondary else HazmnyColors.Disabled,
        modifier = Modifier
            .size(22.dp)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
    )
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = HazmnyColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = HazmnyColors.NavyPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** The envelope sheet, drawn on its own so a still can render it without the sheet host. */
@Composable
fun EnvelopeSheetSurface(
    state: SettingsUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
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
                    if (state.isCreating) R.string.settings_envelope_new
                    else R.string.settings_envelope_edit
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
            isError = state.sheetError,
            shape = RoundedCornerShape(HazmnyStyle.CardRadius),
            label = { Text(stringResource(R.string.obligation_name)) },
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = HazmnyColors.AppBackground,
                unfocusedContainerColor = HazmnyColors.AppBackground
            )
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
                .background(HazmnyColors.AppBackground)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_envelope_active),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HazmnyColors.TextPrimary
                )
                Text(
                    text = stringResource(R.string.settings_envelope_active_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = HazmnyColors.TextSecondary
                )
            }
            Switch(checked = state.activeText, onCheckedChange = onActiveChange)
        }
        if (state.sheetError) {
            Text(
                text = stringResource(R.string.settings_envelope_error),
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
                    .clickable { state.editingEnvelopeId?.let(onDelete) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.settings_envelope_delete),
                    style = MaterialTheme.typography.labelLarge,
                    color = HazmnyColors.RedAlert
                )
            }
        }
    }
}

/**
 * The settings route: reads the stored language, writes the new one and restarts the
 * activity so both the strings and the layout direction are rebuilt from the same
 * choice. The envelopes and the month come from the ViewModel.
 */
/** One text size, with a sample of itself so the choice is visible before he picks it. */
@Composable
private fun FontScaleRow(
    label: String,
    scale: Float,
    selected: Boolean,
    onClick: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(scale) }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("font-scale-$scale"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = MaterialTheme.typography.bodyLarge.fontSize * scale
            ),
            color = HazmnyColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = HazmnyColors.NavyPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SettingsRouteContent(
    focusBackup: Boolean = false,
    viewModel: SettingsViewModel,
    state: SettingsUiState,
    onOpenOnline: () -> Unit,
    onOpenIncome: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenLegacyImport: () -> Unit = {},
    onOpenAppLock: () -> Unit = {},
    onOpenMonthSetup: () -> Unit = {},
    onShareBackup: () -> Unit = {},
    onShareSafetyCopy: () -> Unit = {},
    onShareMonthSummary: () -> Unit = {}
) {
    val context = LocalContext.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    var language = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(LanguagePrefs.read(context)) }
    // The owner's own details: kept on the phone, in the app's folder, never uploaded.
    var profileName by remember { mutableStateOf(com.majek.hazmny.data.prefs.ProfilePrefs.readName(context)) }
    var hasPhoto by remember {
        mutableStateOf(com.majek.hazmny.data.prefs.ProfilePrefs.readAvatarPath(context) != null)
    }
    var showNameDialog by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val photoLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    val file = com.majek.hazmny.data.prefs.ProfilePrefs.avatarFile(context)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                    com.majek.hazmny.data.prefs.ProfilePrefs.writeAvatarPath(context, file.absolutePath)
                }
                viewModel.avatarChanged(context)
                hasPhoto = true
            }
        }
    }

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportBackup(context.contentResolver, uri) }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackup(context, context.contentResolver, uri) }
    var confirmRestore by remember { mutableStateOf(false) }
    var notificationsEnabled by remember {
        mutableStateOf(com.majek.hazmny.data.prefs.NotificationPrefs.isEnabled(context))
    }
    var paydayNoticeEnabled by remember {
        mutableStateOf(com.majek.hazmny.data.prefs.NotificationPrefs.isPaydayEnabled(context))
    }
    // The phone only shows a notification once he has allowed it, so the switch asks the first
    // time it is turned on. Refusing keeps the app quiet and leaves the switch where he put it.
    val askNotifyPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) {
        scope.launch {
            runCatching {
                val repository = com.majek.hazmny.data.repository.HazmnyRepository
                    .getInstance(com.majek.hazmny.data.database.AppDatabase.getDatabase(context))
                com.majek.hazmny.data.reminder.PaydayBook.sync(context, repository)
            }
        }
    }
    var fontScale by remember { mutableStateOf(FontScalePrefs.read(context)) }

    SettingsScreen(
        focusBackup = focusBackup,
        language = language.value,
        onLanguageChange = { chosen ->
            if (chosen != language.value) {
                LanguagePrefs.write(context, chosen)
                language.value = chosen
                (context as? Activity)?.recreate()
            }
        },
        state = state,
        locale = locale,
        onAddEnvelope = viewModel::openNewEnvelope,
        onOpenEnvelope = viewModel::openEnvelope,
        onDismissSheet = viewModel::dismissSheet,
        onNameChange = viewModel::onNameChange,
        onActiveChange = viewModel::onActiveChange,
        onSaveEnvelope = viewModel::saveEnvelope,
        onDeleteEnvelope = viewModel::deleteEnvelope,
        onUndoDelete = viewModel::undoDelete,
        onMoveEnvelope = viewModel::moveEnvelope,
        onOpenOnline = onOpenOnline,
        onOpenIncome = onOpenIncome,
        onOpenWallets = onOpenWallets,
        onOpenMonthSetup = onOpenMonthSetup,
        onOpenPayday = viewModel::openPayday,
        onDismissPayday = viewModel::dismissPayday,
        onStepPayday = viewModel::stepPayday,
        onSavePayday = viewModel::savePayday,
        onOpenAbout = onOpenAbout,
        onOpenPrivacy = onOpenPrivacy,
        onOpenTerms = onOpenTerms,
        onOpenLegacyImport = onOpenLegacyImport,
        onOpenAppLock = onOpenAppLock,
        fontScale = fontScale,
        onFontScaleChange = { scale ->
            FontScalePrefs.write(context, scale)
            fontScale = scale
            // Rebuilt so every screen picks the new type scale up at once.
            (context as? Activity)?.recreate()
        },
        notificationsEnabled = notificationsEnabled,
        onNotificationsChange = { enabled ->
            NotificationPrefs.setEnabled(context, enabled)
            notificationsEnabled = enabled
            // Muting drops the alarms that were booked; unmuting books the moments still
            // ahead. Either way his per-item times stay exactly as he set them.
            scope.launch {
                runCatching {
                    val repository = com.majek.hazmny.data.repository.HazmnyRepository
                        .getInstance(com.majek.hazmny.data.database.AppDatabase.getDatabase(context))
                    ReminderBook.sync(context, repository.getOnlineObligations())
                    com.majek.hazmny.data.reminder.PaydayBook.sync(context, repository)
                }
            }
        },
        paydayNoticeEnabled = paydayNoticeEnabled,
        onPaydayNoticeChange = { enabled ->
            NotificationPrefs.setPaydayEnabled(context, enabled)
            paydayNoticeEnabled = enabled
            if (enabled &&
                !com.majek.hazmny.data.reminder.PaydayReminders.canNotify(context)
            ) {
                askNotifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            scope.launch {
                runCatching {
                    val repository = com.majek.hazmny.data.repository.HazmnyRepository
                        .getInstance(com.majek.hazmny.data.database.AppDatabase.getDatabase(context))
                    com.majek.hazmny.data.reminder.PaydayBook.sync(context, repository)
                }
            }
        },
        onShareBackup = { viewModel.shareBackup(context) },
        onShareSafetyCopy = { viewModel.shareSafetyCopy(context) },
        onShareMonthSummary = { viewModel.shareMonthSummary(context) },
        onAskCloseMonth = viewModel::askToCloseMonth,
        onDismissCloseConfirm = viewModel::dismissCloseConfirm,
        onCloseMonth = viewModel::closeMonth,
        onExportBackup = {
            exportLauncher.launch(BackupSummary.fileName(java.time.LocalDate.now()))
        },
        onImportBackup = { confirmRestore = true },
        profileName = profileName,
        hasPhoto = hasPhoto,
        onChangeName = { showNameDialog = true },
        onPickPhoto = {
            photoLauncher.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        },
        onRemovePhoto = {
            com.majek.hazmny.data.prefs.ProfilePrefs.writeAvatarPath(context, null)
            com.majek.hazmny.data.prefs.ProfilePrefs.avatarFile(context).delete()
            hasPhoto = false
        }
    )
    if (showNameDialog) {
        NameDialog(
            initial = profileName,
            onDismiss = { showNameDialog = false },
            onSave = { typed ->
                viewModel.saveProfileName(context, typed)
                profileName = typed.trim()
                showNameDialog = false
            }
        )
    }
    if (confirmRestore) {
        RestoreConfirmDialog(
            onDismiss = { confirmRestore = false },
            onConfirm = {
                confirmRestore = false
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onSafetyCopy = onShareSafetyCopy
        )
    }
}
