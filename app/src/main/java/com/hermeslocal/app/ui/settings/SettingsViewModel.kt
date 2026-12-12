package com.hermeslocal.app.ui.settings

import androidx.lifecycle.ViewModel
import com.hermeslocal.app.data.local.SecureProfileStore
import com.hermeslocal.app.data.model.ConnectionProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel(private val profileStore: SecureProfileStore) : ViewModel() {

    private val _profile = MutableStateFlow(loadActiveOrDefault())
    val profile: StateFlow<ConnectionProfile> = _profile.asStateFlow()

    private fun loadActiveOrDefault(): ConnectionProfile {
        val activeId = profileStore.getActiveProfileId()
        return activeId?.let { profileStore.loadProfile(it) }
            ?: ConnectionProfile(id = "default", label = "Hermes Agent (local)", host = "127.0.0.1")
    }

    fun updateHost(host: String) = updateProfile { it.copy(host = host) }
    fun updateChatApiPort(port: Int) = updateProfile { it.copy(chatApiPort = port) }
    fun updateDashboardPort(port: Int?) = updateProfile { it.copy(dashboardPort = port) }
    fun updateUseHttps(useHttps: Boolean) = updateProfile { it.copy(useHttps = useHttps) }

    private fun updateProfile(transform: (ConnectionProfile) -> ConnectionProfile) {
        val updated = transform(_profile.value)
        _profile.value = updated
        profileStore.saveProfile(updated)
        profileStore.setActiveProfileId(updated.id)
    }
}
