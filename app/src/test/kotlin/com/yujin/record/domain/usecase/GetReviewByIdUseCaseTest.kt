package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.Review
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.fake.FakeReviewRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Instant

class GetReviewByIdUseCaseTest {

    private val repository = FakeReviewRepository()
    private val getReviewById = GetReviewByIdUseCase(repository)

    private val review = Review(
        id = 3,
        title = "제목",
        reviewType = ReviewType.BOOK,
        rating = 2.5f,
        createdAt = Instant.parse("2026-12-06T10:00:00Z"),
        updatedAt = Instant.parse("2026-12-06T10:00:00Z"),
    )

    @Test
    fun `저장된 리뷰를 Success로 감싸 돌려준다`() = runTest {
        repository.setReviews(review)

        assertThat(getReviewById(3)).isEqualTo(ReviewResult.Success(review))
    }

    @Test
    fun `없는 id면 Error를 돌려준다`() = runTest {
        repository.setReviews(review)

        assertThat(getReviewById(99)).isEqualTo(ReviewResult.Error)
    }

    @Test
    fun `CancellationException은 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val result = runCatching { getReviewById(3) }

        assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }
}
