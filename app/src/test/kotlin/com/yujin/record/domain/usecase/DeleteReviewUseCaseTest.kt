package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.Review
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.fake.FakeReviewRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.time.Instant

class DeleteReviewUseCaseTest {

    private val repository = FakeReviewRepository()
    private val deleteReview = DeleteReviewUseCase(repository)

    private fun review(id: Long) = Review(
        id = id,
        title = "리뷰 $id",
        reviewType = ReviewType.MOVIE,
        rating = 3f,
        createdAt = Instant.parse("2026-12-06T10:00:00Z"),
        updatedAt = Instant.parse("2026-12-06T10:00:00Z"),
    )

    @Test
    fun `해당 리뷰만 지우고 Success를 돌려준다`() = runTest {
        repository.setReviews(review(1), review(2))

        val result = deleteReview(1)

        assertThat(result).isEqualTo(ReviewResult.Success(Unit))
        assertThat(repository.savedReviews).containsExactly(review(2))
    }

    @Test
    fun `삭제 중 예외가 나면 Error를 돌려주고 리뷰는 남아 있다`() = runTest {
        repository.setReviews(review(1))
        repository.error = IOException("db locked")

        val result = deleteReview(1)

        assertThat(result).isEqualTo(ReviewResult.Error)
        assertThat(repository.savedReviews).containsExactly(review(1))
    }

    @Test
    fun `CancellationException은 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val result = runCatching { deleteReview(1) }

        assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }
}
