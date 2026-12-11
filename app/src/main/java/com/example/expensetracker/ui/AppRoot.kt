package com.example.expensetracker.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.expensetracker.di.AppContainer
import com.example.expensetracker.domain.model.AppSettings
import com.example.expensetracker.domain.repository.SettingsRepository
import com.example.expensetracker.ui.navigation.AppNavHost
import com.example.expensetracker.ui.navigation.navigateTopLevel
import com.example.expensetracker.ui.navigation.topLevelDestinations
import com.example.expensetracker.ui.util.WindowWidth
import com.example.expensetracker.ui.util.rememberWindowWidth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

// Через него экраны получают репозитории
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer не передан")
}

// Хранит настройки, чтобы тема применялась сразу при запуске
class MainViewModel(settingsRepository: SettingsRepository) : ViewModel() {

    // null, пока настройки не загрузились
    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(container.settingsRepository) }
        }
    }
}

// Адаптивный каркас: нижняя панель на телефоне, боковая рейла на широком экране
@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val useRail = rememberWindowWidth() != WindowWidth.COMPACT
    val showNavigation = topLevelDestinations.any { it.screen.route == currentRoute }

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail && showNavigation) {
            NavigationRail {
                Spacer(Modifier.weight(1f))
                topLevelDestinations.forEach { destination ->
                    NavigationRailItem(
                        selected = currentRoute == destination.screen.route,
                        onClick = { navController.navigateTopLevel(destination.screen) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(destination.label) }
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                if (!useRail && showNavigation) {
                    NavigationBar {
                        topLevelDestinations.forEach { destination ->
                            NavigationBarItem(
                                selected = currentRoute == destination.screen.route,
                                onClick = { navController.navigateTopLevel(destination.screen) },
                                icon = { Icon(destination.icon, contentDescription = null) },
                                label = { Text(destination.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            )
        }
    }
}