package com.yujin.record.data.backup

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.InvalidBackupException
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupFormatTest {

    private fun review(
        id: Long,
        type: String = "BOOK",
        images: List<ImageBackupDto> = emptyList(),
    ) = ReviewBackupDto(
        id = id,
        title = "리뷰 $id",
        creatorName = "",
        content = "",
        type = type,
        tags = emptyList(),
        rating = 3f,
        bookmarkId = null,
        createdAt = 0,
        updatedAt = 0,
        images = images,
    )

    private fun backup(
        vararg reviews: ReviewBackupDto,
        version: Int = BackupFormat.CURRENT_VERSION,
    ) = BackupDto(version = version, exportedAt = 0, reviews = reviews.toList())

    private fun assertInvalid(backup: BackupDto) {
        val json = BackupFormat.encode(backup)
        assertThrows(InvalidBackupException::class.java) { BackupFormat.decode(json) }
    }

    @Test
    fun `인코딩한 백업을 디코딩하면 같은 값이 나온다`() {
        val original = backup(
            review(1, images = listOf(ImageBackupDto(1, "a.jpg", 0))),
            review(2, type = "MOVIE"),
        )

        val decoded = BackupFormat.decode(BackupFormat.encode(original))

        assertThat(decoded).isEqualTo(original)
    }

    @Test
    fun `모르는 필드는 무시한다`() {
        val json = """{"version":1,"exportedAt":0,"reviews":[],"extra":"value"}"""

        assertThat(BackupFormat.decode(json).reviews).isEmpty()
    }

    @Test
    fun `JSON 형식이 깨졌으면 InvalidBackupException을 던진다`() {
        assertThrows(InvalidBackupException::class.java) { BackupFormat.decode("{not json") }
    }

    @Test
    fun `지원하지 않는 버전이면 InvalidBackupException을 던진다`() {
        assertInvalid(backup(version = BackupFormat.CURRENT_VERSION + 1))
        assertInvalid(backup(version = 0))
    }

    @Test
    fun `알 수 없는 리뷰 종류면 InvalidBackupException을 던진다`() {
        assertInvalid(backup(review(1, type = "GAME")))
    }

    @Test
    fun `리뷰 id가 겹치면 InvalidBackupException을 던진다`() {
        assertInvalid(backup(review(1), review(1)))
    }

    @Test
    fun `이미지 id나 파일 이름이 겹치면 InvalidBackupException을 던진다`() {
        assertInvalid(
            backup(
                review(1, images = listOf(ImageBackupDto(1, "a.jpg", 0))),
                review(2, images = listOf(ImageBackupDto(1, "b.jpg", 0))),
            )
        )
        assertInvalid(
            backup(
                review(1, images = listOf(ImageBackupDto(1, "a.jpg", 0))),
                review(2, images = listOf(ImageBackupDto(2, "a.jpg", 0))),
            )
        )
    }

    @Test
    fun `디렉터리를 벗어나는 이미지 파일 이름이면 InvalidBackupException을 던진다`() {
        listOf("../evil.jpg", "dir/a.jpg", "..", ".", "").forEach { fileName ->
            assertInvalid(backup(review(1, images = listOf(ImageBackupDto(1, fileName, 0)))))
        }
    }
}
