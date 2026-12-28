package app.ourhome.tasks.usecases

import app.ourhome.tasks.CompletionUndone
import app.ourhome.tasks.Task
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.newId
import kotlin.time.Clock

/** Undoes every completion of the task, or another one would start to count. */
class UndoCompletion(
    private val repository: TaskRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(task: Task) {
        val now = clock.now()
        repository.changeTask(task.routineId, task.date) { completions ->
            completions.filter { it.undoneAt == null }.map { CompletionUndone(newId(now), it.id, undoneAt = now) }
        }
    }
}
