package com.yujin.record.presentation.calendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

sealed interface CalendarUiAction {
    data class DateClicked(val date: LocalDate) : CalendarUiAction
    data class MonthChanged(val month: YearMonth) : CalendarUiAction
    data class ReviewClicked(val reviewId: Long) : CalendarUiAction
    data object CreateReviewClicked : CalendarUiAction
    data object GoToTodayClicked : CalendarUiAction
    data object SettingsClicked : CalendarUiAction
}