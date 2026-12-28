package app.ourhome.tasks.usecases

import app.ourhome.homes.Person
import app.ourhome.tasks.Completion
import app.ourhome.tasks.Task
import app.ourhome.tasks.TaskCompleted
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.newId
import app.ourhome.tasks.theOneThatCounts
import kotlin.time.Clock

/** Does nothing when the task is already completed, so a double tap records it once. */
class CompleteTask(
    private val repository: TaskRepository,
    private val clock: Clock,
    private val me: Person?,
) {
    suspend operator fun invoke(task: Task) {
        val now = clock.now()
        repository.changeTask(task.routineId, task.date) { completions ->
            if (completions.theOneThatCounts() == null) {
                val completion = Completion(newId(now), task.routineId, task.date, markedAt = now, completedBy = me, undoneAt = null)
                listOf(TaskCompleted(newId(now), completion))
            } else {
                emptyList()
            }
        }
    }
}
