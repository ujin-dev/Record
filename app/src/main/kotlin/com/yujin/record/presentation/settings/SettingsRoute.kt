package com.yujin.record.presentation.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private const val BACKUP_MIME_TYPE = "application/zip"

// 파일 관리자에 따라 ZIP을 다른 MIME 타입으로 알려주기도 해서 함께 허용한다.
private val IMPORT_MIME_TYPES = arrayOf(
    BACKUP_MIME_TYPE,
    "application/x-zip-compressed",
    "application/octet-stream",
)

@Composable
fun SettingsRoute(
    onBackClick: () -> Unit,
    onNavigateToAbout: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)
    ) { uri ->
        uri?.let { viewModel.onAction(SettingsUiAction.ExportDestinationSelected(it.toString())) }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onAction(SettingsUiAction.ImportSourceSelected(it.toString())) }
    }

    val resources = LocalResources.current
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                SettingsUiEvent.NavigateToBack -> onBackClick()
                is SettingsUiEvent.LaunchExportPicker -> exportLauncher.launch(event.defaultFileName)
                SettingsUiEvent.LaunchImportPicker -> importLauncher.launch(IMPORT_MIME_TYPES)
                SettingsUiEvent.NavigateToAbout -> onNavigateToAbout()
                is SettingsUiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(
                    resources.getString(event.messageRes)
                )
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
    )
}
