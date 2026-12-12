package com.hermeslocal.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.spacedBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val profile by viewModel.profile.collectAsState()

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Conexión con Hermes Agent", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = profile.host,
            onValueChange = viewModel::updateHost,
            label = { Text("Host (IP en tu LAN, o 127.0.0.1)") },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = profile.chatApiPort.toString(),
            onValueChange = { it.toIntOrNull()?.let(viewModel::updateChatApiPort) },
            label = { Text("Puerto API de chat (hermes api-server)") },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = profile.dashboardPort?.toString() ?: "",
            onValueChange = { text ->
                viewModel.updateDashboardPort(text.toIntOrNull())
            },
            label = { Text("Puerto del dashboard (vacío = sin administración)") },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Usar HTTPS/WSS", modifier = Modifier.weight(1f))
            Switch(checked = profile.useHttps, onCheckedChange = viewModel::updateUseHttps)
        }

        Text(
            "Hermes Agent y su dashboard no deben exponerse directamente a Internet. " +
                "Usa esta app solo en tu red local o a través de un túnel SSH.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
