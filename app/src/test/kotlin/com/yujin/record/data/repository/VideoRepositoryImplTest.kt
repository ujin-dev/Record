package com.yujin.record.data.repository

import com.google.common.truth.Truth.assertThat
import com.yujin.record.data.remote.dto.CreatedByDto
import com.yujin.record.data.remote.dto.CreditsDto
import com.yujin.record.data.remote.dto.CrewDto
import com.yujin.record.data.remote.dto.MediaDto
import com.yujin.record.data.remote.dto.MovieDetailResponse
import com.yujin.record.data.remote.dto.MovieSearchResponse
import com.yujin.record.data.remote.dto.TvSeriesDetailResponse
import com.yujin.record.data.remote.model.TmdbMediaType
import com.yujin.record.domain.model.ReviewType
import com.yujin.record.fake.FakeTmdbApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException

class VideoRepositoryImplTest {

    private lateinit var api: FakeTmdbApi
    private lateinit var repository: VideoRepositoryImpl

    @Before
    fun setUp() {
        api = FakeTmdbApi()
        repository = VideoRepositoryImpl(api)
    }

    @Test
    fun `검색은 검색어와 기본 옵션(성인 포함, 한국어)으로 API를 부른다`() = runTest {
        repository.searchVideo("기생충")

        assertThat(api.searchCalls).containsExactly(
            FakeTmdbApi.SearchCall(query = "기생충", includeAdult = true, language = "ko-KR")
        )
    }

    @Test
    fun `검색 결과에서 영화와 TV만 남기고 순서를 유지한다`() = runTest {
        api.searchResponse = MovieSearchResponse(
            results = listOf(
                MediaDto(id = 1, title = "기생충", posterPath = null, mediaType = TmdbMediaType.MOVIE),
                MediaDto(id = 2, name = "봉준호", posterPath = null, mediaType = null),
                MediaDto(id = 3, name = "나의 아저씨", posterPath = null, mediaType = TmdbMediaType.TV),
            )
        )

        val videos = repository.searchVideo("q")

        assertThat(videos.map { it.id to it.type }).containsExactly(
            1 to ReviewType.MOVIE,
            3 to ReviewType.TV_SERIES,
        ).inOrder()
    }

    @Test
    fun `영화 상세는 credits를 함께 요청하고 Video로 바꾼다`() = runTest {
        api.movieDetails[10] = MovieDetailResponse(
            id = 10,
            title = "기생충",
            genres = emptyList(),
            credits = CreditsDto(
                crew = listOf(CrewDto(name = "봉준호", job = "Director", department = "Directing")),
                cast = emptyList(),
            ),
        )

        val video = repository.getDetailMovie(10)

        assertThat(api.movieDetailCalls).containsExactly(
            FakeTmdbApi.DetailCall(id = 10, appendToResponse = "credits", language = "ko-KR")
        )
        assertThat(api.tvSeriesDetailCalls).isEmpty()
        assertThat(video.type).isEqualTo(ReviewType.MOVIE)
        assertThat(video.creator).isEqualTo("봉준호")
    }

    @Test
    fun `TV 상세는 TV 엔드포인트를 부르고 Video로 바꾼다`() = runTest {
        api.tvSeriesDetails[20] = TvSeriesDetailResponse(
            id = 20,
            name = "나의 아저씨",
            genres = emptyList(),
            createdBy = listOf(CreatedByDto("박해영")),
        )

        val video = repository.getDetailTvSeries(20)

        assertThat(api.tvSeriesDetailCalls).containsExactly(
            FakeTmdbApi.DetailCall(id = 20, appendToResponse = "credits", language = "ko-KR")
        )
        assertThat(api.movieDetailCalls).isEmpty()
        assertThat(video.type).isEqualTo(ReviewType.TV_SERIES)
        assertThat(video.title).isEqualTo("나의 아저씨")
    }

    @Test
    fun `API 예외는 잡지 않고 그대로 던진다`() = runTest {
        api.error = IOException("timeout")

        val thrown = runCatching { repository.searchVideo("q") }.exceptionOrNull()

        assertThat(thrown).isInstanceOf(IOException::class.java)
        assertThat(thrown).hasMessageThat().isEqualTo("timeout")
    }
}
