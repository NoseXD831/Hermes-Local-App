package com.hermeslocal.app.data.ws

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.util.concurrent.TimeUnit

// Protocol references: NousResearch/hermes-agent 2393ce97, scripts/iso-certify.py,
// hermes_cli/web_server_dashboard.py and web/src/lib/api.ts.
internal class ServeClient(private val origin: String) {
    private val http = OkHttpClient.Builder().followRedirects(false)
        .pingInterval(20, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    private val root = origin.toHttpUrl()
    private var token = ""
    private var socket: WebSocket? = null
    private val ready = CompletableDeferred<Unit>()
    val connected = MutableStateFlow(false)
    val status = MutableStateFlow("Conectando…")

    private fun get(url: HttpUrl): String {
        val req = Request.Builder().url(url)
        if (token.isNotEmpty()) req.header("X-Hermes-Session-Token", token)
        http.newCall(req.build()).execute().use { res ->
            check(res.isSuccessful) { "Hermes HTTP ${res.code}" }
            val input = requireNotNull(res.body).source()
            check(!input.request(2_000_001)) { "Respuesta demasiado grande" }
            return input.readUtf8()
        }
    }

    suspend fun connect() = withContext(Dispatchers.IO) {
        require(root.isHttps || root.host in listOf("localhost", "127.0.0.1", "::1"))
        val html = get(root)
        token = Regex("""window\.__HERMES_SESSION_TOKEN__\s*=\s*"([^"]+)" """.trim())
            .find(html)?.groupValues?.get(1)
            ?: error("El servidor no ofrece inicio de sesión local. Comprueba la versión y la autenticación.")
        ensureActive()
        val url = root.newBuilder().addPathSegments("api/ws").addQueryParameter("token", token).build()
        val request = Request.Builder().url(url).header("Origin", origin.trimEnd('/')).build()
        socket = http.newWebSocket(request, object : WebSocketListener() {
            private var sent = false
            override fun onMessage(ws: WebSocket, text: String) {
                val msg = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return
                if (!sent && msg["method"]?.jsonPrimitive?.content == "event") {
                    sent = true
                    ws.send("""{"jsonrpc":"2.0","id":"r1","method":"session.list","params":{"limit":20}}""")
                } else if (msg["id"]?.jsonPrimitive?.content == "r1") {
                    if ("result" in msg && "error" !in msg) {
                        connected.value = true
                        status.value = "Conectado · JSON-RPC verificado"
                        ready.complete(Unit)
                    } else fail("Hermes rechazó session.list")
                }
            }
            private fun fail(reason: String) {
                connected.value = false
                status.value = reason
                ready.completeExceptionally(IllegalStateException(reason))
            }
            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) =
                fail("Conexión interrumpida · " + (response?.code ?: t.javaClass.simpleName))
            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                ws.close(1000, null)
                fail("Desconectado · $code")
            }
        })
        withTimeoutOrNull(30000) { ready.await() } ?: error("Hermes no respondió en 30 segundos")
    }

    suspend fun skills() = withContext(Dispatchers.IO) {
        check(connected.value)
        val body = get(root.newBuilder().addPathSegments("api/skills").build())
        Json.parseToJsonElement(body).jsonArray.map { it.jsonObject.getValue("name").jsonPrimitive.content }
    }

    suspend fun content(name: String) = withContext(Dispatchers.IO) {
        check(connected.value)
        val body = get(root.newBuilder().addPathSegments("api/skills/content").addQueryParameter("name", name).build())
        Json.parseToJsonElement(body).jsonObject.getValue("content").jsonPrimitive.content
    }

    fun close() {
        connected.value = false
        socket?.close(1000, null)
        http.dispatcher.cancelAll()
        token = ""
    }
}
