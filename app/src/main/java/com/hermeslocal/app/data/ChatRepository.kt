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
import kotlinx.coroutines.flow.first
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.*
import com.hermeslocal.app.data.model.provider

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
        image: String? = null,
        retry: ChatMessageEntity? = null,
    ): Flow<SendMessageEvent> = kotlinx.coroutines.flow.flow {
        val now = System.currentTimeMillis()
        val userMessage = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversation.id,
            role = "user",
            content = userText,
            createdAt = now,
        )
        val model = profile.provider()?.model ?: conversation.modelId
        val api = ApiClientFactory.createChatApi(profile)
        val messages = mutableListOf<ChatMessageDto>()
        profile.skills.filter { it.enabled }.forEach {
            messages += ChatMessageDto("system", JsonPrimitive(it.body))
        }
        history.filter { it.content.isNotBlank() }.forEach {
            messages += ChatMessageDto(it.role, JsonPrimitive(it.content))
        }
        val content = if (image == null) JsonPrimitive(userText) else buildJsonArray {
            addJsonObject { put("type", "text"); put("text", userText) }
            addJsonObject {
                put("type", "image_url")
                putJsonObject("image_url") { put("url", image) }
            }
        }
        messages += ChatMessageDto("user", content)
        if (retry == null) chatMessageDao.upsert(userMessage)
        conversationDao.upsert(conversation.copy(lastMessageAt = now,
            title = if (history.isEmpty()) userText.take(50).substringBefore('\n') else conversationDao.observeAll().first().find { it.id == conversation.id }?.title ?: conversation.title))
        val response = api.streamChatCompletion(ChatCompletionRequest(model, messages, true))
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            error("HTTP ${response.code()} · Comprueba el modelo, la URL y la clave")
        }
        val body = response.body() ?: error("Respuesta vacía")
        var answer = retry ?: ChatMessageEntity(UUID.randomUUID().toString(), conversation.id,
            "assistant", "", System.currentTimeMillis())
        val accumulated = StringBuilder()
        try {
            coroutineScope {
                val closer = launch(start = CoroutineStart.UNDISPATCHED) {
                    try { awaitCancellation() } finally { body.close() }
                }
                try {
                    ChatStreamParser.parse(body).collect { chunk ->
                        val delta = chunk.choices.firstOrNull()?.delta?.content.orEmpty()
                        if (delta.isNotEmpty()) {
                            accumulated.append(delta)
                            answer = answer.copy(content = accumulated.toString(), isStreaming = true)
                            chatMessageDao.upsert(answer)
                            emit(SendMessageEvent.Delta(answer.content))
                        }
                    }
                } finally { closer.cancel() }
            }
            check(accumulated.isNotEmpty()) { "El proveedor no devolvió texto por streaming" }
        } finally {
            withContext(NonCancellable) {
                if (accumulated.isNotEmpty()) chatMessageDao.update(answer.copy(isStreaming = false))
            }
        }
        emit(SendMessageEvent.Completed)
    }.flowOn(Dispatchers.IO).catch { throwable ->
        emit(SendMessageEvent.Error(throwable.message ?: "Error de conexión"))
    }
}
