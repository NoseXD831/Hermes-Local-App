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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

@Composable
fun SettingsScreen(vm: SettingsViewModel, page: Page, open: (Page) -> Unit) {
    val p by vm.profile.collectAsState()
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (page) {
            Page.Settings -> {
                Links(open, Page.Providers, Page.Workspace, Page.Instructions, Page.Mcp, Page.Integrations)
                Text("ChatLLM  0.2.0", style = MaterialTheme.typography.labelLarge)
                Text("Historial en este dispositivo. Cada envío incluye la conversación y las Skills activas para el proveedor elegido.",
                    style = MaterialTheme.typography.bodySmall)
            }
            Page.Integrations -> Links(open, Page.Agent)
            Page.Agent -> {
                AgentPanel(vm, p)
                Text("Administración clásica · dashboard compatible", style = MaterialTheme.typography.titleSmall)
                Links(open, Page.Services, Page.SkillsAndTasks, Page.Logs)
            }
            Page.Providers -> Providers(vm, p)
            Page.Instructions -> SkillPanel(vm, p)
            Page.Mcp -> McpPanel(vm, p)
            Page.Workspace -> WorkspacePanel()
            else -> Unit
        }
    }
}

@Composable
private fun Links(open: (Page) -> Unit, vararg pages: Page) {
    Surface(shape = MaterialTheme.shapes.extraLarge) {
        Column {
            pages.forEach { target ->
                ListItem(modifier = Modifier.clickable { open(target) },
                    headlineContent = { Text(target.label) },
                    leadingContent = { Icon(target.icon, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer))
            }
        }
    }
}

@Composable
internal fun Field(label: String, value: String, password: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None)
}

@Composable
private fun Providers(vm: SettingsViewModel, p: ConnectionProfile) {
    var draft by remember { mutableStateOf(p.provider() ?: Provider("", "OpenRouter", "https://openrouter.ai/api/v1", "", "")) }
    var status by remember { mutableStateOf("") }
    var models by remember { mutableStateOf(listOf<String>()) }
    val scope = rememberCoroutineScope()
    p.providers.forEach { item ->
        TextButton(onClick = { draft = item; models = emptyList(); status = "" }) {
            Text((if (item.id == p.selected) "✓ " else "") + item.label + " · " + item.model)
        }
    }
    Text("Nuevo perfil", style = MaterialTheme.typography.labelLarge)
    listOf("OpenRouter" to "https://openrouter.ai/api/v1", "OpenAI" to "https://api.openai.com/v1",
        "Personalizado" to "").forEach { (name, url) ->
        OutlinedButton(onClick = { draft = Provider("", name, url, "", ""); models = emptyList(); status = "" },
            modifier = Modifier.fillMaxWidth()) { Text(name) }
    }
    Field("Nombre", draft.label) { draft = draft.copy(label = it) }
    Field("URL base con versión", draft.url) {
        draft = draft.copy(url = it.trim(), key = ""); models = emptyList()
    }
    Field("API key", draft.key, true) { draft = draft.copy(key = it.trim()) }
    Field("Modelo", draft.model) { draft = draft.copy(model = it.trim()) }
    val item = draft.copy(id = draft.id.ifBlank { "preview" })
    val test = p.copy(providers = listOf(item), selected = item.id)
    TextButton(onClick = {
        status = "Consultando modelos…"
        scope.launch {
            runCatching { com.hermeslocal.app.data.remote.ApiClientFactory.createChatApi(test).listModels() }
                .onSuccess { result ->
                    if (draft.url == item.url) {
                        models = result.data.map { it.id }
                        status = "${models.size} modelos · escribe para filtrar"
                    }
                }.onFailure { status = "No se pudo consultar /models. Puedes indicar el modelo manualmente." }
        }
    }) { Text("Consultar modelos") }
    models.filter { it.contains(draft.model, true) }.take(8).forEach { model ->
        TextButton(onClick = { draft = draft.copy(model = model) }) { Text(model) }
    }
    Button(onClick = {
        if (runCatching { com.hermeslocal.app.data.remote.ApiClientFactory.createChatApi(test) }.isFailure) {
            status = "URL no válida. Usa HTTPS o HTTP en localhost."
        } else {
            val saved = draft.copy(id = draft.id.ifBlank { java.util.UUID.randomUUID().toString() })
            vm.updateProfile { it.copy(providers = it.providers.filterNot { old -> old.id == saved.id } + saved, selected = saved.id) }
            draft = saved
            status = "Activo · ${saved.model}"
        }
    }, enabled = draft.model.isNotBlank() && draft.label.isNotBlank()) { Text("Guardar y usar") }
    Text(status)
    if (draft.id.isNotBlank()) {
        Confirm("Eliminar perfil", "Se eliminará la clave guardada de ${draft.label}.") {
            vm.updateProfile { it.copy(providers = it.providers - p.providers.first { old -> old.id == draft.id },
                selected = if (it.selected == draft.id) "" else it.selected) }
            draft = Provider("", "Personalizado", "", "", "")
            status = ""
        }
    }
}

@Composable
internal fun Confirm(label: String, detail: String, run: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    TextButton(onClick = { show = true }) { Text(label) }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text(label) },
        text = { Text(detail, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { Button(onClick = { show = false; run() }) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = { show = false }) { Text("Cancelar") } })
}
