package app.ourhome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.ourhome.changes.SyncWhileOpen
import app.ourhome.design.HomeTheme
import app.ourhome.tasks.screens.NewRoutineScreen
import app.ourhome.tasks.screens.TodayScreen

private const val TODAY = "today"
private const val NEW_ROUTINE = "new-routine"

@Composable
fun App(dependencies: AppDependencies) {
    dependencies.syncWhileOpen?.let { SyncWhileOnScreen(it) }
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

/** Starts when the app opens or returns, and stops when the person leaves it. */
@Composable
private fun SyncWhileOnScreen(syncWhileOpen: SyncWhileOpen) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(syncWhileOpen, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { syncWhileOpen() }
    }
}
