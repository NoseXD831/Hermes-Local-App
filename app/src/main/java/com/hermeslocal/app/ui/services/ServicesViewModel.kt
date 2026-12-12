package com.hermeslocal.app.ui.services

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hermeslocal.app.data.model.ConnectionProfile
import com.hermeslocal.app.data.remote.ApiClientFactory
import com.hermeslocal.app.data.remote.GatewayStatusDto
import com.hermeslocal.app.ui.common.ViewState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Administración real del servicio Hermes Agent: cada acción llama al dashboard REST y
 * refresca el estado con la respuesta real, nunca con un valor optimista simulado (ver
 * ARCHITECTURE.md §3-4). Si no hay dashboardPort configurado, el estado es
 * [ViewState.Empty] con el mensaje de cómo activarlo.
 */
class ServicesViewModel(private val profile: ConnectionProfile) : ViewModel() {

    private val _state = MutableStateFlow<ViewState<GatewayStatusDto>>(ViewState.Loading)
    val state: StateFlow<ViewState<GatewayStatusDto>> = _state.asStateFlow()

    private var isActionInFlight = false

    init {
        refreshStatus()
    }

    fun refreshStatus() {
        val api = ApiClientFactory.createDashboardApi(profile)
        if (api == null) {
            _state.value = ViewState.Empty
            return
        }
        viewModelScope.launch {
            _state.value = ViewState.Loading
            runCatching { api.getStatus() }
                .onSuccess { _state.value = ViewState.Loaded(it) }
                .onFailure {
                    _state.value = ViewState.Error(
                        it.message ?: "No se pudo contactar el dashboard en ${profile.host}:${profile.dashboardPort}",
                    )
                }
        }
    }

    fun start() = runServiceAction { it.startService() }
    fun stop() = runServiceAction { it.stopService() }
    fun restart() = runServiceAction { it.restartService() }

    private fun runServiceAction(action: suspend (com.hermeslocal.app.data.remote.DashboardApi) -> Unit) {
        if (isActionInFlight) return
        val api = ApiClientFactory.createDashboardApi(profile) ?: return

        viewModelScope.launch {
            isActionInFlight = true
            runCatching { action(api) }
                .onFailure { _state.value = ViewState.Error(it.message ?: "La acción falló") }
            isActionInFlight = false
            refreshStatus()
        }
    }
}
