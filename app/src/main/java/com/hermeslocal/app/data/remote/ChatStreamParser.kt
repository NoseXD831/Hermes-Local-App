package com.hermeslocal.app.data.remote

import com.hermeslocal.app.data.model.ChatCompletionChunk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import java.io.BufferedReader

/**
 * Parsea el formato Server-Sent Events que usa el endpoint de chat completions en modo
 * streaming: líneas `data: {json}` terminadas en `data: [DONE]`. Es el formato estándar
 * de la API de OpenAI que `hermes api-server` replica; no se inventa ningún framing
 * propio (ver ARCHITECTURE.md §3, "no simules funcionalidades que Hermes no provea").
 */
object ChatStreamParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(body: ResponseBody): Flow<ChatCompletionChunk> = flow {
        body.byteStream().bufferedReader().use { reader: BufferedReader ->
            reader.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (!line.startsWith("data:")) return@forEach

                val payload = line.removePrefix("data:").trim()
                if (payload == "[DONE]" || payload.isEmpty()) return@forEach

                runCatching { json.decodeFromString<ChatCompletionChunk>(payload) }
                    .onSuccess { emit(it) }
                // Un chunk que no parsea se ignora en vez de romper el stream entero;
                // el repositorio de más arriba decide si eso cuenta como error de conexión.
            }
        }
    }
}
