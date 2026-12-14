package com.hermeslocal.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTOs del endpoint de chat compatible con la API de OpenAI que expone
 * `hermes api-server`. No se simulan campos que esa API no soporte: solo los que
 * documenta el estándar Chat Completions (mensajes, streaming, selección de modelo).
 */

@Serializable
data class ChatMessageDto(
    val role: String, // "system" | "user" | "assistant"
    val content: kotlinx.serialization.json.JsonElement,
)

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageDto>,
    val stream: Boolean,
)

@Serializable
data class ChatCompletionChunk(
    val id: String = "",
    val choices: List<ChunkChoice>,
)

@Serializable
data class ChunkChoice(
    val delta: ChunkDelta,
    @SerialName("finish_reason") val finishReason: String? = null,
)

@Serializable
data class ChunkDelta(
    val role: String? = null,
    val content: String? = null,
)

@Serializable
data class ModelsResponse(
    val data: List<ModelInfo>,
)

@Serializable
data class ModelInfo(
    val id: String,
)
