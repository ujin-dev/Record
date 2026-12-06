package com.yujin.record.presentation.calendar.component

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import org.junit.Test

class CalendarPagerMathTest {

    private val anchor = YearMonth(2026, 12)

    @Test
    fun `같은 달 사이는 0개월이다`() {
        assertThat(betweenMonth(anchor, anchor)).isEqualTo(0)
    }

    @Test
    fun `연말에서 다음 해 연초까지는 1개월이다`() {
        assertThat(betweenMonth(YearMonth(2026, 12), YearMonth(2027, 1))).isEqualTo(1)
    }

    @Test
    fun `과거 달은 음수로 계산한다`() {
        assertThat(betweenMonth(YearMonth(2026, 1), YearMonth(2025, 12))).isEqualTo(-1)
        assertThat(betweenMonth(YearMonth(2026, 3), YearMonth(2024, 3))).isEqualTo(-24)
    }

    @Test
    fun `anchor 월은 BASE_PAGE에 놓인다`() {
        assertThat(monthToPage(anchor, anchor)).isEqualTo(BASE_PAGE)
        assertThat(pageToMonth(anchor, BASE_PAGE)).isEqualTo(anchor)
    }

    @Test
    fun `다음 페이지는 연도를 넘어 다음 달이다`() {
        assertThat(pageToMonth(anchor, BASE_PAGE + 1)).isEqualTo(YearMonth(2027, 1))
        assertThat(pageToMonth(anchor, BASE_PAGE - 12)).isEqualTo(YearMonth(2025, 12))
    }

    @Test
    fun `month를 page로 바꿨다가 되돌리면 원래 month다`() {
        listOf(
            YearMonth(2026, 12),
            YearMonth(2027, 1),
            YearMonth(2025, 2),
            YearMonth(1977, 1),
            YearMonth(2076, 11),
        ).forEach { month ->
            val page = monthToPage(anchor, month)
            assertThat(pageToMonth(anchor, page)).isEqualTo(month)
        }
    }

    @Test
    fun `anchor 기준 약 50년 전후 달까지 페이지 범위 안에 있다`() {
        assertThat(monthToPage(anchor, YearMonth(1976, 12))).isEqualTo(0)
        assertThat(monthToPage(anchor, YearMonth(2076, 11))).isEqualTo(RANGE - 1)
    }

    @Test
    fun `같은 달이면 일을 돌려준다`() {
        assertThat(LocalDate(2026, 12, 25).dayIn(YearMonth(2026, 12))).isEqualTo(25)
    }

    @Test
    fun `다른 달이면 null이다`() {
        assertThat(LocalDate(2026, 12, 25).dayIn(YearMonth(2027, 1))).isNull()
    }

    @Test
    fun `월이 같아도 연도가 다르면 null이다`() {
        assertThat(LocalDate(2026, 12, 25).dayIn(YearMonth(2025, 12))).isNull()
    }
}
