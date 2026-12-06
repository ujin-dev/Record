package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.Review
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.fake.FakeReviewRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.time.Instant

class SaveReviewUseCaseTest {

    private lateinit var repository: FakeReviewRepository
    private lateinit var saveReview: SaveReviewUseCase

    private val now = Instant.parse("2026-12-06T10:00:00Z")

    private fun review(id: Long = 0, title: String = "제목") = Review(
        id = id,
        title = title,
        reviewType = ReviewType.MOVIE,
        rating = 4f,
        createdAt = now,
        updatedAt = now,
    )

    @Before
    fun setUp() {
        repository = FakeReviewRepository()
        saveReview = SaveReviewUseCase(repository)
    }

    @Test
    fun `id가 0이면 새로 저장하고 발급된 id를 돌려준다`() = runTest {
        val result = saveReview(review(id = 0))

        assertThat(result).isEqualTo(ReviewResult.Success(1L))
        assertThat(repository.savedReviews).containsExactly(review(id = 1))
        assertThat(repository.updateCalls).isEmpty()
    }

    @Test
    fun `id가 있으면 수정하고 그 id를 그대로 돌려준다`() = runTest {
        repository.setReviews(review(id = 5, title = "이전"))

        val result = saveReview(review(id = 5, title = "이후"))

        assertThat(result).isEqualTo(ReviewResult.Success(5L))
        assertThat(repository.savedReviews).containsExactly(review(id = 5, title = "이후"))
        assertThat(repository.insertCalls).isEmpty()
    }

    @Test
    fun `저장 중 예외가 나면 Error를 돌려준다`() = runTest {
        repository.error = IOException("disk full")

        val result = saveReview(review())

        assertThat(result).isEqualTo(ReviewResult.Error)
    }

    @Test
    fun `CancellationException은 Error로 바꾸지 않고 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val result = runCatching { saveReview(review()) }

        assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }
}
