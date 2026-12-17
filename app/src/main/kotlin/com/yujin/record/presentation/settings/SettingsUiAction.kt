package com.yujin.record.presentation.settings

sealed interface SettingsUiAction {
    data object BackClicked : SettingsUiAction
    data object ExportClicked : SettingsUiAction
    data class ExportDestinationSelected(val uri: String) : SettingsUiAction
    data object ImportClicked : SettingsUiAction
    data object ImportConfirmed : SettingsUiAction
    data object ImportDismissed : SettingsUiAction
    data class ImportSourceSelected(val uri: String) : SettingsUiAction
    data object AboutClicked : SettingsUiAction
}
