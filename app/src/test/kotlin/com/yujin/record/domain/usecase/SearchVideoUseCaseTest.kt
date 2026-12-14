package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.domain.model.Video
import com.yujin.record.fake.FakeVideoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class SearchVideoUseCaseTest {

    private val repository = FakeVideoRepository().apply {
        videos = listOf(
            Video(id = 1, type = ReviewType.MOVIE, title = "Interstellar"),
            Video(id = 2, type = ReviewType.TV_SERIES, title = "Stranger Things"),
        )
    }
    private val searchVideo = SearchVideoUseCase(repository)

    @Test
    fun `검색 결과가 있으면 Success를 돌려준다`() = runTest {
        val result = searchVideo("inter")

        assertThat(result).isEqualTo(
            SearchVideoResult.Success(listOf(Video(id = 1, type = ReviewType.MOVIE, title = "Interstellar")))
        )
    }

    @Test
    fun `검색어 앞뒤 공백을 제거하고 검색한다`() = runTest {
        searchVideo("  inter  ")

        assertThat(repository.searchQueries).containsExactly("inter")
    }

    @Test
    fun `빈 검색어나 공백뿐인 검색어는 Repository를 부르지 않고 EmptyQuery다`() = runTest {
        assertThat(searchVideo("")).isEqualTo(SearchVideoResult.EmptyQuery)
        assertThat(searchVideo("   ")).isEqualTo(SearchVideoResult.EmptyQuery)
        assertThat(repository.searchQueries).isEmpty()
    }

    @Test
    fun `결과가 없으면 EmptyResult다`() = runTest {
        assertThat(searchVideo("없는 제목")).isEqualTo(SearchVideoResult.EmptyResult)
    }

    @Test
    fun `Repository가 예외를 던지면 Error다`() = runTest {
        repository.error = IOException("network")

        assertThat(searchVideo("inter")).isEqualTo(SearchVideoResult.Error)
    }

    @Test
    fun `CancellationException은 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val result = runCatching { searchVideo("inter") }

        assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `runTest는 delay를 실제로 기다리지 않고 가상 시간만 흘려보낸다`() = runTest {
        repository.delayMillis = 10_000

        val startedAt = System.currentTimeMillis()
        searchVideo("inter")
        val elapsedRealMillis = System.currentTimeMillis() - startedAt

        assertThat(currentTime).isEqualTo(10_000)
        assertThat(elapsedRealMillis).isLessThan(1_000)
    }
}
