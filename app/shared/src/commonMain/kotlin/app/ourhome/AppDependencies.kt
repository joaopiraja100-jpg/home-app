package app.ourhome

import app.ourhome.database.HomeDatabase
import app.ourhome.homes.usecases.GetToday
import app.ourhome.sync.domain.event
import app.ourhome.sync.infrastructure.RoomChangeRepository
import app.ourhome.sync.usecases.SyncChanges
import app.ourhome.tasks.domain.TaskChange
import app.ourhome.tasks.domain.TaskRepository
import app.ourhome.tasks.infrastructure.RoomTaskRepository
import app.ourhome.tasks.screens.NewRoutineViewModel
import app.ourhome.tasks.screens.TodayViewModel
import app.ourhome.tasks.usecases.AddRoutine
import app.ourhome.tasks.usecases.CompleteTask
import app.ourhome.tasks.usecases.ObserveTasks
import app.ourhome.tasks.usecases.UndoCompletion
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Connects the parts of the app. It lives outside the screens, because changes are also sent with the app closed. */
class AppDependencies(
    database: HomeDatabase,
    private val surroundings: Surroundings,
    private val session: Session? = null,
) {
    private val changeRepository = RoomChangeRepository(database)
    private val getToday = GetToday(surroundings.clock, surroundings.timeZone)

    private val taskRepository: TaskRepository = RoomTaskRepository(database.tasks(), ::makeChanges)

    /** Null until someone signs in. The app works without it, and the changes wait in the queue. */
    val syncChanges: SyncChanges? = session?.let { SyncChanges(changeRepository, it.api, surroundings.clock, surroundings.log) }

    val syncWhileOpen: SyncWhileOpen? =
        syncChanges?.let { SyncWhileOpen(it, changeRepository, surroundings.connectionReturned, surroundings.pause) }

    fun todayViewModel() =
        TodayViewModel(
            getToday,
            ObserveTasks(taskRepository, surroundings.timeZone, session?.person),
            CompleteTask(taskRepository, surroundings.clock, session?.person),
            UndoCompletion(taskRepository, surroundings.clock),
        )

    fun newRoutineViewModel() = NewRoutineViewModel(AddRoutine(taskRepository, surroundings.clock, getToday))

    /** Goes to the end even if the person closes the screen at that moment: what they did is kept, and sent later. */
    private suspend fun makeChanges(decide: suspend () -> List<TaskChange>) {
        withContext(NonCancellable) {
            // Logged before it is in the queue, because it can be sent the moment it gets there.
            val changes = changeRepository.make { decide().onEach { surroundings.log(it.event("change_made")) } }
            if (session != null && changes.isNotEmpty()) surroundings.sendLater()
        }
    }
}
