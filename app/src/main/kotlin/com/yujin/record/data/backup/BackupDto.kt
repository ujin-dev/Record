package com.yujin.record.data.backup

import kotlinx.serialization.Serializable

/**
 * 백업 ZIP 안의 backup.json 형식.
 * Room Entity가 바뀌어도 백업 파일 형식은 [version]으로 따로 관리한다.
 */
@Serializable
data class BackupDto(
    val version: Int,
    val exportedAt: Long,
    val reviews: List<ReviewBackupDto>,
)

@Serializable
data class ReviewBackupDto(
    val id: Long,
    val title: String,
    val creatorName: String,
    val content: String,
    val type: String,
    val tags: List<String>,
    val rating: Float,
    val bookmarkId: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val images: List<ImageBackupDto>,
)

@Serializable
data class ImageBackupDto(
    val id: Long,
    val fileName: String,
    val displayOrder: Int,
)
