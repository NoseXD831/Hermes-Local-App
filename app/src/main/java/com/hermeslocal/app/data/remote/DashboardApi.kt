package com.hermeslocal.app.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Endpoints REST del dashboard de Hermes Agent (`hermes dashboard`) para administración:
 * control de servicio y estado del gateway. Logs en vivo y eventos de cron/skills viajan
 * por el WebSocket (ver DashboardGatewayClient), no por aquí. Ver ARCHITECTURE.md §3-4.
 */
interface DashboardApi {

    @GET("api/status")
    suspend fun getStatus(): GatewayStatusDto

    @POST("api/service/start")
    suspend fun startService()

    @POST("api/service/stop")
    suspend fun stopService()

    @POST("api/service/restart")
    suspend fun restartService()

    @GET("api/cron")
    suspend fun listCronJobs(): List<CronJobDto>

    @GET("api/skills")
    suspend fun listSkills(): List<SkillDto>
}

@Serializable
data class GatewayStatusDto(
    val pid: Int?,
    val uptimeSeconds: Long?,
    val port: Int,
    val connected: Boolean,
)

@Serializable
data class CronJobDto(
    val id: String,
    val schedule: String,
    val description: String,
    val enabled: Boolean,
    val lastRunAt: Long? = null,
    val lastRunStatus: String? = null, // "success" | "error" | null si nunca corrió
)

@Serializable
data class SkillDto(
    val id: String,
    val name: String,
    val description: String,
    val enabled: Boolean,
)
