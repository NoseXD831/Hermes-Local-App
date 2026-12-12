package com.hermeslocal.app.ui.logs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.hermeslocal.app.data.ws.GatewayConnectionState
import com.hermeslocal.app.ui.theme.LocalHermesStatusColors

@Composable
fun LogsScreen(viewModel: LogsViewModel) {
    val logs by viewModel.logs.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val listState = rememberLazyListState()
    val statusColors = LocalHermesStatusColors.current

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) listState.animateScrollToItem(logs.size - 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectionBanner(connectionState)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(8.dp),
        ) {
            items(logs) { line ->
                Text(
                    text = "[${line.level}] ${line.message}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = when (line.level) {
                        "error" -> statusColors.error
                        "warn", "warning" -> statusColors.warning
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun ConnectionBanner(state: GatewayConnectionState) {
    val statusColors = LocalHermesStatusColors.current
    val (text, color) = when (state) {
        GatewayConnectionState.CONNECTED -> "Conectado — recibiendo logs en vivo" to statusColors.success
        GatewayConnectionState.CONNECTING -> "Conectando…" to statusColors.info
        GatewayConnectionState.RECONNECTING -> "Reconectando…" to statusColors.warning
        GatewayConnectionState.DISCONNECTED -> "Sin conexión al dashboard" to statusColors.error
    }
    Surface(color = color.copy(alpha = 0.15f)) {
        Box(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Text(text, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}
