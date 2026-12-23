package com.majek.hazmny.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.content.ContentResolver
import android.net.Uri
import com.majek.hazmny.BuildConfig
import com.majek.hazmny.data.backup.BackupSummary
import com.majek.hazmny.data.backup.DatabaseBackup
import com.majek.hazmny.R
import com.majek.hazmny.data.PaydayCalendar
import com.majek.hazmny.data.prefs.ProfileStore
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.ui.components.PendingUndo
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** الإعدادات: the envelopes and closing the month. The language stays with its own prefs. */
class SettingsViewModel(private val repository: HazmnyRepository) : ViewModel() {

    private var undoJob: Job? = null

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, hasError = false)
            _state.value = try {
                val month = repository.getLatestMonth()
                SettingsUiState(
                    isLoading = false,
                    envelopes = repository.getEnvelopeTemplates().map { envelope ->
                        SettingsEnvelopeRow(envelope.id, envelope.name, envelope.isActive)
                    },
                    hasMonth = month != null,
                    month = month?.displayMonth ?: 1,
                    year = month?.displayYear ?: 2026,
                    isMonthClosed = month?.isClosed ?: false,
                    payday = month?.salaryDay ?: PaydayCalendar.DEFAULT,
                    paydayDraft = month?.salaryDay ?: PaydayCalendar.DEFAULT
                )
            } catch (error: Exception) {
                _state.value.copy(isLoading = false, hasError = true)
            }
        }
    }

    fun openNewEnvelope() {
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingEnvelopeId = null,
            nameText = "",
            activeText = true,
            sheetError = false
        )
    }

    fun openEnvelope(id: Long) {
        val row = _state.value.envelopes.firstOrNull { it.id == id } ?: return
        _state.value = _state.value.copy(
            isSheetOpen = true,
            editingEnvelopeId = id,
            nameText = row.name,
            activeText = row.isActive,
            sheetError = false
        )
    }

    fun dismissSheet() {
        _state.value = _state.value.copy(isSheetOpen = false, editingEnvelopeId = null, sheetError = false)
    }

    fun onNameChange(value: String) {
        _state.value = _state.value.copy(nameText = value, sheetError = false)
    }

    fun onActiveChange(active: Boolean) {
        _state.value = _state.value.copy(activeText = active)
    }

    fun saveEnvelope() {
        val current = _state.value
        if (current.nameText.isBlank()) {
            _state.value = current.copy(sheetError = true)
            return
        }
        viewModelScope.launch {
            try {
                val editingId = current.editingEnvelopeId
                if (editingId == null) {
                    repository.createEnvelope(current.nameText)
                } else {
                    repository.updateEnvelope(editingId, current.nameText, null, null, current.activeText)
                }
                _state.value = _state.value.copy(isSheetOpen = false, editingEnvelopeId = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    fun deleteEnvelope(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteEnvelope(id)
                _state.value = _state.value.copy(
                    isSheetOpen = false,
                    editingEnvelopeId = null,
                    undo = PendingUndo(id, R.string.undo_deleted_envelope)
                )
                refresh()
                holdUndo()
            } catch (error: Exception) {
                _state.value = _state.value.copy(sheetError = true)
            }
        }
    }

    // ==================== Backup ====================

    /** Writes the whole database to the file he picked. */
    fun exportBackup(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val json = repository.exportBackup(
                    appVersion = BuildConfig.VERSION_NAME,
                    createdAt = LocalDateTime.now().toString()
                )
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray())
                    } ?: error("مش قادر أكتب الملف")
                }
                val inside = BackupSummary.describe(DatabaseBackup.counts(json))
                if (inside.isEmpty()) "تم تصدير النسخة الاحتياطية (فاضية)" else "اتصدّرت النسخة: $inside"
            } catch (error: Exception) {
                "فشل التصدير: ${error.message ?: error.javaClass.simpleName}"
            }
            _state.value = _state.value.copy(backupMessage = message)
        }
    }

    /**
     * Writes the snapshot to a file in the app's own cache and hands it to the share sheet,
     * so it can go straight to Drive, WhatsApp or his own files without hunting for a folder.
     * The file lives under the one path the provider exposes, and nowhere else.
     */
    fun shareBackup(context: android.content.Context) {
        viewModelScope.launch {
            val message = try {
                val json = repository.exportBackup(
                    appVersion = BuildConfig.VERSION_NAME,
                    createdAt = LocalDateTime.now().toString()
                )
                val uri = withContext(Dispatchers.IO) {
                    val dir = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
                    val file = java.io.File(dir, BackupSummary.fileName(LocalDate.now()))
                    file.writeText(json)
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                }
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    android.content.Intent.createChooser(send, null)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                val inside = BackupSummary.describe(DatabaseBackup.counts(json))
                if (inside.isEmpty()) "النسخة جاهزة للمشاركة (فاضية)" else "النسخة جاهزة للمشاركة: $inside"
            } catch (error: Exception) {
                "فشل التصدير: ${error.message ?: error.javaClass.simpleName}"
            }
            _state.value = _state.value.copy(backupMessage = message)
        }
    }

    /**
     * A copy of what is on the phone right now, shared before a restore replaces it. The
     * restore dialog offers it because a restore has no undo of its own.
     */
    fun shareSafetyCopy(context: android.content.Context) {
        viewModelScope.launch {
            val message = try {
                val json = repository.exportBackup(
                    appVersion = BuildConfig.VERSION_NAME,
                    createdAt = LocalDateTime.now().toString()
                )
                val uri = withContext(Dispatchers.IO) {
                    val dir = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
                    val file = java.io.File(dir, BackupSummary.fileName(LocalDate.now()))
                    file.writeText(json)
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                }
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    android.content.Intent.createChooser(send, null)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                val inside = BackupSummary.describe(DatabaseBackup.counts(json))
                "نسخة الوضع الحالي جاهزة: $inside — احتفظ بها قبل ما تسترجع"
            } catch (error: Exception) {
                "فشل التصدير: ${error.message ?: error.javaClass.simpleName}"
            }
            _state.value = _state.value.copy(backupMessage = message)
        }
    }

    /**
     * Draws the month he is looking at as one picture and hands it to the share sheet, so it
     * can go to a group or a chat. The figures are the same rows the dashboard draws, read
     * once here and passed to the drawing, never recomputed on the way out.
     */
    fun shareMonthSummary(context: android.content.Context) {
        viewModelScope.launch {
            val message = try {
                val month = repository.getLatestMonth() ?: error("مفيش شهر مفتوح")
                val summary = repository.getMonthSummary(month.id)
                val spent = summary.cashSpent + summary.extraSpent
                val share = com.majek.hazmny.ui.share.MonthSummaryShare(
                    monthLabel = com.majek.hazmny.ui.format.formatMonthYear(
                        month.displayMonth,
                        month.displayYear,
                        java.util.Locale("ar", "EG")
                    ),
                    incomePiastres = summary.income,
                    spentPiastres = spent,
                    remainingPiastres = summary.income - spent,
                    envelopes = repository.getEnvelopeBalances(month.id)
                        .sortedByDescending { it.spentPiastres }
                        .map {
                            com.majek.hazmny.ui.share.ShareEnvelopeRow(
                                name = it.name,
                                spentPiastres = it.spentPiastres,
                                allocatedPiastres = it.allocatedPiastres
                            )
                        }
                )
                val uri = withContext(Dispatchers.IO) {
                    val dir = java.io.File(context.cacheDir, "shared").apply { mkdirs() }
                    val file = java.io.File(dir, "hazmny-${month.year}-${month.month}.png")
                    file.outputStream().use { out ->
                        com.majek.hazmny.ui.share.MonthSummaryImage.render(context, share)
                            .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    }
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                }
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    android.content.Intent.createChooser(send, null)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                "الملخص جاهز للمشاركة"
            } catch (error: Exception) {
                "فشل إنشاء الملخص: ${error.message ?: error.javaClass.simpleName}"
            }
            _state.value = _state.value.copy(backupMessage = message)
        }
    }

    /** Puts a backup file back, replacing everything that is there now. */
    fun importBackup(context: android.content.Context, resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val json = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("مش قادر أقرا الملف")
                }
                val report = repository.restoreBackup(json)
                // His name and photo travel inside the file; put them back on the phone
                // before anything redraws the header.
                runCatching { ProfileStore.restoreFromDatabase(context, repository) }
                refresh()
                val inside = BackupSummary.describe(report.rowCounts)
                val what = if (inside.isEmpty()) "النسخة كانت فاضية" else "رجع: $inside"
                val upgraded = if (report.migrated) {
                    " · الملف من إصدار ${report.fromVersion} واترقّى لإصدار ${report.toVersion}"
                } else {
                    ""
                }
                val skipped = if (report.skippedTables.isEmpty()) {
                    ""
                } else {
                    " · جداول مش في التطبيق ده واتخطّت: ${report.skippedTables.size}"
                }
                "$what$upgraded$skipped"
            } catch (error: Exception) {
                "فشل الاسترجاع: ${error.message ?: error.javaClass.simpleName}"
            }
            _state.value = _state.value.copy(backupMessage = message)
        }
    }

    /** His name, typed in الإعدادات: on the phone for the header, and in the data for the backup. */
    fun saveProfileName(context: android.content.Context, name: String) {
        com.majek.hazmny.data.prefs.ProfilePrefs.writeName(context, name)
        viewModelScope.launch {
            runCatching { ProfileStore.mirrorIntoDatabase(context, repository) }
        }
    }

    /** A new photo was copied into the app's folder; mirror it into the data too. */
    fun avatarChanged(context: android.content.Context) {
        viewModelScope.launch {
            runCatching { ProfileStore.mirrorIntoDatabase(context, repository) }
        }
    }

    fun dismissBackupMessage() {
        _state.value = _state.value.copy(backupMessage = null)
    }

    /** Puts the deleted envelope back in its own place in the order. */
    fun undoDelete() {
        val undo = _state.value.undo ?: return
        undoJob?.cancel()
        viewModelScope.launch {
            try {
                repository.restoreEnvelope(undo.id)
                _state.value = _state.value.copy(undo = null)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(undo = null)
            }
        }
    }

    private fun holdUndo() {
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(6_000L)
            _state.value = _state.value.copy(undo = null)
        }
    }

    fun moveEnvelope(id: Long, direction: Int) {
        viewModelScope.launch {
            try {
                repository.moveEnvelope(id, up = direction < 0)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(hasError = true)
            }
        }
    }

    // ==================== يوم القبض ====================

    /**
     * The day he is really paid on. It is asked for here, on the month he is in, because the
     * range used to stop at the 21st: whoever was paid earlier had no way to say so, and the
     * month kept a start and a name that were never his.
     */
    fun openPayday() {
        val current = _state.value
        if (!current.hasMonth || current.isMonthClosed) return
        _state.value = current.copy(isPaydayOpen = true, paydayDraft = current.payday)
    }

    fun dismissPayday() {
        _state.value = _state.value.copy(isPaydayOpen = false)
    }

    /** Steps through the real days, so 31 is followed by 1 rather than clamped at 31. */
    fun stepPayday(delta: Int) {
        val options = PaydayCalendar.OPTIONS
        val current = options.indexOf(_state.value.paydayDraft).takeIf { it >= 0 } ?: 0
        val next = Math.floorMod(current + delta, options.size)
        _state.value = _state.value.copy(paydayDraft = options[next])
    }

    fun savePayday() {
        val draft = _state.value.paydayDraft
        viewModelScope.launch {
            try {
                val latest = repository.getLatestMonth()
                if (latest != null) repository.updatePayday(latest.id, draft)
                _state.value = _state.value.copy(isPaydayOpen = false)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(isPaydayOpen = false, hasError = true)
            }
        }
    }

    fun askToCloseMonth() {
        if (_state.value.isMonthClosed) return
        _state.value = _state.value.copy(isCloseConfirmOpen = true)
    }

    fun dismissCloseConfirm() {
        _state.value = _state.value.copy(isCloseConfirmOpen = false)
    }

    fun closeMonth() {
        val month = _state.value
        viewModelScope.launch {
            try {
                val latest = repository.getLatestMonth()
                if (latest != null) repository.closeMonth(latest.id)
                _state.value = _state.value.copy(isCloseConfirmOpen = false)
                refresh()
            } catch (error: Exception) {
                _state.value = _state.value.copy(hasError = true, isCloseConfirmOpen = false)
            }
        }
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
