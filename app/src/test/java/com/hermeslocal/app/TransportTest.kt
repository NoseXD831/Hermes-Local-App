package com.hermeslocal.app

import com.hermeslocal.app.data.model.*
import com.hermeslocal.app.data.remote.*
import com.hermeslocal.app.ui.settings.McpClient
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class TransportTest {
    @Test fun localInference() {
        org.junit.Assume.assumeTrue(System.getenv("CHATLLM_LOCAL_TEST") == "yes")
        val provider = Provider("ci", "Ollama", "http://127.0.0.1:11434/v1", "", "smollm2:135m")
        val profile = ConnectionProfile("p", "Test", "invalid.invalid", providers = listOf(provider), selected = "ci")
        runBlocking {
            val api = ApiClientFactory.createChatApi(profile)
            val response = api.streamChatCompletion(ChatCompletionRequest(provider.model,
                listOf(ChatMessageDto("user", JsonPrimitive("Reply with the single word Hello."))), true))
            assertTrue(response.isSuccessful)
            val parts = ChatStreamParser.parse(requireNotNull(response.body())).toList()
            assertTrue(parts.any { !it.choices.firstOrNull()?.delta?.content.isNullOrBlank() })
        }
    }

    @Test fun localServeHandshake() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""<script>window.__HERMES_SESSION_TOKEN__="test";</script>"""))
            server.enqueue(MockResponse().withWebSocketUpgrade(object : okhttp3.WebSocketListener() {
                override fun onOpen(webSocket: okhttp3.WebSocket, response: okhttp3.Response) {
                    webSocket.send("""{"jsonrpc":"2.0","method":"event","params":{"type":"gateway.ready"}}""")
                }
                override fun onMessage(webSocket: okhttp3.WebSocket, text: String) {
                    if (text.contains("session.list")) webSocket.send("""{"jsonrpc":"2.0","id":"r1","result":{}}""")
                }
                override fun onClosing(webSocket: okhttp3.WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                }
            }))
            server.enqueue(MockResponse().setBody("""[{"name":"notes"}]"""))
            server.enqueue(MockResponse().setBody("""{"content":"Summarize"}"""))
            val client = com.hermeslocal.app.data.ws.ServeClient(server.url("/").toString())
            try {
                runBlocking {
                    client.connect()
                    assertTrue(client.connected.value)
                    assertEquals("notes", client.skills().single())
                    assertEquals("Summarize", client.content("notes"))
                }
                server.takeRequest()
                assertEquals("/api/ws?token=test", server.takeRequest().path)
                assertEquals("test", server.takeRequest().getHeader("X-Hermes-Session-Token"))
                assertEquals("/api/skills/content?name=notes", server.takeRequest().path)
            } finally { client.close() }
        }
    }

    @Test fun independentChat() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("data: {\"choices\":[{\"delta\":{\"content\":\"Hola\"}}]}\n\ndata: [DONE]\n\n"))
            val provider = Provider("test", "Test", server.url("/custom/v1").toString(), "key", "test-model")
            val profile = ConnectionProfile("p", "Test", "invalid.invalid", providers = listOf(provider), selected = "test")
            runBlocking {
                val api = ApiClientFactory.createChatApi(profile)
                val response = api.streamChatCompletion(ChatCompletionRequest(provider.model,
                    listOf(ChatMessageDto("user", JsonPrimitive("Hola"))), true))
                assertEquals("Hola", ChatStreamParser.parse(response.body()!!).toList().single().choices.single().delta.content)
            }
            val request = server.takeRequest()
            assertEquals("/custom/v1/chat/completions", request.path)
            assertEquals("Bearer key", request.getHeader("Authorization"))
            assertEquals("true", Json.parseToJsonElement(request.body.readUtf8()).jsonObject["stream"].toString())
        }
    }

    @Test fun mcpDiscovery() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setHeader("Mcp-Session-Id", "s")
                .setBody("""{"jsonrpc":"2.0","id":1,"result":{"protocolVersion":"2025-06-18","capabilities":{"tools":{}}}}"""))
            server.enqueue(MockResponse().setResponseCode(202))
            server.enqueue(MockResponse().setBody("""{"jsonrpc":"2.0","id":3,"result":{"tools":[{"name":"example"}]}}"""))
            val client = McpClient(server.url("/mcp").toString(), "")
            assertEquals("example", client.connect().single()["name"]?.jsonPrimitive?.content)
            server.takeRequest()
            assertEquals("s", server.takeRequest().getHeader("Mcp-Session-Id"))
            assertTrue(server.takeRequest().body.readUtf8().contains("tools/list"))
        }
    }
}
