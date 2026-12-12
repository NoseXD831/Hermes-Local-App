package com.hermeslocal.app.data

import com.hermeslocal.app.data.local.ChatMessageDao
import com.hermeslocal.app.data.local.ChatMessageEntity
import com.hermeslocal.app.data.local.ConversationDao
import com.hermeslocal.app.data.local.ConversationEntity
import com.hermeslocal.app.data.model.ChatCompletionRequest
import com.hermeslocal.app.data.model.ChatMessageDto
import com.hermeslocal.app.data.model.ConnectionProfile
import com.hermeslocal.app.data.remote.ApiClientFactory
import com.hermeslocal.app.data.remote.ChatStreamParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.util.UUID

sealed interface SendMessageEvent {
    data class Delta(val textSoFar: String) : SendMessageEvent
    data object Completed : SendMessageEvent
    data class Error(val message: String) : SendMessageEvent
}

class ChatRepository(
    private val conversationDao: ConversationDao,
    private val chatMessageDao: ChatMessageDao,
) {
    fun observeConversations(): Flow<List<ConversationEntity>> = conversationDao.observeAll()

    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        chatMessageDao.observeByConversation(conversationId)

    suspend fun createConversation(modelId: String): ConversationEntity {
        val now = System.currentTimeMillis()
        val conversation = ConversationEntity(
            id = UUID.randomUUID().toString(),
            title = "Nueva conversación",
            createdAt = now,
            lastMessageAt = now,
            modelId = modelId,
        )
        conversationDao.upsert(conversation)
        return conversation
    }

    suspend fun deleteConversation(conversation: ConversationEntity) {
        chatMessageDao.deleteByConversation(conversation.id)
        conversationDao.delete(conversation)
    }

    /**
     * Envía un mensaje y transmite los deltas del streaming de vuelta. El mensaje del
     * usuario y el del asistente (mientras llega) se persisten en Room para que el
     * historial sobreviva a que se cierre la app a medio streaming.
     */
    fun sendMessage(
        profile: ConnectionProfile,
        conversation: ConversationEntity,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<SendMessageEvent> = kotlinx.coroutines.flow.flow {
        val now = System.currentTimeMillis()
        val userMessage = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversation.id,
            role = "user",
            content = userText,
            createdAt = now,
        )
        chatMessageDao.upsert(userMessage)
        conversationDao.upsert(conversation.copy(lastMessageAt = now))

        val assistantMessageId = UUID.randomUUID().toString()
        var assistantMessage = ChatMessageEntity(
            id = assistantMessageId,
            conversationId = conversation.id,
            role = "assistant",
            content = "",
            createdAt = System.currentTimeMillis(),
            isStreaming = true,
        )
        chatMessageDao.upsert(assistantMessage)

        val api = ApiClientFactory.createChatApi(profile)
        val requestMessages = (history + userMessage).map { ChatMessageDto(it.role, it.content) }
        val request = ChatCompletionRequest(model = conversation.modelId, messages = requestMessages, stream = true)

        val response = api.streamChatCompletion(request)
        val body = response.body()
        if (!response.isSuccessful || body == null) {
            emit(SendMessageEvent.Error("Hermes Agent respondió ${response.code()}"))
            assistantMessage = assistantMessage.copy(isStreaming = false)
            chatMessageDao.update(assistantMessage)
            return@flow
        }

        val accumulated = StringBuilder()
        ChatStreamParser.parse(body).collect { chunk ->
            val deltaText = chunk.choices.firstOrNull()?.delta?.content.orEmpty()
            if (deltaText.isNotEmpty()) {
                accumulated.append(deltaText)
                assistantMessage = assistantMessage.copy(content = accumulated.toString())
                chatMessageDao.update(assistantMessage)
                emit(SendMessageEvent.Delta(accumulated.toString()))
            }
        }

        assistantMessage = assistantMessage.copy(isStreaming = false)
        chatMessageDao.update(assistantMessage)
        conversationDao.upsert(conversation.copy(lastMessageAt = System.currentTimeMillis()))
        emit(SendMessageEvent.Completed)
    }.catch { throwable ->
        emit(SendMessageEvent.Error(throwable.message ?: "Error de conexión con Hermes Agent"))
    }
}
