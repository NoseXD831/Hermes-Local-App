package com.hermeslocal.app.ui.chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.hermeslocal.app.data.model.provider
import com.hermeslocal.app.ui.settings.*
import com.hermeslocal.app.ui.common.CopyAction
import com.hermeslocal.app.data.local.ConversationEntity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.hermeslocal.app.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hermeslocal.app.data.local.ChatMessageEntity
import com.hermeslocal.app.ui.common.MarkdownText
import kotlinx.coroutines.launch

/**
 * Pantalla de chat con historial estilo ChatGPT/Claude: un drawer lateral con la lista
 * de conversaciones (crear/eliminar/seleccionar), abierto desde el ícono de hamburguesa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    conversationListViewModel: ConversationListViewModel,
    settings: SettingsViewModel,
    onProviders: () -> Unit,
    onSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val loaded by conversationListViewModel.conversations.collectAsState()
    val conversations = loaded.orEmpty()
    val profile by settings.profile.collectAsState()
    val active = profile.provider()
    var choose by remember { mutableStateOf(false) }
    var attachment by remember(uiState.conversation?.id) { mutableStateOf<Document?>(null) }
    var removal by remember { mutableStateOf<ConversationEntity?>(null) }
    var confirmRetry by remember { mutableStateOf(false) }
    if (confirmRetry) AlertDialog(onDismissRequest = { confirmRetry = false },
        title = { Text("¿Reemplazar la última respuesta?") },
        text = { Text("Se reenviará el historial a ${active?.label ?: "api-server"}. Las imágenes no se conservan.") },
        confirmButton = { TextButton(onClick = { confirmRetry = false; viewModel.sendDraft(regenerate = true) }) { Text("Regenerar") } },
        dismissButton = { TextButton(onClick = { confirmRetry = false }) { Text("Cancelar") } })
    removal?.let { target ->
        AlertDialog(onDismissRequest = { removal = null }, title = { Text("¿Eliminar esta conversación?") },
            text = { Text(target.title) },
            confirmButton = { TextButton(onClick = {
                if (target.id == uiState.conversation?.id) viewModel.clearOpenConversation()
                conversationListViewModel.deleteConversation(target)
                removal = null
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancelar") } })
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Abre la conversación más reciente al entrar, o crea una si no hay ninguna.
    LaunchedEffect(loaded) {
        if (loaded == null) return@LaunchedEffect
        if (uiState.conversation == null) {
            val mostRecent = conversations.firstOrNull()
            if (mostRecent != null) {
                viewModel.openConversation(mostRecent)
            } else if (conversations.isEmpty()) {
                conversationListViewModel.createConversation { viewModel.openConversation(it) }
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConversationListDrawerContent(
                conversations = conversations,
                activeConversationId = uiState.conversation?.id,
                onSelectConversation = { conversation ->
                    viewModel.openConversation(conversation)
                    scope.launch { drawerState.close() }
                },
                onNewConversation = {
                    conversationListViewModel.createConversation { viewModel.openConversation(it) }
                    scope.launch { drawerState.close() }
                },
                onDeleteConversation = { removal = it },
            )
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChatMark(36)
                            Column(Modifier.clickable(enabled = !uiState.isGenerating) { choose = true }) {
                                Text("ChatLLM", style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, maxLines = 1)
                                Text((active?.let { it.label + " · " + it.model }
                                    ?: if (profile.selected == "local") "api-server" else "Elegir modelo") + " ▾",
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall)
                                DropdownMenu(choose, { choose = false }) {
                                    profile.providers.forEach { provider ->
                                        DropdownMenuItem(text = { Text(provider.label + " · " + provider.model) },
                                            onClick = {
                                                choose = false
                                                settings.updateProfile { it.copy(selected = provider.id) }
                                            })
                                    }
                                    DropdownMenuItem(text = { Text("Configurar modelos") },
                                        onClick = { choose = false; onProviders() })
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Historial de conversaciones")
                        }
                    },
                    actions = {
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Filled.Settings, "Configuración")
                        }
                        IconButton(onClick = {
                            conversationListViewModel.createConversation { viewModel.openConversation(it) }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "Nueva conversación")
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) { Snackbar(it) } },
        ) { padding ->
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                if (uiState.messages.isEmpty()) {
                    Welcome(Modifier.weight(1f), viewModel::updateDraft, uiState.draftText.isBlank() && !uiState.isGenerating)
                } else {
                    MessageList(uiState.messages, Modifier.weight(1f).widthIn(max = 800.dp)) {
                        if (!uiState.isGenerating) {
                            if (active == null && profile.selected != "local") onProviders() else confirmRetry = true
                        }
                    }
                }
                if (uiState.isGenerating) {
                    GenerationIndicator()
                }
                attachment?.let { file ->
                    TextButton(onClick = { attachment = null }) { Text(file.name + "  ×", maxLines = 1) }
                }
                ChatInputBar(
                    attached = attachment != null,
                    attach = { file -> if (!file.imageType()) file.text(); attachment = file },
                    text = uiState.draftText,
                    generating = uiState.isGenerating,
                    onCancel = viewModel::cancelGeneration,
                    onTextChange = viewModel::updateDraft,
                    onSend = {
                        if (active == null && profile.selected != "local") onProviders()
                        else if (uiState.conversation != null) {
                            val doc = attachment
                            viewModel.sendDraft(doc?.image(), doc?.suffix().orEmpty())
                            attachment = null
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MessageList(messages: List<ChatMessageEntity>, modifier: Modifier, retry: () -> Unit) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(messages, key = { it.id }) { message ->
            Column {
                MessageBubble(message)
                Row {
                    CopyAction(message.content)
                    if (message.role == "assistant" && message.id == messages.last().id && !message.isStreaming) {
                        TextButton(onClick = retry) { Text("Regenerar") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessageEntity) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.padding(start = if (isUser) 40.dp else 0.dp),
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(20.dp, 20.dp, 5.dp, 20.dp),
        ) {
            Box(modifier = Modifier.padding(12.dp)) {
                if (isUser) {
                    Text(
                        text = message.content,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    MarkdownText(
                        markdown = message.content.ifEmpty { "…" },
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenerationIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
        )
        Text("Generando respuesta…", style = MaterialTheme.typography.bodySmall)

    }
}

@Composable
private fun ChatInputBar(
    attached: Boolean,
    attach: (Document) -> Unit,
    text: String,
    generating: Boolean,
    onCancel: () -> Unit,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        color = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(30.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.09f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            PickDocument("Adjuntar", true, attach)
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp, horizontal = 2.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                maxLines = 6,
                decorationBox = { field ->
                    Box {
                        if (text.isEmpty()) {
                            Text("Escribe un mensaje…", color = colors.onSurfaceVariant, maxLines = 1)
                        }
                        field()
                    }
                },
            )
            FilledIconButton(
                onClick = if (generating) onCancel else onSend,
                enabled = generating || attached || text.isNotBlank(),
            ) {
                if (generating) Icon(Icons.Filled.Stop, "Detener respuesta")
                else Icon(Icons.Filled.ArrowUpward, "Enviar")
            }
        }
    }
}



@Composable
private fun ChatMark(size: Int) {
    Image(painterResource(R.drawable.chat_mark), null, Modifier.size(size.dp))
}

@Composable
private fun Welcome(modifier: Modifier, onDraft: (String) -> Unit, showSuggestions: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        ChatMark(84)
        Text("ChatLLM", style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold)
        Text("¿En qué te ayudo hoy?", color = colors.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp))
        if (showSuggestions) {
            val ideas = listOf(
                "Resumir un texto" to "Resume las ideas principales de este texto en tres puntos:\n",
                "Organizar mi día" to "Ayúdame a priorizar estas tareas para hoy:\n",
                "Entender un tema" to "Explícame con un ejemplo sencillo cómo funciona ",
            )
            ideas.forEach { (label, prompt) ->
                Surface(
                    onClick = { onDraft(prompt) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainer,
                ) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text("↗", color = colors.primary, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
