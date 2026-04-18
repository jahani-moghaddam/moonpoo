package com.moonlight.moonai.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "chats",
    indices = [Index("lastMessageTimestamp")]
)
data class ChatEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val modelId: String?,
    val createdAt: Long,
    val lastMessageTimestamp: Long
)
