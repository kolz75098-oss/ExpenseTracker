package com.example.expensetracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.expensetracker.ui.categories.CategoriesScreen
import com.example.expensetracker.ui.edit.EditTransactionScreen
import com.example.expensetracker.ui.home.HomeScreen
import com.example.expensetracker.ui.settings.SettingsScreen
import com.example.expensetracker.ui.stats.StatsScreen
import com.example.expensetracker.ui.transactions.TransactionsScreen

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Transactions : Screen("transactions")
    data object Stats : Screen("stats")
    data object Settings : Screen("settings")
    data object Categories : Screen("categories")

    // Экран добавления (без id) или изменения операции
    data object EditTransaction : Screen("edit?transactionId={transactionId}") {
        const val ARG_ID = "transactionId"
        fun createRoute(transactionId: Long? = null): String =
            if (transactionId == null) "edit" else "edit?transactionId=$transactionId"
    }
}

data class TopLevelDestination(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

// Экраны нижней панели / боковой рейлы
val topLevelDestinations = listOf(
    TopLevelDestination(Screen.Home, "Главная", Icons.Filled.Home),
    TopLevelDestination(Screen.Transactions, "Операции", Icons.Filled.Receipt),
    TopLevelDestination(Screen.Stats, "Статистика", Icons.Filled.PieChart),
    TopLevelDestination(Screen.Settings, "Настройки", Icons.Filled.Settings)
)

fun NavHostController.navigateTopLevel(screen: Screen) {
    navigate(screen.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val openEditor: (Long?) -> Unit = { id ->
        navController.navigate(Screen.EditTransaction.createRoute(id))
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onAddClick = { openEditor(null) },
                onTransactionClick = { id -> openEditor(id) },
                onShowAllClick = { navController.navigateTopLevel(Screen.Transactions) }
            )
        }
        composable(Screen.Transactions.route) {
            TransactionsScreen(
                onAddClick = { openEditor(null) },
                onTransactionClick = { id -> openEditor(id) }
            )
        }
        composable(Screen.Stats.route) { StatsScreen() }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onOpenCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
        composable(Screen.Categories.route) {
            CategoriesScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.EditTransaction.route,
            arguments = listOf(
                navArgument(Screen.EditTransaction.ARG_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { entry ->
            val id = entry.arguments
                ?.getLong(Screen.EditTransaction.ARG_ID)
                ?.takeIf { it >= 0 }
            EditTransactionScreen(
                transactionId = id,
                onBack = { navController.popBackStack() },
                onManageCategories = { navController.navigate(Screen.Categories.route) }
            )
        }
    }
}