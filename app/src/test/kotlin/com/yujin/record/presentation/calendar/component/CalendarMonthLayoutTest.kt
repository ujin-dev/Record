package com.yujin.record.presentation.calendar.component

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import org.junit.Test

class CalendarMonthLayoutTest {

    @Test
    fun `일요일에 시작하는 28일짜리 달은 빈칸 없이 4주다`() {
        val weeks = buildMonthWeeks(YearMonth(2026, 2))

        assertThat(weeks).hasSize(4)
        assertThat(weeks.flatten()).doesNotContain(null)
        assertThat(weeks.first().first()).isEqualTo(LocalDate(2026, 2, 1))
        assertThat(weeks.last().last()).isEqualTo(LocalDate(2026, 2, 28))
    }

    @Test
    fun `토요일에 시작하는 31일짜리 달은 6주다`() {
        val weeks = buildMonthWeeks(YearMonth(2026, 8))

        assertThat(weeks).hasSize(6)
        assertThat(weeks.first().take(6)).containsExactly(null, null, null, null, null, null)
        assertThat(weeks.first().last()).isEqualTo(LocalDate(2026, 8, 1))
    }

    @Test
    fun `윤년 2월은 29일까지 들어간다`() {
        val weeks = buildMonthWeeks(YearMonth(2028, 2))

        assertThat(weeks).hasSize(5)
        assertThat(weeks.flatten().filterNotNull().last()).isEqualTo(LocalDate(2028, 2, 29))
    }

    @Test
    fun `모든 주는 7칸이다`() {
        listOf(YearMonth(2026, 2), YearMonth(2026, 3), YearMonth(2026, 8), YearMonth(2028, 2))
            .forEach { month ->
                buildMonthWeeks(month).forEach { week -> assertThat(week).hasSize(7) }
            }
    }

    @Test
    fun `null이 아닌 칸은 그 달의 1일부터 말일까지 순서대로다`() {
        val month = YearMonth(2026, 3)

        val days = buildMonthWeeks(month).flatten().filterNotNull()

        assertThat(days).containsExactlyElementsIn((1..31).map { LocalDate(2026, 3, it) }).inOrder()
    }
}
