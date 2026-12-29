package app.ourhome.tasks.infrastructure

import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.CompletionUndone
import app.ourhome.tasks.domain.Routine
import app.ourhome.tasks.domain.RoutineAdded
import app.ourhome.tasks.domain.TaskChange
import app.ourhome.tasks.domain.TaskCompleted

/** Writes the tables of the tasks. Only the sync uses it, so that nothing changes without being sent. */
class TaskTables(
    private val dao: TaskDao,
) {
    /** Applying a change again does nothing. */
    suspend fun apply(change: TaskChange) {
        when (change) {
            is RoutineAdded -> dao.addIfNew(change.routine.toEntity())
            is TaskCompleted -> dao.addIfNew(change.completion.toEntity())
            is CompletionUndone -> dao.undo(change.completionId, change.undoneAt)
        }
    }

    suspend fun save(
        routines: List<Routine>,
        completions: List<Completion>,
    ) {
        dao.saveRoutines(routines.map { it.toEntity() })
        dao.saveCompletions(completions.map { it.toEntity() })
    }

    suspend fun deleteAll() {
        dao.deleteCompletions()
        dao.deleteRoutines()
    }
}
