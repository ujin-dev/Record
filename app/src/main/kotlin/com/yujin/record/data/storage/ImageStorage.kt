package com.yujin.record.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.net.toUri
import com.yujin.record.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageStorage @Inject constructor(
    @param:ApplicationContext
    private val context: Context
) {
    private val imageDir: File
        get() = File(context.filesDir, IMAGE_DIR_NAME).apply {
            mkdirs()
        }

    /**
     * sourceUri의 이미지를 앱 내부 저장소에 복사하고, 저장된 파일 이름을 반환한다.
     * DB에는 이 파일 이름만 저장하고, 경로는 [resolveUri]로 런타임에 조합한다.
     */
    suspend fun backupImage(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val fileName = "${UUID.randomUUID()}"
        val tempFile = File(imageDir, "$fileName.tmp")
        val targetFile = File(imageDir, "$fileName.jpg")

        val inputStream = when (sourceUri.scheme?.lowercase()) {
            "http", "https" -> {
                val connection = URL(sourceUri.toString()).openConnection() as HttpURLConnection
                connection.connectTimeout = 15_000
                connection.readTimeout = 15_000
                connection.requestMethod = "GET"
                connection.connect()

                if (connection.responseCode !in 200..299) {
                    connection.disconnect()
                    throw IOException(
                        context.getString(
                            R.string.exception_image_download_failed,
                            connection.responseCode
                        )
                    )
                }

                connection.inputStream
            }

            else -> {
                context.contentResolver.openInputStream(sourceUri)
            }
        }

        try {
            requireNotNull(inputStream) {
                context.getString(R.string.exception_image_input_stream_unavailable, sourceUri)
            }
                .use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                }
            resizeAndSave(tempFile, targetFile)
        } catch (e: Exception) {
            targetFile.delete()
            throw e
        } finally {
            tempFile.delete()
        }

        targetFile.name
    }

    suspend fun deleteImages(fileNames: List<String>) = withContext(Dispatchers.IO) {
        fileNames.forEach { fileName ->
            resolveFile(fileName).delete()
        }
    }

    fun resolveUri(fileName: String): Uri = resolveFile(fileName).toUri()

    /**
     * uri가 이 저장소에 이미 저장된 이미지를 가리키면 그 파일 이름을, 아니면 null을 반환한다.
     */
    fun storedFileNameOf(uri: Uri): String? {
        if (uri.scheme?.lowercase() != "file") return null
        val file = File(uri.path ?: return null).canonicalFile
        return file.name.takeIf {
            file.parentFile == imageDir.canonicalFile && file.exists()
        }
    }

    /**
     * 저장된 이미지 파일을 반환한다. 백업 내보내기처럼 파일을 직접 읽어야 할 때 쓴다.
     */
    fun imageFile(fileName: String): File = resolveFile(fileName)

    /**
     * 백업 가져오기용 빈 임시 디렉터리를 만든다.
     * 이미지 디렉터리와 같은 파일 시스템에 두어 [replaceImagesWith]에서 rename으로 바꿀 수 있게 한다.
     */
    fun createStagingDirectory(): File {
        val stagingDir = File(context.filesDir, STAGING_DIR_NAME)
        stagingDir.deleteRecursively()
        check(stagingDir.mkdirs()) { "Failed to create staging directory" }
        return stagingDir
    }

    /**
     * 이미지 디렉터리를 [stagingDir]의 내용으로 통째로 바꾼다.
     */
    fun replaceImagesWith(stagingDir: File) {
        val currentDir = File(context.filesDir, IMAGE_DIR_NAME)
        val oldDir = File(context.filesDir, OLD_DIR_NAME)
        oldDir.deleteRecursively()

        if (currentDir.exists()) {
            check(currentDir.renameTo(oldDir)) { "Failed to move current image directory" }
        }
        if (!stagingDir.renameTo(currentDir)) {
            oldDir.renameTo(currentDir)
            error("Failed to move staging image directory")
        }
        oldDir.deleteRecursively()
    }

    /**
     * 파일 이름을 이미지 디렉터리 안의 File로 바꾼다.
     * 경로 구분자나 `..`이 들어간 이름은 디렉터리를 벗어날 수 있으므로 거부한다.
     */
    private fun resolveFile(fileName: String): File {
        require(isValidFileName(fileName)) {
            "Invalid image file name: $fileName"
        }
        return File(imageDir, fileName)
    }

    private fun resizeAndSave(input: File, targetFile: File) {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        input.inputStream().use { BitmapFactory.decodeStream(it, null, bounds) }

        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.exception_image_file_unreadable)
        }

        val maxWidth = 600
        val sampleSize = (bounds.outWidth / maxWidth).coerceAtLeast(1)

        val bitmap = BitmapFactory.Options().run {
            inSampleSize = sampleSize
            input.inputStream().use { BitmapFactory.decodeStream(it, null, this) }
        } ?: throw IOException(context.getString(R.string.exception_image_decode_failed))

        try {
            FileOutputStream(targetFile).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
            }
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        private const val IMAGE_DIR_NAME = "images"
        private const val STAGING_DIR_NAME = "images_import"
        private const val OLD_DIR_NAME = "images_old"

        /**
         * 디렉터리 밖을 가리킬 수 없는, 단일 파일 이름인지 확인한다.
         */
        fun isValidFileName(fileName: String): Boolean =
            fileName.isNotBlank() &&
                    fileName == File(fileName).name &&
                    fileName != "." && fileName != ".."
    }
}
