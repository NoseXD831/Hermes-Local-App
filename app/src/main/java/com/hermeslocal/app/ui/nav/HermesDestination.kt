package com.hermeslocal.app.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector


enum class HermesDestination(val route: String, val label: String, val icon: ImageVector) {
    Chat("chat", "Chat", Icons.Filled.Chat),
    Services("services", "Servicios", Icons.Filled.Build),
    SkillsAndTasks("skills_tasks", "Skills", Icons.Filled.Extension),
    Logs("logs", "Logs", Icons.Filled.Description),
    Providers("providers", "Proveedores y modelos", Icons.Filled.Chat),
    Workspace("workspace", "Workspace", Icons.Filled.Description),
    Instructions("instructions", "Skills", Icons.Filled.Extension),
    Mcp("mcp", "Servidores MCP", Icons.Filled.Build),
    Integrations("integrations", "Integraciones", Icons.Filled.Extension),
    Agent("agent", "Hermes Agent", Icons.Filled.Settings),
    Settings("settings", "Configuración", Icons.Filled.Settings),
}
