package app.ourhome

import app.ourhome.database.HomeDatabase
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** What the app needs from outside. The simulation and the tests give it a clock they control. */
class AppDependencies(
    val database: HomeDatabase,
    val clock: Clock,
    val timeZone: TimeZone,
)
