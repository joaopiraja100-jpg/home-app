package app.ourhome.tasks.usecases

import app.ourhome.tasks.Completion
import app.ourhome.tasks.Task
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.newId
import app.ourhome.tasks.theOneThatCounts
import kotlin.time.Clock

/** Does nothing when the task is already completed, so a double tap records it once. */
class CompleteTask(
    private val repository: TaskRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(task: Task) {
        val now = clock.now()
        repository.changeCompletions(task.routineId, task.date) { completions ->
            if (completions.theOneThatCounts() == null) {
                listOf(Completion(newId(now), task.routineId, task.date, markedAt = now, undoneAt = null))
            } else {
                emptyList()
            }
        }
    }
}
