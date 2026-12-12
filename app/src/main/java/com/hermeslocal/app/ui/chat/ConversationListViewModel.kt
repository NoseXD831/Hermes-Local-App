package com.hermeslocal.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hermeslocal.app.data.ChatRepository
import com.hermeslocal.app.data.local.ConversationEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Lista de conversaciones (panel/pantalla de historial). Separado de [ChatViewModel]
 * porque uno observa "todas las conversaciones" y el otro "los mensajes de una
 * conversación abierta" — mezclarlos forzaría a recomponer la lista entera cada vez que
 * llega un chunk de streaming.
 */
class ConversationListViewModel(
    private val repository: ChatRepository,
    private val defaultModelId: String,
) : ViewModel() {

    val conversations: StateFlow<List<ConversationEntity>> = repository.observeConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createConversation(onCreated: (ConversationEntity) -> Unit) {
        viewModelScope.launch {
            val conversation = repository.createConversation(defaultModelId)
            onCreated(conversation)
        }
    }

    fun deleteConversation(conversation: ConversationEntity) {
        viewModelScope.launch { repository.deleteConversation(conversation) }
    }
}
