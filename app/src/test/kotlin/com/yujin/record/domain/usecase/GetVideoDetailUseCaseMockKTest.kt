package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.domain.model.Video
import com.yujin.record.domain.repository.VideoRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException

class GetVideoDetailUseCaseMockKTest {

    private lateinit var repository: VideoRepository
    private lateinit var getVideoDetail: GetVideoDetailUseCase

    private val movie = Video(id = 10, type = ReviewType.MOVIE, title = "기생충", creator = "봉준호")
    private val tvSeries = Video(id = 10, type = ReviewType.TV_SERIES, title = "나의 아저씨")

    @Before
    fun setUp() {
        repository = mockk()
        getVideoDetail = GetVideoDetailUseCase(repository)
    }

    @Test
    fun `MOVIE는 영화 상세를 조회해 Success로 돌려준다`() = runTest {
        val idSlot = slot<Int>()
        coEvery { repository.getDetailMovie(capture(idSlot)) } returns movie

        val result = getVideoDetail(ReviewType.MOVIE, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Success(movie))
        assertThat(idSlot.captured).isEqualTo(10)
        coVerify(exactly = 1) { repository.getDetailMovie(10) }
        confirmVerified(repository)
    }

    @Test
    fun `TV_SERIES는 TV 상세를 조회해 Success로 돌려준다`() = runTest {
        coEvery { repository.getDetailTvSeries(10) } returns tvSeries

        val result = getVideoDetail(ReviewType.TV_SERIES, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Success(tvSeries))
        coVerify(exactly = 1) { repository.getDetailTvSeries(10) }
        confirmVerified(repository)
    }

    @Test
    fun `BOOK은 Repository를 부르지 않고 Error를 돌려준다`() = runTest {
        val result = getVideoDetail(ReviewType.BOOK, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Error)
        coVerify(exactly = 0) { repository.getDetailMovie(any()) }
        coVerify(exactly = 0) { repository.getDetailTvSeries(any()) }
    }

    @Test
    fun `Repository가 예외를 던지면 Error를 돌려준다`() = runTest {
        coEvery { repository.getDetailMovie(any()) } throws IOException("network")

        val result = getVideoDetail(ReviewType.MOVIE, 10)

        assertThat(result).isEqualTo(VideoDetailResult.Error)
    }

    @Test
    fun `취소 예외는 Error로 바꾸지 않고 다시 던진다`() = runTest {
        coEvery { repository.getDetailMovie(any()) } throws CancellationException("cancelled")

        val thrown = runCatching { getVideoDetail(ReviewType.MOVIE, 10) }.exceptionOrNull()

        assertThat(thrown).isInstanceOf(CancellationException::class.java)
    }
}
