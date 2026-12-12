package com.hermeslocal.app.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hermeslocal.app.data.local.ConversationEntity

/**
 * Panel de historial (lo que en ChatGPT/Claude es el sidebar): lista de conversaciones,
 * botón "Nueva conversación" y eliminar por ítem. Se abre como drawer modal desde el
 * ícono de hamburguesa en ChatScreen (ver ARCHITECTURE.md — "historial de
 * conversaciones", "crear y eliminar conversaciones").
 */
@Composable
fun ConversationListDrawerContent(
    conversations: List<ConversationEntity>,
    activeConversationId: String?,
    onSelectConversation: (ConversationEntity) -> Unit,
    onNewConversation: () -> Unit,
    onDeleteConversation: (ConversationEntity) -> Unit,
) {
    ModalDrawerSheet {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Conversaciones", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onNewConversation) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Nueva")
                }
            }
            Divider()

            if (conversations.isEmpty()) {
                Text(
                    "Sin conversaciones todavía",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }

            LazyColumn {
                items(conversations, key = { it.id }) { conversation ->
                    NavigationDrawerItem(
                        label = {
                            Text(
                                conversation.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        selected = conversation.id == activeConversationId,
                        onClick = { onSelectConversation(conversation) },
                        badge = {
                            IconButton(onClick = { onDeleteConversation(conversation) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Eliminar conversación",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
