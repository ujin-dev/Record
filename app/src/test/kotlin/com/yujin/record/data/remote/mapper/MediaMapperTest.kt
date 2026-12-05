package com.yujin.record.data.remote.mapper

import com.google.common.truth.Truth.assertThat
import com.yujin.record.data.remote.dto.CreatedByDto
import com.yujin.record.data.remote.dto.CreditsDto
import com.yujin.record.data.remote.dto.CrewDto
import com.yujin.record.data.remote.dto.MediaDto
import com.yujin.record.data.remote.dto.MovieDetailResponse
import com.yujin.record.data.remote.dto.TvSeriesDetailResponse
import com.yujin.record.data.remote.model.TmdbMediaType
import com.yujin.record.domain.model.ReviewType
import org.junit.Test

class MediaMapperTest {

    private val imageBaseUrl = "https://image.tmdb.org/t/p/original"

    private fun mediaDto(
        title: String? = null,
        name: String? = null,
        posterPath: String? = "/poster.jpg",
        mediaType: TmdbMediaType? = TmdbMediaType.MOVIE,
    ) = MediaDto(id = 1, name = name, title = title, posterPath = posterPath, mediaType = mediaType)

    @Test
    fun `title이 있으면 title을 쓴다`() {
        val dto = mediaDto(title = "영화 제목", name = "다른 이름")

        val video = dto.toVideo()

        assertThat(video?.title).isEqualTo("영화 제목")
    }

    @Test
    fun `title이 없으면 name을 쓴다`() {
        val video = mediaDto(title = null, name = "드라마 이름").toVideo()

        assertThat(video?.title).isEqualTo("드라마 이름")
    }

    @Test
    fun `title과 name이 모두 없으면 빈 문자열이다`() {
        val video = mediaDto(title = null, name = null).toVideo()

        assertThat(video?.title).isEmpty()
    }

    @Test
    fun `posterPath 앞에 이미지 base url을 붙인다`() {
        val video = mediaDto(posterPath = "/abc.jpg").toVideo()

        assertThat(video?.posterPath).isEqualTo("$imageBaseUrl/abc.jpg")
    }

    @Test
    fun `posterPath가 null이거나 비어 있으면 빈 문자열이다`() {
        assertThat(mediaDto(posterPath = null).toVideo()?.posterPath).isEmpty()
        assertThat(mediaDto(posterPath = "").toVideo()?.posterPath).isEmpty()
    }

    @Test
    fun `mediaType이 없으면 null을 돌려준다`() {
        val video = mediaDto(mediaType = null).toVideo()

        assertThat(video).isNull()
    }

    @Test
    fun `TV는 TV_SERIES 타입이 된다`() {
        val video = mediaDto(mediaType = TmdbMediaType.TV).toVideo()

        assertThat(video?.type).isEqualTo(ReviewType.TV_SERIES)
    }

    @Test
    fun `영화 상세는 Director만 골라 쉼표로 이어 creator로 쓴다`() {
        val response = MovieDetailResponse(
            id = 10,
            title = "영화",
            posterPath = null,
            genres = emptyList(),
            credits = CreditsDto(
                crew = listOf(
                    CrewDto(name = "감독1", job = "Director", department = "Directing"),
                    CrewDto(name = "작가", job = "Screenplay", department = "Writing"),
                    CrewDto(name = "감독2", job = "Director", department = "Directing"),
                ),
                cast = emptyList(),
            ),
        )

        val video = response.toVideo()

        assertThat(video.creator).isEqualTo("감독1, 감독2")
        assertThat(video.type).isEqualTo(ReviewType.MOVIE)
        assertThat(video.posterPath).isEmpty()
    }

    @Test
    fun `Director가 없으면 creator는 빈 문자열이다`() {
        val response = MovieDetailResponse(
            id = 10,
            title = "영화",
            genres = emptyList(),
            credits = CreditsDto(crew = emptyList(), cast = emptyList()),
        )

        assertThat(response.toVideo().creator).isEmpty()
    }

    @Test
    fun `TV 상세는 createdBy 이름을 쉼표로 이어 creator로 쓴다`() {
        val response = TvSeriesDetailResponse(
            id = 20,
            name = "드라마",
            posterPath = "/tv.jpg",
            genres = emptyList(),
            createdBy = listOf(CreatedByDto("작가1"), CreatedByDto("작가2")),
        )

        val video = response.toVideo()

        assertThat(video.title).isEqualTo("드라마")
        assertThat(video.creator).isEqualTo("작가1, 작가2")
        assertThat(video.type).isEqualTo(ReviewType.TV_SERIES)
        assertThat(video.posterPath).isEqualTo("$imageBaseUrl/tv.jpg")
    }
}
