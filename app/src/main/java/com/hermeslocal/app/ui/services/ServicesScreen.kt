package com.hermeslocal.app.ui.services

import androidx.compose.runtime.*
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hermeslocal.app.data.remote.GatewayStatusDto
import com.hermeslocal.app.ui.common.ViewState
import com.hermeslocal.app.ui.theme.LocalHermesStatusColors

@Composable
fun ServicesScreen(viewModel: ServicesViewModel) {
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        when (val s = state) {
            is ViewState.Loading -> LoadingState()
            is ViewState.Loaded -> LoadedState(s.data, viewModel)
            is ViewState.Error -> ErrorState(s.message, onRetry = viewModel::refreshStatus)
            is ViewState.Empty -> EmptyDashboardState()
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyDashboardState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "No hay dashboard configurado para este perfil",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "Activa el dashboard de Hermes Agent en Termux con:\n" +
                "hermes dashboard --host 127.0.0.1\n" +
                "y configura el puerto en Ajustes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    val statusColors = LocalHermesStatusColors.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No se pudo conectar", color = statusColors.error, style = MaterialTheme.typography.titleMedium)
        Text(message, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) {
            Text("Reintentar")
        }
    }
}

@Composable
private fun LoadedState(status: GatewayStatusDto, viewModel: ServicesViewModel) {
    val statusColors = LocalHermesStatusColors.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StatusRow(label = "Estado del gateway", value = if (status.connected) "Conectado" else "Desconectado")
        StatusRow(label = "PID", value = status.pid?.toString() ?: "—")
        StatusRow(label = "Puerto", value = status.port.toString())
        StatusRow(
            label = "Tiempo de actividad",
            value = status.uptimeSeconds?.let { formatUptime(it) } ?: "—",
        )

        var action by remember { mutableStateOf("") }
        if (action.isNotEmpty()) {
            AlertDialog(onDismissRequest = { action = "" }, title = { Text("¿$action el servicio?") },
                confirmButton = { Button(onClick = {
                    when (action) {
                        "Iniciar" -> viewModel.start()
                        "Detener" -> viewModel.stop()
                        else -> viewModel.restart()
                    }
                    action = ""
                }) { Text("Confirmar") } },
                dismissButton = { OutlinedButton(onClick = { action = "" }) { Text("Cancelar") } })
        }
        Row {
            Button(onClick = { action = "Iniciar" }, enabled = !status.connected) { Text("Iniciar") }
        }
        Row {
            OutlinedButton(onClick = { action = "Detener" }, enabled = status.connected) { Text("Detener") }
        }
        Row {
            OutlinedButton(onClick = { action = "Reiniciar" }) { Text("Reiniciar") }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun formatUptime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return "${h}h ${m}m"
}
