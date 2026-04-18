package com.moonlight.moonai.data.model

import android.content.Context
import android.net.Uri
import com.moonlight.moonai.data.Model
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelFileManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { mkdirs() }

    /**
     * Validates if a file is a valid GGUF model file
     */
    fun validateGGUFFile(file: File): Boolean {
        if (!file.exists() || !file.canRead()) return false
        
        try {
            FileInputStream(file).use { input ->
                val magic = ByteArray(4)
                if (input.read(magic) != 4) return false
                
                // GGUF magic number: "GGUF" (0x47475546)
                return magic.contentEquals(byteArrayOf(0x47, 0x47, 0x55, 0x46))
            }
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Copies a model file from URI to app storage
     */
    suspend fun importModelFile(uri: Uri, fileName: String): Result<String> {
        return try {
            val destFile = File(modelsDir, fileName)
            
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(Exception("Failed to open input stream"))

            if (!validateGGUFFile(destFile)) {
                destFile.delete()
                return Result.failure(Exception("Invalid GGUF file format"))
            }

            Result.success(destFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Extracts model metadata from filename
     */
    fun extractModelMetadata(fileName: String): ModelMetadata {
        // Parse common GGUF naming patterns like:
        // llama-2-7b-chat.Q4_K_M.gguf
        // mistral-7b-instruct-v0.2.Q5_K_S.gguf
        
        val nameParts = fileName.removeSuffix(".gguf").split(".")
        val quantization = if (nameParts.size > 1) {
            nameParts[nameParts.size - 1]
        } else {
            "Unknown"
        }
        
        val modelName = if (nameParts.size > 1) {
            nameParts.dropLast(1).joinToString(".")
        } else {
            nameParts[0]
        }
        
        return ModelMetadata(
            name = modelName,
            quantization = quantization,
            description = "Imported GGUF model"
        )
    }

    /**
     * Gets the file size of a model
     */
    fun getFileSize(filePath: String): Long {
        return File(filePath).length()
    }

    /**
     * Deletes a model file
     */
    fun deleteModelFile(filePath: String): Boolean {
        return try {
            File(filePath).delete()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Gets available storage space in bytes
     */
    fun getAvailableSpace(): Long {
        return modelsDir.usableSpace
    }
}

data class ModelMetadata(
    val name: String,
    val quantization: String,
    val description: String
)
