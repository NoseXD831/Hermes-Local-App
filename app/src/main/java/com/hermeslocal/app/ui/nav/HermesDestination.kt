package com.hermeslocal.app.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** Las 5 secciones pedidas: Chat, Servicios, Skills y tareas, Logs, Ajustes. El chat
 * tiene prioridad visual (es la pantalla inicial). */
enum class HermesDestination(val route: String, val label: String, val icon: ImageVector) {
    Chat("chat", "Chat", Icons.Filled.Chat),
    Services("services", "Servicios", Icons.Filled.Build),
    SkillsAndTasks("skills_tasks", "Skills", Icons.Filled.Extension),
    Logs("logs", "Logs", Icons.Filled.Description),
    Settings("settings", "Configuración", Icons.Filled.Settings),
}
