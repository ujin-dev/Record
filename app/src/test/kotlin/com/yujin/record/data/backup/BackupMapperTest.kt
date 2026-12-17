package com.yujin.record.data.backup

import com.google.common.truth.Truth.assertThat
import com.yujin.record.data.database.model.ImageEntity
import com.yujin.record.data.database.model.ReviewEntity
import com.yujin.record.data.database.model.ReviewWithImages
import com.yujin.record.domain.model.ReviewType
import org.junit.Test
import kotlin.time.Instant

class BackupMapperTest {

    private val review = ReviewEntity(
        id = 3,
        title = "인터스텔라",
        creatorName = "크리스토퍼 놀란",
        content = "다시 봐도 좋다",
        reviewType = ReviewType.MOVIE,
        tags = listOf("SF", "우주"),
        rating = 4.5f,
        bookmarkId = 157336,
        createdAt = Instant.parse("2026-12-06T10:00:00Z"),
        updatedAt = Instant.parse("2026-12-07T11:30:00Z"),
    )

    private val images = listOf(
        ImageEntity(id = 11, reviewId = 3, fileName = "b.jpg", displayOrder = 1),
        ImageEntity(id = 10, reviewId = 3, fileName = "a.jpg", displayOrder = 0),
    )

    @Test
    fun `DTO로 바꿨다가 다시 Entity로 바꾸면 원래 값과 같다`() {
        val dto = ReviewWithImages(review, images).toBackupDto()

        assertThat(dto.toEntity()).isEqualTo(review)
        assertThat(dto.images.map { it.toEntity(dto.id) })
            .containsExactlyElementsIn(images)
    }

    @Test
    fun `이미지는 displayOrder 순서로 담긴다`() {
        val dto = ReviewWithImages(review, images).toBackupDto()

        assertThat(dto.images.map { it.fileName }).containsExactly("a.jpg", "b.jpg").inOrder()
    }

    @Test
    fun `시간은 epoch millis로 저장한다`() {
        val dto = ReviewWithImages(review, emptyList()).toBackupDto()

        assertThat(dto.createdAt).isEqualTo(review.createdAt.toEpochMilliseconds())
        assertThat(dto.updatedAt).isEqualTo(review.updatedAt.toEpochMilliseconds())
        assertThat(dto.type).isEqualTo("MOVIE")
    }
}
