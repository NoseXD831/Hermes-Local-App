package com.hermeslocal.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Una conversación. El título se deriva del primer mensaje si el usuario no pone uno. */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val lastMessageAt: Long,
    val modelId: String,
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val createdAt: Long,
    /** true mientras el mensaje del asistente todavía está llegando por streaming. */
    val isStreaming: Boolean = false,
)
