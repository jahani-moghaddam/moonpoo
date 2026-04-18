package com.moonlight.moonai.data

data class Model(
    val id: String,
    val name: String,
    val filePath: String,
    val sizeBytes: Long,
    val quantization: String,
    val description: String,
    val addedAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = false
)
