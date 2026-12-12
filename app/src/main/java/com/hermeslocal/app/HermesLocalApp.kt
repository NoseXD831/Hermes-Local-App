package com.hermeslocal.app

import android.app.Application
import com.hermeslocal.app.data.ChatRepository
import com.hermeslocal.app.data.local.HermesLocalDatabase
import com.hermeslocal.app.data.local.SecureProfileStore
import com.hermeslocal.app.data.model.ConnectionProfile

/**
 * Punto único de construcción de las dependencias "singleton" de la app (sin DI
 * framework: el proyecto es lo bastante chico para que una inyección manual sea más
 * legible que añadir Hilt/Koin — se puede revisar si el proyecto crece).
 */
class HermesLocalApp : Application() {

    lateinit var profileStore: SecureProfileStore
        private set

    lateinit var chatRepository: ChatRepository
        private set

    override fun onCreate() {
        super.onCreate()
        profileStore = SecureProfileStore(this)
        val db = HermesLocalDatabase.getInstance(this)
        chatRepository = ChatRepository(db.conversationDao(), db.chatMessageDao())

        if (profileStore.loadAllProfiles().isEmpty()) {
            seedDefaultProfile()
        }
    }

    /** Perfil por defecto apuntando a localhost, para el caso común de correr Hermes
     * Agent directamente en el mismo dispositivo (Termux) o vía un túnel ya establecido
     * hacia 127.0.0.1. El usuario lo edita en Ajustes con el host real de su LAN. */
    private fun seedDefaultProfile() {
        val default = ConnectionProfile(
            id = "default",
            label = "Hermes Agent (local)",
            host = "127.0.0.1",
        )
        profileStore.saveProfile(default)
        profileStore.setActiveProfileId(default.id)
    }

    fun activeProfile(): ConnectionProfile {
        val activeId = profileStore.getActiveProfileId()
        return activeId?.let { profileStore.loadProfile(it) }
            ?: profileStore.loadAllProfiles().firstOrNull()
            ?: ConnectionProfile(id = "default", label = "Hermes Agent (local)", host = "127.0.0.1")
    }
}
