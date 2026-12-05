package com.yujin.record.data.database.util

import com.yujin.record.domain.model.ReviewType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.time.Instant

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `ReviewType은 이름 문자열로 저장했다가 그대로 복원된다`() {
        ReviewType.entries.forEach { type ->
            val stored = converters.fromReviewType(type)

            assertEquals(type.name, stored)
            assertEquals(type, converters.toReviewType(stored))
        }
    }

    @Test
    fun `알 수 없는 ReviewType 문자열은 IllegalArgumentException을 던진다`() {
        assertThrows(IllegalArgumentException::class.java) {
            converters.toReviewType("UNKNOWN")
        }
    }

    @Test
    fun `문자열 리스트는 왕복 변환 후 같은 리스트다`() {
        val tags = listOf("액션", "쉼표, 포함", "\"따옴표\"")

        val restored = converters.toStringList(converters.fromStringList(tags))

        assertEquals(tags, restored)
    }

    @Test
    fun `빈 리스트도 왕복 변환된다`() {
        assertEquals(emptyList<String>(), converters.toStringList(converters.fromStringList(emptyList())))
    }

    @Test
    fun `Instant는 epoch millis로 저장했다가 복원된다`() {
        val instant = Instant.fromEpochMilliseconds(1_767_225_600_123)

        val stored = converters.fromInstant(instant)

        assertEquals(1_767_225_600_123, stored)
        assertEquals(instant, converters.toInstant(stored))
    }
}
