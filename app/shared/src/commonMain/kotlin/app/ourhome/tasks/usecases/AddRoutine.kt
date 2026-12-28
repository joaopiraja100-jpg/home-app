package app.ourhome.tasks.usecases

import app.ourhome.homes.usecases.GetToday
import app.ourhome.shared.domain.newId
import app.ourhome.tasks.domain.Category
import app.ourhome.tasks.domain.Routine
import app.ourhome.tasks.domain.RoutineAdded
import app.ourhome.tasks.domain.TaskRepository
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
