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

import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType

// Streamable HTTP, MCP 2025-06-18. Only a user action can issue tools/call.
internal class McpClient(val url: String, private val token: String) {
    private val http = OkHttpClient.Builder().followRedirects(false)
        .callTimeout(45, java.util.concurrent.TimeUnit.SECONDS).build()
    private var session: String? = null
    private val version = "2025-06-18"
    private var sequence = 0

    private fun request(): Request.Builder {
        val target = url.toHttpUrl()
        require(target.username.isEmpty() && target.password.isEmpty() && target.query == null &&
            (target.isHttps || target.host in listOf("localhost", "127.0.0.1", "::1"))) { "Usa HTTPS o localhost sin credenciales en la URL" }
        return Request.Builder().url(target).header("Accept", "application/json, text/event-stream").apply {
            if (token.isNotBlank()) header("Authorization", "Bearer $token")
            session?.let { header("Mcp-Session-Id", it) }
        }
    }

    fun close() {
        http.dispatcher.cancelAll()
        if (session != null) runCatching {
            http.newCall(request().header("MCP-Protocol-Version", version).delete().build()).execute().close()
        }
    }

    private fun rpc(method: String, params: JsonObject): JsonObject {
        val notification = method == "notifications/initialized"
        val id = ++sequence
        val data = buildJsonObject {
            put("jsonrpc", "2.0")
            if (!notification) put("id", id)
            put("method", method)
            put("params", params)
        }
        val req = request().post(data.toString().toRequestBody("application/json".toMediaType()))
        if (method != "initialize") req.header("MCP-Protocol-Version", version)
        http.newCall(req.build()).execute().use { res ->
            check(res.isSuccessful) { "HTTP ${res.code}" }
            if (notification) return buildJsonObject {}
            if (method == "initialize") session = res.header("Mcp-Session-Id")
            val body = requireNotNull(res.body)
            val events = res.header("Content-Type").orEmpty().startsWith("text/event-stream")
            val input = body.source()
            val dataLines = mutableListOf<String>()
            var remaining = 2_000_000L
            while (remaining > 0) {
                val line = if (events) input.readUtf8LineStrict(remaining) else {
                    check(!input.request(remaining + 1)) { "Respuesta MCP demasiado grande" }
                    input.readUtf8()
                }
                remaining -= line.length + 1
                if (events && line.startsWith("data:")) dataLines.add(line.substring(5).trimStart())
                if (!events) dataLines.add(line)
                if (events && line.isNotEmpty() || dataLines.isEmpty()) continue
                val msg = Json.parseToJsonElement(dataLines.joinToString("\n")).jsonObject
                dataLines.clear()
                if (msg["id"]?.jsonPrimitive?.content != id.toString()) { check(events); continue }
                check("error" !in msg) { msg["error"].toString().take(512) }
                return msg.getValue("result").jsonObject
            }
            error("Respuesta MCP demasiado grande")
        }
    }

    fun connect(): List<JsonObject> {
        val hello = rpc("initialize", buildJsonObject {
            put("protocolVersion", version)
            putJsonObject("capabilities") {}
            putJsonObject("clientInfo") { put("name", "ChatLLM"); put("version", "0.2.0") }
        })
        check(hello["protocolVersion"]?.jsonPrimitive?.content == version) { "Versión MCP incompatible" }
        rpc("notifications/initialized", buildJsonObject {})
        if ("tools" !in hello.getValue("capabilities").jsonObject) return emptyList()
        val tools = mutableListOf<JsonObject>()
        var cursor: String? = null
        repeat(20) {
            val page = rpc("tools/list", buildJsonObject { cursor?.let { put("cursor", it) } })
            tools.addAll(page.getValue("tools").jsonArray.map { it.jsonObject })
            cursor = page["nextCursor"]?.jsonPrimitive?.contentOrNull ?: return tools
        }
        error("Demasiadas páginas MCP")
    }

    fun invoke(name: String, args: String) = rpc("tools/call", buildJsonObject {
        put("name", name)
        put("arguments", Json.parseToJsonElement(args).jsonObject)
    })
}

@Composable
internal fun McpPanel(vm: SettingsViewModel, p: ConnectionProfile) {
    var url by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var client by remember { mutableStateOf<McpClient?>(null) }
    var tools by remember { mutableStateOf(listOf<JsonObject>()) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current = client
    DisposableEffect(current) {
        onDispose { if (current != null) Thread { current.close() }.start() }
    }
    Text("Streamable HTTP · 2025-06-18. Cada llamada requiere tu permiso. Al salir se cierra la conexión.")
    if (current == null) {
        p.mcpUrls.forEach { saved ->
            TextButton(onClick = { url = saved; token = "" }) { Text(saved) }
            Confirm("Olvidar", saved) { vm.updateProfile { it.copy(mcpUrls = it.mcpUrls - saved) } }
        }
        Field("URL completa MCP", url) { url = it.trim(); token = "" }
        Field("Bearer opcional · solo esta sesión", token, true) { token = it }
        Button(onClick = {
            val next = McpClient(url, token)
            client = next
            result = "Conectando…"
            busy = true
            scope.launch {
                try {
                    tools = withContext(Dispatchers.IO) { next.connect() }
                    result = "Conectado · ${tools.size} herramientas"
                    vm.updateProfile { it.copy(mcpUrls = (it.mcpUrls + next.url).distinct()) }
                } catch (e: Exception) {
                    result = e.message.orEmpty()
                    client = null
                } finally { busy = false }
            }
        }, enabled = url.isNotBlank()) { Text("Conectar") }
    } else {
        Text(current.url)
        OutlinedButton(onClick = { client = null; tools = emptyList(); result = ""; token = "" },
            enabled = !busy) { Text("Desconectar") }
    }
    androidx.compose.foundation.text.selection.SelectionContainer { Text(result.take(24000)) }
    if (current != null && !busy) tools.forEach { tool ->
        val name = tool.getValue("name").jsonPrimitive.content
        var expanded by remember(tool) { mutableStateOf(false) }
        var args by remember(tool) { mutableStateOf("{}") }
        TextButton(onClick = { expanded = !expanded }) { Text(name) }
        if (expanded) {
            Text(tool["description"]?.jsonPrimitive?.content.orEmpty())
            Text(tool["inputSchema"].toString(), style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(args, { args = it }, label = { Text("Argumentos JSON") })
            Confirm("Ejecutar", "Servidor: ${current.url}\nHerramienta: $name\n$args\nAutorizar solo esta llamada") {
                busy = true
                val input = args
                scope.launch {
                    result = runCatching { withContext(Dispatchers.IO) { current.invoke(name, input).toString() } }
                        .getOrElse { it.message.orEmpty() }
                    busy = false
                }
            }
        }
    }
}
