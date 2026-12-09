package com.viniciushc3.treino.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.viniciushc3.treino.ui.components.RestTimerBar
import com.viniciushc3.treino.ui.screens.ActiveWorkoutScreen
import com.viniciushc3.treino.ui.screens.ExerciseDetailScreen
import com.viniciushc3.treino.ui.screens.ExercisesScreen
import com.viniciushc3.treino.ui.screens.HistoryScreen
import com.viniciushc3.treino.ui.screens.HomeScreen
import com.viniciushc3.treino.ui.screens.RoutineEditorScreen
import com.viniciushc3.treino.ui.screens.RunDetailScreen
import com.viniciushc3.treino.ui.screens.RunsScreen
import com.viniciushc3.treino.ui.screens.SettingsScreen
import com.viniciushc3.treino.ui.screens.WorkoutDetailScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Treinar", Icons.Filled.FitnessCenter),
    Tab("history", "Histórico", Icons.Filled.CalendarMonth),
    Tab("runs", "Corridas", Icons.AutoMirrored.Filled.DirectionsRun),
    Tab("exercises", "Exercícios", Icons.AutoMirrored.Filled.MenuBook),
)

object Routes {
    const val WORKOUT = "workout"
    const val SETTINGS = "settings"
    fun routine(id: Long) = "routine/$id"
    fun workoutDetail(id: Long) = "workoutDetail/$id"
    fun run(id: Long) = "run/$id"
    fun exercise(id: Long) = "exercise/$id"
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = tabs.any { it.route == current }
    Scaffold(
        bottomBar = {
            if (showBar) {
                Column {
                    if (current != Routes.WORKOUT) RestTimerBar()
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = current == tab.route,
                                onClick = { nav.navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(bottom = padding.calculateBottomPadding())) {
            composable("home") { HomeScreen(nav) }
            composable("history") { HistoryScreen(nav) }
            composable("runs") { RunsScreen(nav) }
            composable("exercises") { ExercisesScreen(nav) }
            composable(Routes.SETTINGS) { SettingsScreen(nav) }
            composable(Routes.WORKOUT) { ActiveWorkoutScreen(nav) }
            composable("routine/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                RoutineEditorScreen(nav, it.arguments!!.getLong("id"))
            }
            composable("workoutDetail/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                WorkoutDetailScreen(nav, it.arguments!!.getLong("id"))
            }
            composable("run/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                RunDetailScreen(nav, it.arguments!!.getLong("id"))
            }
            composable("exercise/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                ExerciseDetailScreen(nav, it.arguments!!.getLong("id"))
            }
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
