package app.ourhome.tasks.usecases

import app.ourhome.homes.domain.Person
import app.ourhome.shared.domain.newId
import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.Task
import app.ourhome.tasks.domain.TaskChange
import app.ourhome.tasks.domain.TaskCompleted
import app.ourhome.tasks.domain.TaskRepository
import app.ourhome.tasks.domain.theOneThatCounts
import kotlin.time.Clock
import kotlin.time.Instant

/** Does nothing when the task is already completed, so a double tap records it once. */
class CompleteTask(
    private val repository: TaskRepository,
    private val clock: Clock,
    private val me: Person?,
) {
    suspend operator fun invoke(task: Task) {
        val now = clock.now()
        repository.changeTask(task.routineId, task.date) { completions -> complete(task, completions, now) }
    }

    private fun complete(
        task: Task,
        completions: List<Completion>,
        now: Instant,
    ): List<TaskChange> {
        if (completions.theOneThatCounts() != null) return emptyList()

        val completion = Completion(newId(now), task.routineId, task.date, markedAt = now, completedBy = me, undoneAt = null)
        return listOf(TaskCompleted(newId(now), completion))
    }
}
