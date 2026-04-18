package com.moonlight.moonai.data.repository

import com.moonlight.moonai.data.Message
import com.moonlight.moonai.data.database.ChatDao
import com.moonlight.moonai.data.database.ChatEntity
import com.moonlight.moonai.data.database.MessageDao
import com.moonlight.moonai.data.database.MessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val chatDao: ChatDao,
    private val messageDao: MessageDao
) : ChatRepository {

    override suspend fun createChat(title: String, modelId: String?): String {
        val chatId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val chat = ChatEntity(
            id = chatId,
            title = title,
            modelId = modelId,
            createdAt = now,
            lastMessageTimestamp = now
        )
        chatDao.insert(chat)
        return chatId
    }

    override suspend fun getChat(chatId: String): ChatInfo? {
        val chat = chatDao.getChatById(chatId) ?: return null
        val messageCount = messageDao.getMessageCount(chatId)
        return chat.toChatInfo(messageCount)
    }

    override fun getAllChats(): Flow<List<ChatInfo>> {
        return chatDao.getAllChats().map { chats ->
            chats.map { chat ->
                val messageCount = messageDao.getMessageCount(chat.id)
                chat.toChatInfo(messageCount)
            }
        }
    }

    override suspend fun updateChatTitle(chatId: String, title: String) {
        val chat = chatDao.getChatById(chatId) ?: return
        chatDao.update(chat.copy(title = title))
    }

    override suspend fun deleteChat(chatId: String) {
        chatDao.deleteChatWithMessages(chatId)
    }

    override suspend fun saveMessage(chatId: String, message: Message) {
        val entity = message.toEntity(chatId)
        messageDao.insert(entity)
        chatDao.updateLastMessageTimestamp(chatId, message.timestamp)
    }

    override suspend fun updateMessage(chatId: String, message: Message) {
        val entity = message.toEntity(chatId)
        // Use insert with REPLACE strategy to handle both insert and update
        messageDao.insert(entity)
    }

    override fun getMessages(chatId: String): Flow<List<Message>> {
        return messageDao.getMessagesByChatId(chatId).map { entities ->
            entities.map { it.toMessage() }
        }
    }

    override suspend fun getMessagesSync(chatId: String): List<Message> {
        return messageDao.getMessagesByChatIdSync(chatId).map { it.toMessage() }
    }

    override suspend fun deleteMessage(messageId: String, chatId: String) {
        val message = messageDao.getMessageById(messageId) ?: return
        messageDao.delete(message)
    }

    override suspend fun getMessageCount(chatId: String): Int {
        return messageDao.getMessageCount(chatId)
    }

    private fun Message.toEntity(chatId: String) = MessageEntity(
        id = id,
        chatId = chatId,
        content = content,
        isUser = isUser,
        timestamp = timestamp
    )

    private fun MessageEntity.toMessage() = Message(
        id = id,
        content = content,
        isUser = isUser,
        timestamp = timestamp
    )

    private fun ChatEntity.toChatInfo(messageCount: Int) = ChatInfo(
        id = id,
        title = title,
        modelId = modelId,
        createdAt = createdAt,
        lastMessageTimestamp = lastMessageTimestamp,
        messageCount = messageCount
    )
}
