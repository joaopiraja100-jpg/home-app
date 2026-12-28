package app.ourhome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.ourhome.design.HomeTheme
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.screens.NewRoutineScreen
import app.ourhome.tasks.screens.NewRoutineViewModel
import app.ourhome.tasks.screens.TodayScreen
import app.ourhome.tasks.screens.TodayViewModel

private const val TODAY = "today"
private const val NEW_ROUTINE = "new-routine"

@Composable
fun App(dependencies: AppDependencies) {
    val tasks =
        remember(dependencies) {
            TaskRepository(dependencies.database.tasks(), dependencies.clock, dependencies.timeZone)
        }
    val navigation = rememberNavController()
    HomeTheme {
        NavHost(navigation, startDestination = TODAY) {
            composable(TODAY) {
                TodayScreen(
                    viewModel { TodayViewModel(tasks) },
                    onAdd = { navigation.navigate(NEW_ROUTINE) { launchSingleTop = true } },
                )
            }
            composable(NEW_ROUTINE) {
                NewRoutineScreen(
                    viewModel { NewRoutineViewModel(tasks) },
                    onClose = { navigation.popBackStack(TODAY, inclusive = false) },
                )
            }
        }
    }
}
