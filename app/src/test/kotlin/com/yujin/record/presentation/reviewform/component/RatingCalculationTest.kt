package com.yujin.record.presentation.reviewform.component

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class RatingCalculationTest(
    private val x: Float,
    private val expected: Float,
    @Suppress("unused") private val description: String,
) {

    companion object {
        private const val WIDTH = 500

        @JvmStatic
        @Parameterized.Parameters(name = "{index}: x={0} → {1} ({2})")
        fun data(): List<Array<Any>> = listOf(
            arrayOf(-10f, 0.5f, "왼쪽 밖으로 드래그해도 최솟값 0.5"),
            arrayOf(0f, 0.5f, "맨 왼쪽은 0점이 아니라 0.5"),
            arrayOf(49.9f, 0.5f, "첫 별 절반 직전"),
            arrayOf(50f, 1.0f, "첫 별 절반 지점"),
            arrayOf(99.9f, 1.0f, "첫 별 끝 직전"),
            arrayOf(100f, 1.5f, "두 번째 별 시작"),
            arrayOf(250f, 3.0f, "세 번째 별 절반"),
            arrayOf(449.9f, 4.5f, "마지막 별 절반 직전"),
            arrayOf(450f, 5.0f, "마지막 별 절반 지점"),
            arrayOf(500f, 5.0f, "맨 오른쪽"),
            arrayOf(600f, 5.0f, "오른쪽 밖으로 드래그해도 최댓값 5.0"),
        )
    }

    @Test
    fun `x 좌표를 0_5 단위 별점으로 바꾼다`() {
        assertThat(calculateRating(x, WIDTH)).isEqualTo(expected)
    }
}
