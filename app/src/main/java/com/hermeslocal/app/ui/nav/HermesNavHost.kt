package com.hermeslocal.app.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hermeslocal.app.HermesLocalApp
import com.hermeslocal.app.ui.chat.ChatScreen
import com.hermeslocal.app.ui.chat.ChatViewModel
import com.hermeslocal.app.ui.chat.ConversationListViewModel
import com.hermeslocal.app.ui.logs.LogsScreen
import com.hermeslocal.app.ui.logs.LogsViewModel
import com.hermeslocal.app.ui.services.ServicesScreen
import com.hermeslocal.app.ui.services.ServicesViewModel
import com.hermeslocal.app.ui.settings.SettingsScreen
import com.hermeslocal.app.ui.settings.SettingsViewModel
import com.hermeslocal.app.ui.skills.SkillsScreen
import com.hermeslocal.app.ui.skills.SkillsViewModel

/**
 * Nota de implementación: se usa Navigation Compose (NavHost clásico) en vez de
 * Navigation 3 (declarado en el catálogo de versiones como referencia desde Hermes
 * Mobile) porque Navigation 3 seguía en alpha al momento de escribir esto y cinco
 * destinos de nivel superior con bottom bar son exactamente el caso simple que
 * Navigation Compose ya resuelve bien. Se puede migrar más adelante sin tocar las
 * pantallas, que no conocen el framework de navegación.
 */
@Composable
fun HermesNavHost(app: HermesLocalApp) {
    val navController = rememberNavController()
    val factory = HermesViewModelFactory(app)

    Scaffold(
        bottomBar = { HermesBottomBar(navController) },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HermesDestination.Chat.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(HermesDestination.Chat.route) {
                val viewModel: ChatViewModel = viewModel(factory = factory)
                val conversationListViewModel: ConversationListViewModel = viewModel(factory = factory)
                ChatScreen(viewModel, conversationListViewModel)
            }
            composable(HermesDestination.Services.route) {
                val viewModel: ServicesViewModel = viewModel(factory = factory)
                ServicesScreen(viewModel)
            }
            composable(HermesDestination.SkillsAndTasks.route) {
                val viewModel: SkillsViewModel = viewModel(factory = factory)
                SkillsScreen(viewModel)
            }
            composable(HermesDestination.Logs.route) {
                val viewModel: LogsViewModel = viewModel(factory = factory)
                LogsScreen(viewModel)
            }
            composable(HermesDestination.Settings.route) {
                val viewModel: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(viewModel)
            }
        }
    }
}

@Composable
private fun HermesBottomBar(navController: androidx.navigation.NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    NavigationBar {
        HermesDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(destination.icon, contentDescription = destination.label) },
                label = { Text(destination.label) },
            )
        }
    }
}
