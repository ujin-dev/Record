package com.yujin.record.presentation.reviewform

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.Review
import com.yujin.record.domain.model.ReviewType
import org.junit.Test
import kotlin.time.Instant

class ReviewFormUiStateMapperTest {

    private val createdAt = Instant.parse("2026-12-01T10:00:00Z")
    private val updatedAt = Instant.parse("2026-12-02T10:00:00Z")

    private fun review() = Review(
        id = 7,
        title = "제목",
        creatorName = "감독",
        content = "내용",
        reviewType = ReviewType.BOOK,
        rating = 4.5f,
        tags = listOf("tag1", "tag2"),
        bookmarkId = 3,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    @Test
    fun `toReview는 제목 내용 작가명의 앞뒤 공백을 제거한다`() {
        val state = ReviewFormUiState(
            title = "  제목 ",
            content = "\n내용\n",
            creatorName = " 감독 ",
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        val result = state.toReview()

        assertThat(result.title).isEqualTo("제목")
        assertThat(result.content).isEqualTo("내용")
        assertThat(result.creatorName).isEqualTo("감독")
    }

    @Test
    fun `toReview는 태그 문자열을 손대지 않는다`() {
        val state = ReviewFormUiState(tags = listOf(" a ", "b"))

        assertThat(state.toReview().tags).containsExactly(" a ", "b").inOrder()
    }

    @Test
    fun `toReview는 화면 전용 필드를 버리고 나머지를 그대로 옮긴다`() {
        val state = review().toUiState().copy(
            overlay = Overlay.Progress,
            tagInput = "입력 중",
        )

        assertThat(state.toReview()).isEqualTo(review())
    }

    @Test
    fun `toUiState는 화면 전용 필드를 기본값으로 둔다`() {
        val state = review().toUiState()

        assertThat(state.overlay).isEqualTo(Overlay.None)
        assertThat(state.tagInput).isEmpty()
        assertThat(state.posters).isEmpty()
    }

    @Test
    fun `Review를 UiState로 바꿨다가 되돌리면 원래 Review다`() {
        assertThat(review().toUiState().toReview()).isEqualTo(review())
    }
}
