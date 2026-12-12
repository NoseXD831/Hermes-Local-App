package com.hermeslocal.app.ui.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.hermeslocal.app.HermesLocalApp
import com.hermeslocal.app.ui.chat.ChatViewModel
import com.hermeslocal.app.ui.chat.ConversationListViewModel
import com.hermeslocal.app.ui.logs.LogsViewModel
import com.hermeslocal.app.ui.services.ServicesViewModel
import com.hermeslocal.app.ui.settings.SettingsViewModel
import com.hermeslocal.app.ui.skills.SkillsViewModel

/**
 * Fábricas manuales (sin Hilt/Koin — ver HermesLocalApp.kt). Todas comparten la fuente
 * del perfil de conexión activo, para que un cambio en Ajustes se refleje la próxima vez
 * que se abre cada pantalla (no hay observación en caliente del perfil todavía; queda
 * anotado como mejora futura en CHANGELOG.md).
 */
class HermesViewModelFactory(private val app: HermesLocalApp) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val profile = app.activeProfile()

        @Suppress("UNCHECKED_CAST")
        return when (modelClass) {
            ChatViewModel::class.java -> ChatViewModel(app.chatRepository) { app.activeProfile() } as T
            ConversationListViewModel::class.java ->
                ConversationListViewModel(app.chatRepository, defaultModelId = DEFAULT_MODEL_ID) as T
            ServicesViewModel::class.java -> ServicesViewModel(profile) as T
            SkillsViewModel::class.java -> SkillsViewModel(profile) as T
            LogsViewModel::class.java -> LogsViewModel(profile) as T
            SettingsViewModel::class.java -> SettingsViewModel(app.profileStore) as T
            else -> throw IllegalArgumentException("ViewModel desconocido: $modelClass")
        }
    }

    private companion object {
        // Modelo por defecto para conversaciones nuevas; el selector de modelos real
        // (listado vía ChatApi.listModels()) queda como mejora de UI pendiente — hoy el
        // usuario puede escribir otro modelo editando la conversación si lo necesita.
        const val DEFAULT_MODEL_ID = "llama-3.3-70b"
    }
}
