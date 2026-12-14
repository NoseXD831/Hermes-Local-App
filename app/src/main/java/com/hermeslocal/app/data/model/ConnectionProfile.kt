package com.hermeslocal.app.data.model

import kotlinx.serialization.Serializable

/**
 * Un perfil de conexión local al dispositivo (host + puerto + credenciales), distinto de
 * un "perfil" del lado del servidor de Hermes. Ver ARCHITECTURE.md §6.
 */
@Serializable
data class ConnectionProfile(
    val id: String,
    val label: String,
    /** Host del Hermes Agent en Termux, ej. "192.168.1.42" o "127.0.0.1" vía túnel SSH. */
    val host: String,
    /** Puerto del endpoint de chat OpenAI-compatible (hermes api-server). */
    val chatApiPort: Int = 8000,
    /** Puerto del dashboard REST+WS (hermes dashboard), o null si no se usa administración. */
    val dashboardPort: Int? = 8787,
    val useHttps: Boolean = false,
    val servePort: Int = 9119,
    val providers: List<Provider> = emptyList(),
    val selected: String = "",
    val skills: List<Instruction> = emptyList(),
    val mcpUrls: List<String> = emptyList(),
)

@Serializable
data class Provider(val id: String, val label: String, val url: String, val key: String, val model: String)

@Serializable
data class Instruction(val name: String, val body: String, val enabled: Boolean = false)

fun ConnectionProfile.provider() = providers.find { it.id == selected }
