package com.moonlight.moonai.data.repository

import com.moonlight.moonai.data.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun createChat(title: String, modelId: String?): String
    suspend fun getChat(chatId: String): ChatInfo?
    fun getAllChats(): Flow<List<ChatInfo>>
    suspend fun updateChatTitle(chatId: String, title: String)
    suspend fun deleteChat(chatId: String)
    
    suspend fun saveMessage(chatId: String, message: Message)
    suspend fun updateMessage(chatId: String, message: Message)
    fun getMessages(chatId: String): Flow<List<Message>>
    suspend fun getMessagesSync(chatId: String): List<Message>
    suspend fun deleteMessage(messageId: String, chatId: String)
    suspend fun getMessageCount(chatId: String): Int
}

data class ChatInfo(
    val id: String,
    val title: String,
    val modelId: String?,
    val createdAt: Long,
    val lastMessageTimestamp: Long,
    val messageCount: Int = 0
)
