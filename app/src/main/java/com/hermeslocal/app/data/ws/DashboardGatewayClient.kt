package com.hermeslocal.app.data.ws

import com.hermeslocal.app.data.model.ConnectionProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.atomic.AtomicInteger
import okio.ByteString

enum class GatewayConnectionState { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING }

/**
 * Cliente del "Gateway JSON-RPC 2.0 por WebSocket" que expone `hermes dashboard`, usado
 * para administración real (iniciar/detener/reiniciar, logs, cron, skills — ver
 * ARCHITECTURE.md §3 y §8). Un singleton por perfil activo, con reconexión automática
 * con backoff exponencial, siguiendo el patrón de HermesWsClient de Hermes Mobile.
 *
 * Si el dashboard no está corriendo en el host configurado, este cliente se queda en
 * DISCONNECTED/RECONNECTING indefinidamente en vez de simular datos — las pantallas de
 * administración deben mostrar ese estado explícitamente.
 */
class DashboardGatewayClient(
    private val profile: ConnectionProfile,
    private val scope: CoroutineScope,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder().build()
    private var webSocket: WebSocket? = null
    private val requestIdCounter = AtomicInteger(0)
    private var reconnectAttempts = 0
    private var explicitlyDisconnected = false

    private val _connectionState = MutableStateFlow(GatewayConnectionState.DISCONNECTED)
    val connectionState: StateFlow<GatewayConnectionState> = _connectionState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<JsonObject>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<JsonObject> = _incomingMessages.asSharedFlow()

    fun connect() {
        if (profile.dashboardPort == null) {
            _connectionState.value = GatewayConnectionState.DISCONNECTED
            return
        }
        explicitlyDisconnected = false
        openSocket()
    }

    fun disconnect() {
        explicitlyDisconnected = true
        webSocket?.close(NORMAL_CLOSURE_CODE, "Cierre explícito del usuario")
        webSocket = null
        _connectionState.value = GatewayConnectionState.DISCONNECTED
    }

    /** Envía una llamada JSON-RPC 2.0. No ejecuta comandos de shell arbitrarios: el
     * [method] debe ser una de las operaciones tipadas que define el contrato del
     * gateway (ver ARCHITECTURE.md §7, "evitar comandos arbitrarios"). */
    fun call(method: String, params: JsonObject) {
        val id = requestIdCounter.incrementAndGet()
        val payload = buildJsonRpcRequest(id, method, params)
        webSocket?.send(payload)
    }

    private fun openSocket() {
        _connectionState.value = if (reconnectAttempts == 0) {
            GatewayConnectionState.CONNECTING
        } else {
            GatewayConnectionState.RECONNECTING
        }

        val scheme = if (profile.useHttps) "wss" else "ws"
        val url = "$scheme://${profile.host}:${profile.dashboardPort}/gateway"
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: okhttp3.Response) {
                    reconnectAttempts = 0
                    _connectionState.value = GatewayConnectionState.CONNECTED
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching { json.parseToJsonElement(text) as? JsonObject }
                        .getOrNull()
                        ?.let { scope.launch { _incomingMessages.emit(it) } }
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    // El contrato del gateway es texto JSON; frames binarios se ignoran.
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    scheduleReconnectIfNeeded()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
                    scheduleReconnectIfNeeded()
                }
            },
        )
    }

    private fun scheduleReconnectIfNeeded() {
        if (explicitlyDisconnected) {
            _connectionState.value = GatewayConnectionState.DISCONNECTED
            return
        }
        _connectionState.value = GatewayConnectionState.RECONNECTING
        reconnectAttempts++
        val backoffMillis = minOf(MAX_BACKOFF_MS, BASE_BACKOFF_MS * (1L shl minOf(reconnectAttempts, 6)))
        scope.launch {
            delay(backoffMillis)
            if (!explicitlyDisconnected) openSocket()
        }
    }

    private fun buildJsonRpcRequest(id: Int, method: String, params: JsonObject): String =
        """{"jsonrpc":"2.0","id":$id,"method":"$method","params":$params}"""

    private companion object {
        const val NORMAL_CLOSURE_CODE = 1000
        const val BASE_BACKOFF_MS = 1000L
        const val MAX_BACKOFF_MS = 30_000L
    }
}
