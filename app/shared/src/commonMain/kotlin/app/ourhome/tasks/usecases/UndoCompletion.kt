package app.ourhome.tasks.usecases

import app.ourhome.shared.domain.newId
import app.ourhome.tasks.domain.CompletionUndone
import app.ourhome.tasks.domain.Task
import app.ourhome.tasks.domain.TaskRepository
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
