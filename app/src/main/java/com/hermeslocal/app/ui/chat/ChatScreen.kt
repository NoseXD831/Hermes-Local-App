package com.hermeslocal.app.ui.chat

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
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
                        Text(
                            uiState.conversation?.title ?: "Hermes Local",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Historial de conversaciones")
                        }
                    },
                    actions = {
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
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                MessageList(
                    messages = uiState.messages,
                    modifier = Modifier.weight(1f),
                )
                if (uiState.isGenerating) {
                    GenerationIndicator(onCancel = viewModel::cancelGeneration)
                }
                ChatInputBar(
                    text = uiState.draftText,
                    enabled = !uiState.isGenerating,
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
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
        ) {
            Box(modifier = Modifier.padding(12.dp)) {
                if (isUser) {
                    Text(
                        text = message.content,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    MarkdownText(
                        markdown = message.content.ifEmpty { "…" },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenerationIndicator(onCancel: () -> Unit) {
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
        Box(modifier = Modifier.weight(1f))
        IconButton(onClick = onCancel) {
            Icon(Icons.Filled.Stop, contentDescription = "Cancelar generación")
        }
    }
}

@Composable
private fun ChatInputBar(
    text: String,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Escribe un mensaje…") },
            enabled = enabled,
        )
        IconButton(onClick = onSend, enabled = enabled && text.isNotBlank()) {
            Icon(Icons.Filled.Send, contentDescription = "Enviar")
        }
    }
}
