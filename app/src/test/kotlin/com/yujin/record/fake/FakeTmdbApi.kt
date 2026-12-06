package com.yujin.record.fake

import com.yujin.record.data.remote.TmdbApi
import com.yujin.record.data.remote.dto.MovieDetailResponse
import com.yujin.record.data.remote.dto.MovieSearchResponse
import com.yujin.record.data.remote.dto.TvSeriesDetailResponse

class FakeTmdbApi : TmdbApi {

    var searchResponse = MovieSearchResponse(results = emptyList())
    val movieDetails = mutableMapOf<Int, MovieDetailResponse>()
    val tvSeriesDetails = mutableMapOf<Int, TvSeriesDetailResponse>()
    var error: Throwable? = null

    data class SearchCall(val query: String, val includeAdult: Boolean, val language: String)
    data class DetailCall(val id: Int, val appendToResponse: String, val language: String)

    val searchCalls = mutableListOf<SearchCall>()
    val movieDetailCalls = mutableListOf<DetailCall>()
    val tvSeriesDetailCalls = mutableListOf<DetailCall>()

    override suspend fun searchVideo(
        query: String,
        includeAdult: Boolean,
        language: String,
    ): MovieSearchResponse {
        searchCalls += SearchCall(query, includeAdult, language)
        error?.let { throw it }
        return searchResponse
    }

    override suspend fun getDetailMovie(
        movieId: Int,
        appendToResponse: String,
        language: String,
    ): MovieDetailResponse {
        movieDetailCalls += DetailCall(movieId, appendToResponse, language)
        error?.let { throw it }
        return movieDetails[movieId] ?: throw NoSuchElementException("movie $movieId not found")
    }

    override suspend fun getDetailTVSeries(
        seriesId: Int,
        appendToResponse: String,
        language: String,
    ): TvSeriesDetailResponse {
        tvSeriesDetailCalls += DetailCall(seriesId, appendToResponse, language)
        error?.let { throw it }
        return tvSeriesDetails[seriesId] ?: throw NoSuchElementException("tv $seriesId not found")
    }
}
