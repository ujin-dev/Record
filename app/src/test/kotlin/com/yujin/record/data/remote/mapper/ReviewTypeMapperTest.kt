package com.yujin.record.data.remote.mapper

import com.yujin.record.data.remote.model.TmdbMediaType
import com.yujin.record.domain.model.ReviewType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewTypeMapperTest {

    @Test
    fun `MOVIE는 ReviewType MOVIE로 변환된다`() {
        assertEquals(ReviewType.MOVIE, TmdbMediaType.MOVIE.toReviewType())
    }

    @Test
    fun `TV는 ReviewType TV_SERIES로 변환된다`() {
        assertEquals(ReviewType.TV_SERIES, TmdbMediaType.TV.toReviewType())
    }

    @Test
    fun `null이면 null을 돌려준다`() {
        val mediaType: TmdbMediaType? = null

        assertNull(mediaType.toReviewType())
    }
}
