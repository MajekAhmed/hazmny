package com.majek.hazmny.ui.importer

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majek.hazmny.data.legacy.LegacyBackupReader
import com.majek.hazmny.data.legacy.LegacyImportPlan
import com.majek.hazmny.data.legacy.LegacyPlanner
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.data.repository.LegacyImportPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * استيراد بيانات النسخة القديمة: read his 1.2 file, work out what it would do, show that,
 * and only write when he says so.
 *
 * Reading and writing are deliberately two steps. A file that cannot be read never reaches
 * the database, and a preview he has not agreed to never becomes rows.
 */
class LegacyImportViewModel(private val repository: HazmnyRepository) : ViewModel() {

    data class UiState(
        val isLoading: Boolean = false,
        val preview: LegacyImportPreview? = null,
        val plan: LegacyImportPlan? = null,
        /** Set once the import has run: what it did, in one line. */
        val message: String? = null,
        val error: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun onFileChosen(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _state.value = UiState(isLoading = true)
            try {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("مش قادر أقرا الملف")
                }
                val plan = LegacyPlanner.plan(LegacyBackupReader.parse(text))
                val preview = repository.previewLegacyImport(plan)
                _state.value = UiState(preview = preview, plan = plan)
            } catch (error: Exception) {
                _state.value = UiState(error = error.message ?: error.javaClass.simpleName)
            }
        }
    }

    fun confirm() {
        val plan = _state.value.plan ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val result = repository.importLegacy(plan)
                _state.value = UiState(
                    message = "اتسجل ${result.rowsWritten} صف في ${result.monthsTouched} شهر"
                )
            } catch (error: Exception) {
                _state.value = UiState(error = error.message ?: error.javaClass.simpleName)
            }
        }
    }

    fun dismiss() {
        _state.value = UiState()
    }

    class Factory(private val repository: HazmnyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LegacyImportViewModel(repository) as T
        }
    }
}
