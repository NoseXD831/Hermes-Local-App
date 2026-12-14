package com.hermeslocal.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.hermeslocal.app.data.model.Provider
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.MockResponse
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun settingsAndLocalStreaming() {
        val app = ui.activity.application as HermesLocalApp
        val original = app.activeProfile()
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("data: {\"choices\":[{\"delta\":{\"content\":\"Bien\"}}]}\n\ndata: [DONE]\n\n"))
            val test = Provider("local-test", "Test", server.url("/v1").toString(), "", "model")
            try {
                app.profileStore.saveProfile(original.copy(providers = listOf(test), selected = test.id))
                val activity = ui.activity
                ui.runOnUiThread {
                    val vm = androidx.lifecycle.ViewModelProvider(activity,
                        com.hermeslocal.app.ui.nav.HermesViewModelFactory(app))
                        .get(com.hermeslocal.app.ui.settings.SettingsViewModel::class.java)
                    vm.updateProfile { app.activeProfile() }
                }
                ui.onNodeWithContentDescription("Configuración").performClick()
                listOf("Workspace", "Skills", "Servidores MCP", "Proveedores y modelos", "Integraciones").forEach { name ->
                    ui.onNodeWithText(name).performScrollTo().performClick()
                    if (name == "Integraciones") {
                        ui.onNodeWithText("Hermes Agent").performClick()
                        ui.onNodeWithText("Termux · hermes serve").assertExists()
                        ui.onNodeWithContentDescription("Volver").performClick()
                    }
                    ui.onNodeWithContentDescription("Volver").performClick()
                }
                ui.onNodeWithContentDescription("Volver").performClick()
                ui.onNode(hasSetTextAction()).performTextInput("Hola")
                ui.onNodeWithContentDescription("Enviar").performClick()
                ui.waitUntil(15000) { ui.onAllNodesWithText("Regenerar").fetchSemanticsNodes().isNotEmpty() }
                ui.onNodeWithContentDescription("Historial de conversaciones").performClick()
                ui.onNodeWithText("Conversaciones").assertExists()
            } finally {
                app.profileStore.saveProfile(original)
            }
        }
    }
}
