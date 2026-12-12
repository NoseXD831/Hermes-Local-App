package com.hermeslocal.app.data.remote

import com.hermeslocal.app.BuildConfig
import com.hermeslocal.app.data.model.ConnectionProfile
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Construye un [ChatApi] para un [ConnectionProfile] dado. No hay un cliente singleton
 * global porque el usuario puede cambiar de perfil (ver ARCHITECTURE.md §6); cada
 * ViewModel pide un cliente nuevo cuando el perfil activo cambia.
 */
object ApiClientFactory {

    private const val APPLICATION_JSON = "application/json"
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun createChatApi(profile: ConnectionProfile): ChatApi {
        val scheme = if (profile.useHttps) "https" else "http"
        val baseUrl = "$scheme://${profile.host}:${profile.chatApiPort}/"

        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS) // sin timeout: el streaming puede tardar
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC // nunca BODY: podría loguear tokens
                        },
                    )
                }
            }
            .build()

        val contentType = APPLICATION_JSON.toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(ChatApi::class.java)
    }

    fun createDashboardApi(profile: ConnectionProfile): DashboardApi? {
        val port = profile.dashboardPort ?: return null
        val scheme = if (profile.useHttps) "https" else "http"
        val baseUrl = "$scheme://${profile.host}:$port/"

        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
                }
            }
            .build()

        val contentType = APPLICATION_JSON.toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(DashboardApi::class.java)
    }
}
