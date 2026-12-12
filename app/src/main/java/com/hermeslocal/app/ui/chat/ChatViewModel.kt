package com.hermeslocal.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hermeslocal.app.data.ChatRepository
import com.hermeslocal.app.data.SendMessageEvent
import com.hermeslocal.app.data.local.ChatMessageEntity
import com.hermeslocal.app.data.local.ConversationEntity
import com.hermeslocal.app.data.model.ConnectionProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversation: ConversationEntity? = null,
    val messages: List<ChatMessageEntity> = emptyList(),
    val isGenerating: Boolean = false,
    val draftText: String = "",
    val errorMessage: String? = null,
)

class ChatViewModel(
    private val repository: ChatRepository,
    private val activeProfileProvider: () -> ConnectionProfile,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var generationJob: Job? = null

    fun openConversation(conversation: ConversationEntity) {
        _uiState.value = _uiState.value.copy(conversation = conversation, messages = emptyList())
        repository.observeMessages(conversation.id)
            .onEach { messages -> _uiState.value = _uiState.value.copy(messages = messages) }
            .launchIn(viewModelScope)
    }

    fun updateDraft(text: String) {
        _uiState.value = _uiState.value.copy(draftText = text)
    }

    fun sendDraft() {
        val conversation = _uiState.value.conversation ?: return
        val text = _uiState.value.draftText.trim()
        if (text.isEmpty() || _uiState.value.isGenerating) return

        _uiState.value = _uiState.value.copy(draftText = "", isGenerating = true, errorMessage = null)

        generationJob = viewModelScope.launch {
            val history = _uiState.value.messages
            repository.sendMessage(
                profile = activeProfileProvider(),
                conversation = conversation,
                history = history,
                userText = text,
            ).collect { event ->
                when (event) {
                    is SendMessageEvent.Delta -> Unit // la UI lee el mensaje vía Room (observeMessages)
                    is SendMessageEvent.Completed -> _uiState.value = _uiState.value.copy(isGenerating = false)
                    is SendMessageEvent.Error -> _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        errorMessage = event.message,
                    )
                }
            }
        }
    }

    /** Cancela la generación en curso. El mensaje parcial ya recibido se conserva. */
    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _uiState.value = _uiState.value.copy(isGenerating = false)
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    /** Llamado cuando la conversación abierta se elimina desde el historial, para que la
     * pantalla vuelva al estado "sin conversación" y ChatScreen abra/cree otra. */
    fun clearOpenConversation() {
        cancelGeneration()
        _uiState.value = ChatUiState()
    }
}
