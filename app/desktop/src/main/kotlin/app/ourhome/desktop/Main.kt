package app.ourhome.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import app.ourhome.App
import app.ourhome.AppDependencies
import app.ourhome.Surroundings
import kotlinx.datetime.TimeZoneContext
import java.nio.file.Path
import kotlin.time.Clock

/** Opens the app in a window, with its own data, to try a change by hand. */
fun main() {
    val dependencies =
        AppDependencies(
            openDatabase(Path.of("build", "desktop-data")),
            Surroundings(Clock.System, TimeZoneContext.System.currentTimeZone()),
        )
    application {
        Window(::exitApplication, WindowState(size = DpSize(390.dp, 844.dp)), title = "Nossa Casa") { App(dependencies) }
    }
}
