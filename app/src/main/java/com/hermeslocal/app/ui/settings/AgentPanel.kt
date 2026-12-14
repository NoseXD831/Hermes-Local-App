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

import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import androidx.compose.ui.viewinterop.AndroidView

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
    Text("El panel usa el cliente web del servidor. Su estado web no confirma una sesión JSON-RPC.")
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
        }) { Text("Conectar al panel") }
        TextButton(onClick = {
            if (save() != null) {
                vm.updateProfile { it.copy(selected = "local") }
                status = "Chat local activo · requiere api-server compatible, separado de serve"
            }
        }) { Text("Usar api-server para el chat") }
    } else {
        OutlinedButton(onClick = { url = ""; status = "Desconectado" }) { Text("Desconectar") }
    }
    Text(status)
    if (url.isNotEmpty()) AgentWeb(url) { status = it }
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AgentWeb(origin: String, state: (String) -> Unit) {
    val context = LocalContext.current
    val web = remember(origin) {
        WebView(context).apply {
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                private var failed = false
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    !request.url.toString().startsWith(origin)
                override fun onReceivedError(view: WebView, req: WebResourceRequest, error: WebResourceError) {
                    if (req.isForMainFrame) { failed = true; state("Error · " + error.description) }
                }
                override fun onReceivedHttpError(view: WebView, req: WebResourceRequest, res: android.webkit.WebResourceResponse) {
                    if (req.isForMainFrame) { failed = true; state("HTTP " + res.statusCode) }
                }
                override fun onPageFinished(view: WebView, url: String) {
                    if (!failed && url.startsWith(origin)) state("Panel web cargado")
                }
            }
            loadUrl(origin)
        }
    }
    AndroidView(factory = { web }, modifier = Modifier.fillMaxWidth().height(540.dp))
    DisposableEffect(web) { onDispose { web.stopLoading(); web.destroy() } }
}
