package com.hermeslocal.app.ui.chat

import androidx.compose.foundation.Image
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
    onSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val conversations by conversationListViewModel.conversations.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Abre la conversación más reciente al entrar, o crea una si no hay ninguna.
    LaunchedEffect(conversations) {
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
                onDeleteConversation = { conversation ->
                    conversationListViewModel.deleteConversation(conversation)
                    if (conversation.id == uiState.conversation?.id) {
                        viewModel.clearOpenConversation()
                    }
                },
            )
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HermesPortrait(36)
                            Column {
                                Text("Hermes Mobile", style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                uiState.conversation?.title?.let {
                                    Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Column(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                if (uiState.messages.isEmpty()) {
                    Welcome(Modifier.weight(1f), viewModel::updateDraft, uiState.draftText.isBlank() && !uiState.isGenerating)
                } else {
                    MessageList(uiState.messages, Modifier.weight(1f))
                }
                if (uiState.isGenerating) {
                    GenerationIndicator()
                }
                ChatInputBar(
                    text = uiState.draftText,
                    generating = uiState.isGenerating,
                    onCancel = viewModel::cancelGeneration,
                    onTextChange = viewModel::updateDraft,
                    onSend = viewModel::sendDraft,
                )
            }
        }
    }
}

@Composable
private fun MessageList(messages: List<ChatMessageEntity>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(messages, key = { it.id }) { message ->
            MessageBubble(message)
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
    text: String,
    generating: Boolean,
    onCancel: () -> Unit,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        color = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(30.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.09f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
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
                            Text("Pregunta a Hermes…", color = colors.onSurfaceVariant, maxLines = 1)
                        }
                        field()
                    }
                },
            )
            FilledIconButton(
                onClick = if (generating) onCancel else onSend,
                enabled = generating || text.isNotBlank(),
            ) {
                if (generating) Icon(Icons.Filled.Stop, "Detener respuesta")
                else Icon(Icons.Filled.ArrowUpward, "Enviar")
            }
        }
    }
}


// Nous Research · https://github.com/NousResearch/hermes-agent/blob/main/apps/desktop/public/nous-girl-dark.png
@Composable
private fun HermesPortrait(size: Int) {
    Image(painterResource(R.drawable.hermes_portrait), null, Modifier.size(size.dp))
}

@Composable
private fun Welcome(modifier: Modifier, onDraft: (String) -> Unit, showSuggestions: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        HermesPortrait(84)
        Text("Hermes Mobile", style = MaterialTheme.typography.headlineMedium,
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
