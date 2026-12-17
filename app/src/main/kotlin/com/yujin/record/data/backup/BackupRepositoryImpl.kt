package com.yujin.record.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.net.toUri
import androidx.room.withTransaction
import com.yujin.record.data.database.AppDatabase
import com.yujin.record.data.database.dao.ImageDao
import com.yujin.record.data.database.dao.ReviewDao
import com.yujin.record.data.database.model.ImageEntity
import com.yujin.record.data.storage.ImageStorage
import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.model.InvalidBackupException
import com.yujin.record.domain.repository.BackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

@Singleton
class BackupRepositoryImpl @Inject constructor(
    @param:ApplicationContext
    private val context: Context,
    private val database: AppDatabase,
    private val reviewDao: ReviewDao,
    private val imageDao: ImageDao,
    private val imageStorage: ImageStorage,
    private val backupLock: BackupLock,
) : BackupRepository {

    override val backupState: StateFlow<BackupState> = backupLock.state

    override suspend fun exportTo(destinationUri: String) {
        try {
            backupLock.runBackup(BackupState.Exporting) { writeBackup(destinationUri) }
        } catch (e: Throwable) {
            // 저장 위치를 고를 때 SAF가 파일을 먼저 만들어 두므로, 실패·취소되면 빈(또는 덜 쓴) 파일이 남는다.
            deleteDocumentQuietly(destinationUri.toUri())
            throw e
        }
    }

    override suspend fun importFrom(sourceUri: String): Unit =
        backupLock.runBackup(BackupState.Importing) { restoreBackup(sourceUri) }

    private suspend fun writeBackup(destinationUri: String): Unit = withContext(Dispatchers.IO) {
        // 디스크에 파일이 없는 이미지는 백업에서 뺀다. 가져올 때 누락 이미지로 실패하지 않도록.
        val reviews = reviewDao.getAll().map { item ->
            item.copy(images = item.images.filter { it.fileExists() })
        }
        val backup = BackupDto(
            version = BackupFormat.CURRENT_VERSION,
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            reviews = reviews.map { it.toBackupDto() },
        )

        val output = context.contentResolver.openOutputStream(destinationUri.toUri(), "w")
            ?: throw IOException("Cannot open output stream: $destinationUri")

        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(BackupFormat.BACKUP_JSON_ENTRY))
            zip.write(BackupFormat.encode(backup).encodeToByteArray())
            zip.closeEntry()

            reviews.flatMap { it.images }.forEach { image ->
                zip.putNextEntry(ZipEntry(BackupFormat.IMAGE_ENTRY_PREFIX + image.fileName))
                imageStorage.imageFile(image.fileName).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private suspend fun restoreBackup(sourceUri: String): Unit = withContext(Dispatchers.IO) {
        val stagingDir = imageStorage.createStagingDirectory()
        try {
            val backup = readBackup(sourceUri.toUri(), stagingDir)
            prepareStagedImages(backup, stagingDir)

            val reviews = backup.reviews.map { it.toEntity() }
            val images = backup.reviews.flatMap { review ->
                review.images.map { it.toEntity(review.id) }
            }

            // DB 커밋 후 이미지 폴더 교체까지는 중간에 취소되면 DB와 파일이 어긋나므로 끝까지 진행한다.
            withContext(NonCancellable) {
                database.withTransaction {
                    imageDao.clear()
                    reviewDao.clear()
                    reviewDao.insertAll(reviews)
                    imageDao.insertAll(images)
                }
                imageStorage.replaceImagesWith(stagingDir)
            }
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    /**
     * ZIP을 읽어 이미지는 [stagingDir]에 풀고, backup.json을 검증해 반환한다.
     */
    private fun readBackup(uri: Uri, stagingDir: File): BackupDto {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open input stream: $uri")

        var backupJson: String? = null
        try {
            ZipInputStream(input.buffered()).use { zip ->
                generateSequence { zip.nextEntry }.forEach { entry ->
                    when {
                        entry.isDirectory -> Unit

                        entry.name == BackupFormat.BACKUP_JSON_ENTRY ->
                            backupJson = zip.readBytes().decodeToString()

                        entry.name.startsWith(BackupFormat.IMAGE_ENTRY_PREFIX) -> {
                            val fileName = entry.name.removePrefix(BackupFormat.IMAGE_ENTRY_PREFIX)
                            if (!ImageStorage.isValidFileName(fileName)) {
                                throw InvalidBackupException("Invalid zip entry: ${entry.name}")
                            }
                            File(stagingDir, fileName).outputStream().use { zip.copyTo(it) }
                        }
                    }
                }
            }
        } catch (e: ZipException) {
            throw InvalidBackupException("Corrupted zip file", e)
        }

        val json = backupJson
            ?: throw InvalidBackupException("${BackupFormat.BACKUP_JSON_ENTRY} not found")
        return BackupFormat.decode(json)
    }

    /**
     * backup.json이 가리키는 이미지가 모두 있는지 확인하고, 참조되지 않는 파일은 지운다.
     */
    private fun prepareStagedImages(backup: BackupDto, stagingDir: File) {
        val referenced = backup.reviews.flatMap { it.images }.map { it.fileName }.toSet()
        val staged = stagingDir.list()?.toSet().orEmpty()

        val missing = referenced - staged
        if (missing.isNotEmpty()) {
            throw InvalidBackupException("Missing images: $missing")
        }
        (staged - referenced).forEach { File(stagingDir, it).delete() }
    }

    private fun deleteDocumentQuietly(uri: Uri) {
        try {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }
        } catch (e: Exception) {
            // 삭제를 지원하지 않는 저장소도 있다. 정리 실패가 원래 오류를 가리지 않도록 기록만 한다.
            Log.w(TAG, "Failed to delete incomplete backup file: $uri", e)
        }
    }

    private fun ImageEntity.fileExists(): Boolean =
        ImageStorage.isValidFileName(fileName) && imageStorage.imageFile(fileName).isFile

    private companion object {
        const val TAG = "BackupRepositoryImpl"
    }
}
