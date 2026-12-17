package com.yujin.record.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yujin.record.R
import com.yujin.record.domain.usecase.BackupResult
import com.yujin.record.domain.usecase.ExportBackupUseCase
import com.yujin.record.domain.usecase.ImportBackupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject
import kotlin.time.Clock

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val exportBackup: ExportBackupUseCase,
    private val importBackup: ImportBackupUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<SettingsUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    fun onAction(action: SettingsUiAction) {
        when (action) {
            SettingsUiAction.BackClicked -> emit(SettingsUiEvent.NavigateToBack)
            SettingsUiAction.ExportClicked -> onExportClick()
            is SettingsUiAction.ExportDestinationSelected -> onExportDestinationSelect(action.uri)
            SettingsUiAction.ImportClicked -> onImportClick()
            SettingsUiAction.ImportConfirmed -> onImportConfirm()
            SettingsUiAction.ImportDismissed -> setImportDialogVisible(false)
            is SettingsUiAction.ImportSourceSelected -> onImportSourceSelect(action.uri)
        }
    }

    private fun onExportClick() {
        if (_uiState.value.isProcessing) return
        emit(SettingsUiEvent.LaunchExportPicker(defaultBackupFileName()))
    }

    private fun onExportDestinationSelect(uri: String) {
        runBackupTask(
            task = { exportBackup(uri) },
            successMessage = R.string.msg_export_success,
            failureMessage = R.string.msg_export_failed,
        )
    }

    private fun onImportClick() {
        if (_uiState.value.isProcessing) return
        setImportDialogVisible(true)
    }

    private fun onImportConfirm() {
        setImportDialogVisible(false)
        emit(SettingsUiEvent.LaunchImportPicker)
    }

    private fun onImportSourceSelect(uri: String) {
        runBackupTask(
            task = { importBackup(uri) },
            successMessage = R.string.msg_import_success,
            failureMessage = R.string.msg_import_failed,
        )
    }

    private fun runBackupTask(
        task: suspend () -> BackupResult,
        successMessage: Int,
        failureMessage: Int,
    ) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true) }

        viewModelScope.launch {
            val messageRes = when (task()) {
                BackupResult.Success -> successMessage
                BackupResult.InvalidFile -> R.string.msg_import_invalid_file
                BackupResult.Failed -> failureMessage
            }
            _uiState.update { it.copy(isProcessing = false) }
            _uiEvent.emit(SettingsUiEvent.ShowSnackbar(messageRes))
        }
    }

    private fun setImportDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showImportConfirmDialog = visible) }
    }

    private fun emit(event: SettingsUiEvent) {
        viewModelScope.launch { _uiEvent.emit(event) }
    }

    @OptIn(FormatStringsInDatetimeFormats::class)
    private fun defaultBackupFileName(): String {
        val timestamp = Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .format(LocalDateTime.Format { byUnicodePattern("yyMMddHHmm") })
        return "record_backup_$timestamp.zip"
    }
}
