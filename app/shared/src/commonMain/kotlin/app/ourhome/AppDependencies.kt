package app.ourhome

import app.ourhome.changes.HomeApi
import app.ourhome.changes.SyncEvent
import app.ourhome.changes.SyncWhileOpen
import app.ourhome.changes.Synchroniser
import app.ourhome.changes.data.RoomPhoneCopy
import app.ourhome.changes.event
import app.ourhome.database.HomeDatabase
import app.ourhome.homes.Person
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.data.RoomTaskRepository
import app.ourhome.tasks.screens.NewRoutineViewModel
import app.ourhome.tasks.screens.TodayViewModel
import app.ourhome.tasks.usecases.AddRoutine
import app.ourhome.tasks.usecases.CompleteTask
import app.ourhome.tasks.usecases.GetToday
import app.ourhome.tasks.usecases.ObserveTasks
import app.ourhome.tasks.usecases.UndoCompletion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration

/** Connects the parts of the app. It lives outside the screens, because changes are also sent with the app closed. */
class AppDependencies(
    database: HomeDatabase,
    private val surroundings: Surroundings,
    private val session: Session? = null,
) {
    private val copy = RoomPhoneCopy(database)
    private val getToday = GetToday(surroundings.clock, surroundings.timeZone)

    private val taskRepository: TaskRepository =
        RoomTaskRepository(database.tasks()) { decide ->
            // Logged before it is in the queue, because it can be sent the moment it gets there.
            val changes = copy.make { decide().onEach { surroundings.log(it.event("change_made")) } }
            if (session != null && changes.isNotEmpty()) surroundings.sendLater()
        }

    /** Null until someone signs in. The app works without it, and the changes wait in the queue. */
    val synchroniser: Synchroniser? = session?.let { Synchroniser(copy, it.api, surroundings.clock, surroundings.log) }

    val syncWhileOpen: SyncWhileOpen? =
        synchroniser?.let { SyncWhileOpen(it, copy, surroundings.connectionReturned, surroundings.pause) }

    fun todayViewModel() =
        TodayViewModel(
            getToday,
            ObserveTasks(taskRepository, surroundings.timeZone, session?.person),
            CompleteTask(taskRepository, surroundings.clock, session?.person),
            UndoCompletion(taskRepository, surroundings.clock),
        )

    fun newRoutineViewModel() = NewRoutineViewModel(AddRoutine(taskRepository, surroundings.clock, getToday))
}

/** Who signed in on this phone, and the way to their home. */
class Session(
    val person: Person,
    val api: HomeApi,
)

/** What the phone gives to the app. The simulation and the tests control all of it. */
class Surroundings(
    val clock: Clock,
    val timeZone: TimeZone,
    val pause: suspend (Duration) -> Unit = ::delay,
    /** Emits when the phone is online again. */
    val connectionReturned: Flow<Unit> = emptyFlow(),
    /** Asks the phone to send the queue when it can, even if the app closes before that. */
    val sendLater: () -> Unit = {},
    val log: (SyncEvent) -> Unit = {},
)
