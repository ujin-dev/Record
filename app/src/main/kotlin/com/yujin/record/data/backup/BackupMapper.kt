package com.yujin.record.data.backup

import com.yujin.record.data.database.model.ImageEntity
import com.yujin.record.data.database.model.ReviewEntity
import com.yujin.record.data.database.model.ReviewWithImages
import com.yujin.record.domain.model.ReviewType
import kotlin.time.Instant

fun ReviewWithImages.toBackupDto(): ReviewBackupDto = ReviewBackupDto(
    id = review.id,
    title = review.title,
    creatorName = review.creatorName,
    content = review.content,
    type = review.reviewType.name,
    tags = review.tags,
    rating = review.rating,
    bookmarkId = review.bookmarkId,
    createdAt = review.createdAt.toEpochMilliseconds(),
    updatedAt = review.updatedAt.toEpochMilliseconds(),
    images = images
        .sortedBy { it.displayOrder }
        .map { it.toBackupDto() },
)

fun ImageEntity.toBackupDto(): ImageBackupDto = ImageBackupDto(
    id = id,
    fileName = fileName,
    displayOrder = displayOrder,
)

/**
 * @throws IllegalArgumentException [ReviewBackupDto.type]이 알 수 없는 값일 때
 */
fun ReviewBackupDto.toEntity(): ReviewEntity = ReviewEntity(
    id = id,
    title = title,
    creatorName = creatorName,
    content = content,
    reviewType = ReviewType.valueOf(type),
    tags = tags,
    rating = rating,
    bookmarkId = bookmarkId,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)

fun ImageBackupDto.toEntity(reviewId: Long): ImageEntity = ImageEntity(
    id = id,
    reviewId = reviewId,
    fileName = fileName,
    displayOrder = displayOrder,
)
