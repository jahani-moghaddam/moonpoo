package com.moonlight.moonai.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "models",
    indices = [Index("addedAt")]
)
data class ModelEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val filePath: String,
    val sizeBytes: Long,
    val quantization: String,
    val description: String,
    val addedAt: Long,
    val isActive: Boolean
)
