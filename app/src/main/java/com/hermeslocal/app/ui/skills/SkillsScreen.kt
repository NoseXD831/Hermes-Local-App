package com.hermeslocal.app.ui.skills

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hermeslocal.app.ui.common.ViewState

@Composable
fun SkillsScreen(viewModel: SkillsViewModel) {
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        when (val s = state) {
            is ViewState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            is ViewState.Empty -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("No hay skills ni tareas configuradas, o el dashboard no está disponible")
            }
            is ViewState.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Error: ${s.message}") }
            is ViewState.Loaded -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                if (s.data.cronJobs.isNotEmpty()) {
                    item { SectionHeader("Tareas programadas") }
                    items(s.data.cronJobs, key = { "cron_${it.id}" }) { job ->
                        Card(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(job.description, style = MaterialTheme.typography.titleSmall)
                                Text(job.schedule, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (s.data.skills.isNotEmpty()) {
                    item { SectionHeader("Skills") }
                    items(s.data.skills, key = { "skill_${it.id}" }) { skill ->
                        Card(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(skill.name, style = MaterialTheme.typography.titleSmall)
                                    Text(skill.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = skill.enabled, onCheckedChange = {}, enabled = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}
