package app.ourhome.tasks.data

import app.ourhome.homes.Person
import app.ourhome.tasks.Completion
import app.ourhome.tasks.CompletionUndone
import app.ourhome.tasks.Routine
import app.ourhome.tasks.RoutineAdded
import app.ourhome.tasks.TaskChange
import app.ourhome.tasks.TaskCompleted

/** Applies a change to the tables. Applying it again does nothing. */
suspend fun TaskDao.apply(change: TaskChange) {
    when (change) {
        is RoutineAdded -> addIfNew(change.routine.toEntity())
        is TaskCompleted -> addIfNew(change.completion.toEntity())
        is CompletionUndone -> undo(change.completionId, change.undoneAt)
    }
}

suspend fun TaskDao.save(
    routines: List<Routine>,
    completions: List<Completion>,
) {
    saveRoutines(routines.map { it.toEntity() })
    saveCompletions(completions.map { it.toEntity() })
}

suspend fun TaskDao.deleteAll() {
    deleteCompletions()
    deleteRoutines()
}

internal fun RoutineEntity.toRoutine() = Routine(id, name, category, date, createdAt)

private fun Routine.toEntity() = RoutineEntity(id, name, category, date, createdAt)

/** Only the person's own name can be missing, before the first sync, and it is never shown. */
internal fun NamedCompletion.toCompletion() =
    with(completion) {
        Completion(id, routineId, taskDate, markedAt, completedBy?.let { Person(it, completedByName.orEmpty()) }, undoneAt)
    }

private fun Completion.toEntity() = CompletionEntity(id, routineId, taskDate, markedAt, completedBy?.id, undoneAt)
