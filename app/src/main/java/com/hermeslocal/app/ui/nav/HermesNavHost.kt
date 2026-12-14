package com.hermeslocal.app.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.navigation.NavGraphBuilder
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HermesNavHost(app: HermesLocalApp) {
    val navController = rememberNavController()
    val factory = HermesViewModelFactory(app)

    fun NavGraphBuilder.section(destination: HermesDestination, content: @Composable () -> Unit) {
        composable(destination.route) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(destination.label) },
                        navigationIcon = {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                            }
                        },
                    )
                },
            ) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                    content()
                }
            }
        }
    }

    val settings: SettingsViewModel = viewModel(factory = factory)
    val open: (HermesDestination) -> Unit = { target ->
        navController.navigate(target.route) { launchSingleTop = true }
    }
    NavHost(navController, startDestination = HermesDestination.Chat.route) {
        composable(HermesDestination.Chat.route) {
            val viewModel: ChatViewModel = viewModel(factory = factory)
            val conversationListViewModel: ConversationListViewModel = viewModel(factory = factory)
            ChatScreen(viewModel, conversationListViewModel, settings, { open(HermesDestination.Providers) }) {
                navController.navigate(HermesDestination.Settings.route) { launchSingleTop = true }
            }
        }
        section(HermesDestination.Services) {
            val viewModel: ServicesViewModel = viewModel(factory = factory)
            ServicesScreen(viewModel)
        }
        section(HermesDestination.SkillsAndTasks) {
            val viewModel: SkillsViewModel = viewModel(factory = factory)
            SkillsScreen(viewModel)
        }
        section(HermesDestination.Logs) {
            val viewModel: LogsViewModel = viewModel(factory = factory)
            LogsScreen(viewModel)
        }
        listOf(HermesDestination.Settings, HermesDestination.Providers, HermesDestination.Workspace,
            HermesDestination.Instructions, HermesDestination.Mcp, HermesDestination.Integrations,
            HermesDestination.Agent).forEach { target ->
            section(target) { SettingsScreen(settings, target, open) }
        }
    }
}
