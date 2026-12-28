package app.ourhome.tasks.usecases

import app.ourhome.tasks.Task
import app.ourhome.tasks.TaskRepository
import kotlin.time.Clock

/** Undoes every completion of the task, or another one would start to count. */
class UndoCompletion(
    private val repository: TaskRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(task: Task) {
        val now = clock.now()
        repository.changeCompletions(task.routineId, task.date) { completions ->
            completions.filter { it.undoneAt == null }.map { it.copy(undoneAt = now) }
        }
    }
}
