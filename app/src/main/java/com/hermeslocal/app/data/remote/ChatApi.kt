package com.hermeslocal.app.data.remote

import com.hermeslocal.app.data.model.ChatCompletionRequest
import com.hermeslocal.app.data.model.ModelsResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Streaming

/**
 * Endpoint de chat compatible con la API de OpenAI (`hermes api-server`). Esta es la
 * superficie que el usuario ya usa hoy en Termux; no se añaden campos que ese servidor
 * no soporte. Ver ARCHITECTURE.md §3.
 */
interface ChatApi {

    @Streaming
    @POST("v1/chat/completions")
    suspend fun streamChatCompletion(@Body request: ChatCompletionRequest): Response<ResponseBody>

    @GET("v1/models")
    suspend fun listModels(): ModelsResponse
}
