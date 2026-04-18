package com.moonlight.moonai.data.model

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HuggingFaceDownloader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { mkdirs() }

    /**
     * Downloads a model from Hugging Face with progress tracking
     */
    fun downloadModel(
        url: String,
        fileName: String
    ): Flow<DownloadProgress> = flow {
        val destFile = File(modelsDir, fileName)
        var connection: HttpURLConnection? = null

        try {
            emit(DownloadProgress.Started)

            val urlConnection = URL(url).openConnection() as HttpURLConnection
            connection = urlConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 30000
            connection.readTimeout = 30000
            connection.connect()

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw Exception("Server returned HTTP ${connection.responseCode}")
            }

            val fileSize = connection.contentLengthLong
            if (fileSize <= 0) {
                throw Exception("Invalid file size")
            }

            emit(DownloadProgress.Downloading(0, fileSize))

            connection.inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalBytesRead = 0L
                    var lastEmitTime = System.currentTimeMillis()

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead

                        // Emit progress every 500ms to avoid overwhelming the UI
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastEmitTime >= 500) {
                            emit(DownloadProgress.Downloading(totalBytesRead, fileSize))
                            lastEmitTime = currentTime
                        }
                    }

                    // Emit final progress
                    emit(DownloadProgress.Downloading(totalBytesRead, fileSize))
                }
            }

            // Verify file integrity
            if (destFile.length() != fileSize) {
                destFile.delete()
                throw Exception("Downloaded file size mismatch")
            }

            emit(DownloadProgress.Completed(destFile.absolutePath))

        } catch (e: Exception) {
            destFile.delete()
            emit(DownloadProgress.Failed(e.message ?: "Download failed"))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Parses Hugging Face URL to extract repo and filename
     * Example: https://huggingface.co/TheBloke/Llama-2-7B-Chat-GGUF/resolve/main/llama-2-7b-chat.Q4_K_M.gguf
     */
    fun parseHuggingFaceUrl(url: String): HuggingFaceModel? {
        return try {
            val parts = url.split("/")
            if (parts.size < 7 || !url.contains("huggingface.co")) {
                return null
            }

            val fileName = parts.last()
            val repo = "${parts[3]}/${parts[4]}"

            HuggingFaceModel(
                repo = repo,
                fileName = fileName,
                downloadUrl = url
            )
        } catch (e: Exception) {
            null
        }
    }
}

sealed class DownloadProgress {
    data object Started : DownloadProgress()
    data class Downloading(val bytesDownloaded: Long, val totalBytes: Long) : DownloadProgress() {
        val progress: Float get() = if (totalBytes > 0) bytesDownloaded.toFloat() / totalBytes else 0f
    }
    data class Completed(val filePath: String) : DownloadProgress()
    data class Failed(val error: String) : DownloadProgress()
}

data class HuggingFaceModel(
    val repo: String,
    val fileName: String,
    val downloadUrl: String
)
