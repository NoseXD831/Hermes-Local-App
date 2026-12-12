package com.hermeslocal.app.ui.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hermeslocal.app.data.model.ConnectionProfile
import com.hermeslocal.app.data.ws.DashboardGatewayClient
import com.hermeslocal.app.data.ws.GatewayConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class LogLine(val timestampMillis: Long, val level: String, val message: String)

/**
 * Logs en vivo del gateway, recibidos por WebSocket (no polling). El cliente se conecta
 * al abrir la pantalla y se desconecta explícitamente al cerrarla (ver
 * ARCHITECTURE.md §8, DashboardGatewayClient).
 */
class LogsViewModel(profile: ConnectionProfile) : ViewModel() {

    private val gatewayClient = DashboardGatewayClient(profile, viewModelScope)

    val connectionState: StateFlow<GatewayConnectionState> = gatewayClient.connectionState

    private val _logs = MutableStateFlow<List<LogLine>>(emptyList())
    val logs: StateFlow<List<LogLine>> = _logs.asStateFlow()

    init {
        gatewayClient.incomingMessages
            .onEach { message ->
                // El contrato JSON-RPC notifica eventos de log como
                // {"method":"log","params":{"level":...,"message":...,"ts":...}}
                val method = message["method"]?.jsonPrimitive?.content
                if (method == "log") {
                    val params = message["params"]?.jsonObject ?: return@onEach
                    val line = LogLine(
                        timestampMillis = params["ts"]?.jsonPrimitive?.content?.toLongOrNull()
                            ?: System.currentTimeMillis(),
                        level = params["level"]?.jsonPrimitive?.content ?: "info",
                        message = params["message"]?.jsonPrimitive?.content ?: "",
                    )
                    _logs.value = (_logs.value + line).takeLast(MAX_LINES_KEPT)
                }
            }
            .launchIn(viewModelScope)

        gatewayClient.connect()
    }

    override fun onCleared() {
        super.onCleared()
        gatewayClient.disconnect()
    }

    private companion object {
        const val MAX_LINES_KEPT = 500
    }
}
