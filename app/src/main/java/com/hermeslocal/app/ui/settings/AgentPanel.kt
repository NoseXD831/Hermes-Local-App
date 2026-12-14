package com.hermeslocal.app.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.hermeslocal.app.data.model.*
import com.hermeslocal.app.ui.nav.HermesDestination as Page
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrl

import com.hermeslocal.app.data.ws.ServeClient

@Composable
internal fun AgentPanel(vm: SettingsViewModel, p: ConnectionProfile) {
    var host by remember { mutableStateOf(p.host) }
    var port by remember { mutableStateOf(p.servePort.toString()) }
    var api by remember { mutableStateOf(p.chatApiPort.toString()) }
    var dashboard by remember { mutableStateOf(p.dashboardPort?.toString().orEmpty()) }
    var tls by remember { mutableStateOf(p.useHttps) }
    var status by remember { mutableStateOf("Desconectado") }
    var url by remember { mutableStateOf("") }
    Text("Termux · hermes serve", style = MaterialTheme.typography.titleMedium)
    Text("Sesión local · se desconecta al salir. El chat mantiene su proveedor.")
    if (url.isEmpty()) {
        Field("Host", host) { host = it.trim() }
        Field("Puerto de serve", port) { port = it }
        Row { Checkbox(tls, { tls = it }); Text("HTTPS", Modifier.padding(top = 12.dp)) }
        Text("Servicios opcionales separados", style = MaterialTheme.typography.titleSmall)
        Field("Puerto de api-server", api) { api = it }
        Field("Dashboard clásico (opcional)", dashboard) { dashboard = it }
        fun save(): String? {
            val origin = runCatching {
                okhttp3.HttpUrl.Builder().scheme(if (tls) "https" else "http").host(host)
                    .port(port.toInt()).build()
            }.getOrNull()
            if (origin == null || api.toIntOrNull() !in 1..65535 ||
                (dashboard.isNotBlank() && dashboard.toIntOrNull() !in 1..65535)) {
                status = "Revisa el host y los puertos"
                return null
            }
            vm.updateProfile { it.copy(host = origin.host, servePort = origin.port, useHttps = tls,
                dashboardPort = dashboard.toIntOrNull(), chatApiPort = api.toInt()) }
            status = "Guardado"
            return origin.toString()
        }
        OutlinedButton(onClick = { save() }) { Text("Guardar") }
        Button(onClick = {
            val target = save()
            if (target != null) {
                if (!tls && target.toHttpUrl().host !in listOf("127.0.0.1", "localhost", "::1")) {
                    status = "Usa HTTPS para abrir el panel remoto"
                } else {
                    status = "Conectando…"
                    url = target
                }
            }
        }) { Text("Conectar") }
        TextButton(onClick = {
            if (save() != null) {
                vm.updateProfile { it.copy(selected = "local") }
                status = "Chat local activo · requiere api-server compatible, separado de serve"
            }
        }) { Text("Usar api-server para el chat") }
    } else {
        OutlinedButton(onClick = { url = ""; status = "Desconectado" }) { Text("Desconectar") }
    }
    if (url.isEmpty()) Text(status) else key(url) {
        val client = remember { ServeClient(url) }
        val state by client.status.collectAsState()
        val connected by client.connected.collectAsState()
        var names by remember { mutableStateOf(emptyList<String>()) }
        var detail by remember { mutableStateOf("") }
        val scope = rememberCoroutineScope()
        DisposableEffect(client) { onDispose { client.close() } }
        LaunchedEffect(client) {
            try {
                client.connect()
            } catch (e: Exception) {
                client.close()
                status = if (e is IllegalStateException) e.message.orEmpty() else "Error de conexión · " + e.javaClass.simpleName
                url = ""
            }
        }
        Text(state)
        if (connected) {
            OutlinedButton(onClick = {
                scope.launch {
                    runCatching { client.skills() }.onSuccess { names = it; detail = "${it.size} Skills" }
                        .onFailure { detail = "La instalación no ofrece el catálogo REST de Skills o requiere autorización." }
                }
            }) { Text("Consultar Skills de Hermes") }
            Text(detail)
            names.forEach { name ->
                if (p.skills.any { it.name == name }) Text("$name · importada")
                else TextButton(onClick = {
                    scope.launch {
                        runCatching {
                            val body = client.content(name)
                            require(body.isNotBlank() && body.length <= 24000)
                            vm.updateProfile { old ->
                                old.copy(skills = (old.skills + Instruction(name, body)).distinctBy { it.name })
                            }
                            detail = "Importada sin activar. Revísala en Configuración → Skills."
                        }.onFailure { detail = "No se pudo importar como instrucciones de texto." }
                    }
                }) { Text("Importar · $name") }
            }
        }
    }
}

