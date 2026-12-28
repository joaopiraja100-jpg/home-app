package app.ourhome.tasks.usecases

import app.ourhome.homes.domain.Person
import app.ourhome.shared.domain.newId
import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.Task
import app.ourhome.tasks.domain.TaskCompleted
import app.ourhome.tasks.domain.TaskRepository
import app.ourhome.tasks.domain.theOneThatCounts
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
