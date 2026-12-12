package com.hermeslocal.app.ui.skills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hermeslocal.app.data.model.ConnectionProfile
import com.hermeslocal.app.data.remote.ApiClientFactory
import com.hermeslocal.app.data.remote.CronJobDto
import com.hermeslocal.app.data.remote.SkillDto
import com.hermeslocal.app.ui.common.ViewState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SkillsAndTasksData(
    val skills: List<SkillDto>,
    val cronJobs: List<CronJobDto>,
)

/** Consulta skills y tareas programadas reales del dashboard. Sin dashboard configurado,
 * o si la llamada falla, se muestra [ViewState.Empty]/[ViewState.Error] en vez de una
 * lista simulada (ARCHITECTURE.md §3). */
class SkillsViewModel(private val profile: ConnectionProfile) : ViewModel() {

    private val _state = MutableStateFlow<ViewState<SkillsAndTasksData>>(ViewState.Loading)
    val state: StateFlow<ViewState<SkillsAndTasksData>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val api = ApiClientFactory.createDashboardApi(profile)
        if (api == null) {
            _state.value = ViewState.Empty
            return
        }
        viewModelScope.launch {
            _state.value = ViewState.Loading
            runCatching {
                val skills = api.listSkills()
                val cronJobs = api.listCronJobs()
                SkillsAndTasksData(skills, cronJobs)
            }.onSuccess { data ->
                _state.value = if (data.skills.isEmpty() && data.cronJobs.isEmpty()) {
                    ViewState.Empty
                } else {
                    ViewState.Loaded(data)
                }
            }.onFailure {
                _state.value = ViewState.Error(it.message ?: "No se pudo consultar skills/tareas")
            }
        }
    }
}
