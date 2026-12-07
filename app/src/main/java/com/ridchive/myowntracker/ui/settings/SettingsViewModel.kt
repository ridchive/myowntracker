package com.ridchive.myowntracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ridchive.myowntracker.domain.model.BackupPreview
import com.ridchive.myowntracker.domain.model.ImportMode
import com.ridchive.myowntracker.domain.repository.BackupRepository
import com.ridchive.myowntracker.domain.repository.PreferencesRepository
import com.ridchive.myowntracker.ui.theme.AppThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val statusMessage: String? = null,
    val pendingImportJson: String? = null,
    val pendingImportPreview: BackupPreview? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val backupRepository: BackupRepository
) : ViewModel() {

    private data class BackupUiState(
        val statusMessage: String? = null,
        val pendingImportJson: String? = null,
        val pendingImportPreview: BackupPreview? = null
    )

    private val backupState = MutableStateFlow(BackupUiState())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.observeThemeMode(),
        backupState
    ) { theme, backup ->
        SettingsUiState(
            themeMode = theme,
            statusMessage = backup.statusMessage,
            pendingImportJson = backup.pendingImportJson,
            pendingImportPreview = backup.pendingImportPreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    suspend fun generateExportJson(): String {
        return backupRepository.exportAllToJson()
    }

    fun onExportCompleted(success: Boolean, error: String? = null) {
        backupState.update {
            it.copy(
                statusMessage = if (success) {
                    "Backup JSON berhasil disimpan."
                } else {
                    error ?: "Gagal mengekspor backup JSON."
                }
            )
        }
    }

    fun onImportFileLoaded(json: String) {
        viewModelScope.launch {
            backupRepository.validateBackupJson(json)
                .onSuccess { preview ->
                    backupState.update {
                        it.copy(
                            pendingImportJson = json,
                            pendingImportPreview = preview,
                            statusMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    backupState.update {
                        it.copy(statusMessage = err.message ?: "File backup tidak valid.")
                    }
                }
        }
    }

    fun confirmImport(mode: ImportMode) {
        val json = backupState.value.pendingImportJson ?: return
        viewModelScope.launch {
            backupRepository.importFromJson(json, mode)
                .onSuccess { preview ->
                    backupState.update {
                        it.copy(
                            pendingImportJson = null,
                            pendingImportPreview = null,
                            statusMessage = "Restore berhasil: ${preview.habitCount} habit, ${preview.taskCount} task."
                        )
                    }
                }
                .onFailure { err ->
                    backupState.update {
                        it.copy(
                            pendingImportJson = null,
                            pendingImportPreview = null,
                            statusMessage = err.message ?: "Restore gagal."
                        )
                    }
                }
        }
    }

    fun dismissImportPreview() {
        backupState.update { it.copy(pendingImportJson = null, pendingImportPreview = null) }
    }

    fun clearStatusMessage() {
        backupState.update { it.copy(statusMessage = null) }
    }
}
