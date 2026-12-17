package com.yujin.record.presentation.calendar

import android.net.Uri
import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.model.Review
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

data class CalendarUiState(
    val selectedDate: LocalDate,
    val calendarState: CalendarContentUiState,
    val monthlyReviews: List<Review> = emptyList(),
    val backupState: BackupState = BackupState.Idle,
)

data class CalendarContentUiState(
    val displayedYearMonth: YearMonth,
    val cellStatesByDate: Map<LocalDate, CalendarCellUiState> = emptyMap()
)

data class CalendarCellUiState(
    val date: LocalDate,
    val reviewCount: Int = 0,
    val thumbnailUrl: Uri? = null,
)
