package com.yujin.record.data.database.mapper

import android.net.Uri
import com.yujin.record.data.database.model.ImageEntity
import com.yujin.record.domain.model.ReviewImage

fun ReviewImage.toEntity(reviewId: Long, order: Int, fileName: String) = ImageEntity(
    id = id,
    reviewId = reviewId,
    fileName = fileName,
    displayOrder = order,
)

fun ImageEntity.toImageItem(resolveUri: (String) -> Uri) = ReviewImage(
    id = id,
    uri = resolveUri(fileName),
)
