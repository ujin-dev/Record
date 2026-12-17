package com.yujin.record.data.backup

import com.yujin.record.data.storage.ImageStorage
import com.yujin.record.domain.model.InvalidBackupException
import com.yujin.record.domain.model.ReviewType
import kotlinx.serialization.json.Json

/**
 * 백업 ZIP의 구성과 backup.json 직렬화/검증 규칙.
 *
 * ```
 * record_backup.zip
 * ├── backup.json
 * └── images/<fileName>
 * ```
 */
object BackupFormat {
    const val CURRENT_VERSION = 1
    const val BACKUP_JSON_ENTRY = "backup.json"
    const val IMAGE_ENTRY_PREFIX = "images/"

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(backup: BackupDto): String = json.encodeToString(backup)

    /**
     * backup.json 문자열을 읽고 내용을 검증한다.
     * @throws InvalidBackupException 형식이 잘못되었거나 지원하지 않는 버전일 때
     */
    fun decode(text: String): BackupDto {
        val backup = try {
            json.decodeFromString<BackupDto>(text)
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("Malformed backup.json", e)
        }
        validate(backup)
        return backup
    }

    private fun validate(backup: BackupDto) {
        if (backup.version !in 1..CURRENT_VERSION) {
            throw InvalidBackupException("Unsupported backup version: ${backup.version}")
        }

        val reviewIds = backup.reviews.map { it.id }
        if (reviewIds.size != reviewIds.toSet().size) {
            throw InvalidBackupException("Duplicated review id")
        }

        val reviewTypes = ReviewType.entries.map { it.name }.toSet()
        backup.reviews.firstOrNull { it.type !in reviewTypes }?.let {
            throw InvalidBackupException("Unknown review type: ${it.type}")
        }

        val images = backup.reviews.flatMap { it.images }
        if (images.size != images.map { it.id }.toSet().size) {
            throw InvalidBackupException("Duplicated image id")
        }
        if (images.size != images.map { it.fileName }.toSet().size) {
            throw InvalidBackupException("Duplicated image file name")
        }
        images.firstOrNull { !ImageStorage.isValidFileName(it.fileName) }?.let {
            throw InvalidBackupException("Invalid image file name: ${it.fileName}")
        }
    }
}
