package com.yujin.record.presentation.about

sealed interface AboutUiAction {
    data object BackClicked : AboutUiAction
    data object TmdbClicked : AboutUiAction
}
