package app.ourhome.tasks.data

import app.ourhome.tasks.Completion
import app.ourhome.tasks.Routine
import app.ourhome.tasks.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RoomTaskRepository(
    private val dao: TaskDao,
) : TaskRepository {
    override fun routinesOn(date: LocalDate): Flow<Map<Routine, List<Completion>>> =
        dao.routinesOn(date).map { routines ->
            routines.entries.associate { (routine, completions) -> routine.toRoutine() to completions.map { it.toCompletion() } }
        }

    override suspend fun add(routine: Routine) = dao.insert(routine.toEntity())

    override suspend fun changeCompletions(
        routineId: String,
        date: LocalDate,
        change: (List<Completion>) -> List<Completion>,
    ) = dao.changeCompletions(routineId, date) { completions ->
        change(completions.map { it.toCompletion() }).map { it.toEntity() }
    }
}

private fun RoutineEntity.toRoutine() = Routine(id, name, category, date, createdAt)

private fun Routine.toEntity() = RoutineEntity(id, name, category, date, createdAt)

private fun CompletionEntity.toCompletion() = Completion(id, routineId, taskDate, markedAt, undoneAt)

private fun Completion.toEntity() = CompletionEntity(id, routineId, taskDate, markedAt, undoneAt)
