package com.moonlight.moonai.data

/**
 * Represents a single message in a chat conversation
 * Used for chat template formatting
 */
data class ChatMessage(
    val role: String,      // "user", "assistant", or "system"
    val content: String
)
