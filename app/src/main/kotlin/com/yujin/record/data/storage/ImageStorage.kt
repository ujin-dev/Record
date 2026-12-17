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
        get() = File(context.filesDir, "images").apply {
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
     * 파일 이름을 이미지 디렉터리 안의 File로 바꾼다.
     * 경로 구분자나 `..`이 들어간 이름은 디렉터리를 벗어날 수 있으므로 거부한다.
     */
    private fun resolveFile(fileName: String): File {
        require(
            fileName.isNotBlank() &&
                    fileName == File(fileName).name &&
                    fileName != "." && fileName != ".."
        ) {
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
}
