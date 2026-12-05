package com.yujin.record.presentation.calendar

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import org.junit.Test

class CalendarExtTest {

    @Test
    fun `firstDay는 그 달의 1일이다`() {
        assertThat(YearMonth(2026, 2).firstDay()).isEqualTo(LocalDate(2026, 2, 1))
    }

    @Test
    fun `toDisplayString은 연4자리 점 월2자리로 표시한다`() {
        assertThat(YearMonth(2026, 3).toDisplayString()).isEqualTo("2026.03")
        assertThat(YearMonth(2026, 12).toDisplayString()).isEqualTo("2026.12")
    }

    @Test
    fun `연말 날짜는 그 해 12월이다`() {
        assertThat(LocalDate(2026, 12, 31).toYearMonth()).isEqualTo(YearMonth(2026, 12))
    }

    @Test
    fun `연초 날짜는 다음 해 1월이다`() {
        assertThat(LocalDate(2027, 1, 1).toYearMonth()).isEqualTo(YearMonth(2027, 1))
    }

    @Test
    fun `윤년 2월 29일은 그 해 2월이다`() {
        assertThat(LocalDate(2028, 2, 29).toYearMonth()).isEqualTo(YearMonth(2028, 2))
    }
}
