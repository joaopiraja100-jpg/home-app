package app.ourhome.tasks.usecases

import app.ourhome.tasks.Category
import app.ourhome.tasks.Routine
import app.ourhome.tasks.RoutineAdded
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.newId
import kotlin.time.Clock

/** For now a new routine is always for today. */
class AddRoutine(
    private val repository: TaskRepository,
    private val clock: Clock,
    private val getToday: GetToday,
) {
    suspend operator fun invoke(
        name: String,
        category: Category,
    ) {
        val now = clock.now()
        repository.add(RoutineAdded(newId(now), Routine(newId(now), name, category, date = getToday(), createdAt = now)))
    }
}
