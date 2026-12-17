package com.yujin.record.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.annotation.StringRes
import com.yujin.record.R
import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.usecase.BackupCoordinator
import com.yujin.record.domain.usecase.BackupResult
import com.yujin.record.domain.usecase.BackupTask
import com.yujin.record.domain.usecase.BackupTaskResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    private val backupCoordinator: BackupCoordinator,
) : ViewModel() {

    private val showImportConfirmDialog = MutableStateFlow(false)

    // 작업은 BackupCoordinator가 앱 단위로 실행하므로, 화면을 다시 열어도 진행 상태가 그대로 보인다.
    val uiState: StateFlow<SettingsUiState> = combine(
        backupCoordinator.state,
        showImportConfirmDialog,
    ) { backupState, showDialog ->
        SettingsUiState(
            isProcessing = backupState != BackupState.Idle,
            showImportConfirmDialog = showDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            isProcessing = backupCoordinator.state.value != BackupState.Idle,
        ),
    )

    private val _uiEvent = MutableSharedFlow<SettingsUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            backupCoordinator.results.collect { result ->
                _uiEvent.emit(SettingsUiEvent.ShowSnackbar(result.toMessageRes()))
            }
        }
    }

    fun onAction(action: SettingsUiAction) {
        when (action) {
            SettingsUiAction.BackClicked -> emit(SettingsUiEvent.NavigateToBack)
            SettingsUiAction.ExportClicked -> onExportClick()
            is SettingsUiAction.ExportDestinationSelected -> onExportDestinationSelect(action.uri)
            SettingsUiAction.ImportClicked -> onImportClick()
            SettingsUiAction.ImportConfirmed -> onImportConfirm()
            SettingsUiAction.ImportDismissed -> setImportDialogVisible(false)
            is SettingsUiAction.ImportSourceSelected -> onImportSourceSelect(action.uri)
            SettingsUiAction.AboutClicked -> emit(SettingsUiEvent.NavigateToAbout)
        }
    }

    private val isProcessing: Boolean
        get() = backupCoordinator.state.value != BackupState.Idle

    private fun onExportClick() {
        if (isProcessing) return
        emit(SettingsUiEvent.LaunchExportPicker(defaultBackupFileName()))
    }

    private fun onExportDestinationSelect(uri: String) {
        backupCoordinator.startExport(uri)
    }

    private fun onImportClick() {
        if (isProcessing) return
        setImportDialogVisible(true)
    }

    private fun onImportConfirm() {
        setImportDialogVisible(false)
        emit(SettingsUiEvent.LaunchImportPicker)
    }

    private fun onImportSourceSelect(uri: String) {
        backupCoordinator.startImport(uri)
    }

    private fun setImportDialogVisible(visible: Boolean) {
        showImportConfirmDialog.update { visible }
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

    @StringRes
    private fun BackupTaskResult.toMessageRes(): Int = when (result) {
        BackupResult.Success -> when (task) {
            BackupTask.Export -> R.string.msg_export_success
            BackupTask.Import -> R.string.msg_import_success
        }

        BackupResult.Failed -> when (task) {
            BackupTask.Export -> R.string.msg_export_failed
            BackupTask.Import -> R.string.msg_import_failed
        }

        BackupResult.InvalidFile -> R.string.msg_import_invalid_file
        BackupResult.AlreadyRunning -> R.string.msg_backup_already_running
    }
}
