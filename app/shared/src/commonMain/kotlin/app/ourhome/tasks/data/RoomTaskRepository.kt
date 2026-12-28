package app.ourhome.tasks.data

import app.ourhome.tasks.Completion
import app.ourhome.tasks.Routine
import app.ourhome.tasks.RoutineAdded
import app.ourhome.tasks.TaskChange
import app.ourhome.tasks.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Reads the tables, but never writes them: [make] does, so that nothing changes without being sent. */
class RoomTaskRepository(
    private val dao: TaskDao,
    private val make: suspend (decide: suspend () -> List<TaskChange>) -> Unit,
) : TaskRepository {
    override fun routinesOn(date: LocalDate): Flow<Map<Routine, List<Completion>>> =
        dao.routinesOn(date).map { routines ->
            routines.entries.associate { (routine, completions) -> routine.toRoutine() to completions.map { it.toCompletion() } }
        }

    override suspend fun add(change: RoutineAdded) = make { listOf(change) }

    override suspend fun changeTask(
        routineId: String,
        date: LocalDate,
        decide: (List<Completion>) -> List<TaskChange>,
    ) = make { decide(dao.completionsOf(routineId, date).map { it.toCompletion() }) }
}
