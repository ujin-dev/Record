package com.yujin.record.fake

import com.yujin.record.domain.model.ReviewType
import com.yujin.record.domain.model.Video
import com.yujin.record.domain.repository.VideoRepository
import kotlinx.coroutines.delay

class FakeVideoRepository : VideoRepository {

    var videos: List<Video> = emptyList()
    var error: Throwable? = null
    var delayMillis: Long = 0

    val searchQueries = mutableListOf<String>()
    val detailCalls = mutableListOf<Pair<ReviewType, Int>>()

    override suspend fun searchVideo(query: String): List<Video> {
        simulateNetwork()
        searchQueries += query
        return videos.filter { it.title.contains(query, ignoreCase = true) }
    }

    override suspend fun getDetailMovie(id: Int): Video = findDetail(id, ReviewType.MOVIE)

    override suspend fun getDetailTvSeries(id: Int): Video = findDetail(id, ReviewType.TV_SERIES)

    private suspend fun findDetail(id: Int, type: ReviewType): Video {
        detailCalls += type to id
        simulateNetwork()
        return videos.firstOrNull { it.id == id && it.type == type }
            ?: throw NoSuchElementException("$type $id not found")
    }

    private suspend fun simulateNetwork() {
        if (delayMillis > 0) delay(delayMillis)
        error?.let { throw it }
    }
}
