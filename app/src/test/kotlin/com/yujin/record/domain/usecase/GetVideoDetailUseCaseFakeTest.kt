package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.domain.model.Video
import com.yujin.record.fake.FakeVideoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException

class GetVideoDetailUseCaseFakeTest {

    private lateinit var repository: FakeVideoRepository
    private lateinit var getVideoDetail: GetVideoDetailUseCase

    private val movie = Video(id = 10, type = ReviewType.MOVIE, title = "기생충", creator = "봉준호")
    private val tvSeries = Video(id = 10, type = ReviewType.TV_SERIES, title = "나의 아저씨")

    @Before
    fun setUp() {
        repository = FakeVideoRepository().apply { videos = listOf(movie, tvSeries) }
        getVideoDetail = GetVideoDetailUseCase(repository)
    }

    @Test
    fun `MOVIE는 영화 상세를 조회해 Success로 돌려준다`() = runTest {
        val result = getVideoDetail(ReviewType.MOVIE, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Success(movie))
        assertThat(repository.detailCalls).containsExactly(ReviewType.MOVIE to 10)
    }

    @Test
    fun `TV_SERIES는 TV 상세를 조회해 Success로 돌려준다`() = runTest {
        val result = getVideoDetail(ReviewType.TV_SERIES, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Success(tvSeries))
        assertThat(repository.detailCalls).containsExactly(ReviewType.TV_SERIES to 10)
    }

    @Test
    fun `BOOK은 Repository를 부르지 않고 Error를 돌려준다`() = runTest {
        val result = getVideoDetail(ReviewType.BOOK, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Error)
        assertThat(repository.detailCalls).isEmpty()
    }

    @Test
    fun `Repository가 예외를 던지면 Error를 돌려준다`() = runTest {
        repository.error = IOException("network")

        val result = getVideoDetail(ReviewType.MOVIE, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Error)
    }

    @Test
    fun `취소 예외는 Error로 바꾸지 않고 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val thrown = runCatching { getVideoDetail(ReviewType.MOVIE, 10) }.exceptionOrNull()

        assertThat(thrown).isInstanceOf(CancellationException::class.java)
    }
}
