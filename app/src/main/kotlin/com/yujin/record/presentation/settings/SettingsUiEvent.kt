package com.yujin.record.presentation.settings

import androidx.annotation.StringRes

sealed interface SettingsUiEvent {
    data object NavigateToBack : SettingsUiEvent
    data class LaunchExportPicker(val defaultFileName: String) : SettingsUiEvent
    data object LaunchImportPicker : SettingsUiEvent
    data object NavigateToAbout : SettingsUiEvent
    data class ShowSnackbar(@param:StringRes val messageRes: Int) : SettingsUiEvent
}
