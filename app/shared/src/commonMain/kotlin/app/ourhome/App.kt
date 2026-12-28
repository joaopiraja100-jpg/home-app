package app.ourhome

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.ourhome.design.HomeTheme
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.data.RoomTaskRepository
import app.ourhome.tasks.screens.NewRoutineScreen
import app.ourhome.tasks.screens.NewRoutineViewModel
import app.ourhome.tasks.screens.TodayScreen
import app.ourhome.tasks.screens.TodayViewModel
import app.ourhome.tasks.usecases.AddRoutine
import app.ourhome.tasks.usecases.CompleteTask
import app.ourhome.tasks.usecases.GetToday
import app.ourhome.tasks.usecases.ObserveTasks
import app.ourhome.tasks.usecases.UndoCompletion

private const val TODAY = "today"
private const val NEW_ROUTINE = "new-routine"

@Composable
fun App(dependencies: AppDependencies) {
    val navigation = rememberNavController()
    HomeTheme {
        NavHost(navigation, startDestination = TODAY) {
            composable(TODAY) {
                TodayScreen(
                    viewModel { dependencies.todayViewModel() },
                    onAdd = { navigation.navigate(NEW_ROUTINE) { launchSingleTop = true } },
                )
            }
            composable(NEW_ROUTINE) {
                NewRoutineScreen(
                    viewModel { dependencies.newRoutineViewModel() },
                    onClose = { navigation.popBackStack(TODAY, inclusive = false) },
                )
            }
        }
    }
}

private fun AppDependencies.todayViewModel() =
    TodayViewModel(
        GetToday(clock, timeZone),
        ObserveTasks(taskRepository(), timeZone),
        CompleteTask(taskRepository(), clock),
        UndoCompletion(taskRepository(), clock),
    )

private fun AppDependencies.newRoutineViewModel() = NewRoutineViewModel(AddRoutine(taskRepository(), clock, GetToday(clock, timeZone)))

private fun AppDependencies.taskRepository(): TaskRepository = RoomTaskRepository(database.tasks())
