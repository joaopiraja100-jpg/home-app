package app.ourhome.tasks.usecases

import app.ourhome.homes.domain.Person
import app.ourhome.tasks.domain.Task
import app.ourhome.tasks.domain.TaskRepository
import app.ourhome.tasks.domain.theOneThatCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class ObserveTasks(
    private val repository: TaskRepository,
    private val timeZone: TimeZone,
    private val me: Person?,
) {
    operator fun invoke(date: LocalDate): Flow<List<Task>> =
        repository.routinesOn(date).map { routines ->
            routines.map { (routine, completions) ->
                val completion = completions.theOneThatCounts()
                Task(
                    routineId = routine.id,
                    date = date,
                    name = routine.name,
                    category = routine.category,
                    completedAt = completion?.markedAt?.toLocalDateTime(timeZone)?.time,
                    completedByOther = completion?.completedBy?.takeIf { it.id != me?.id }?.name,
                )
            }
        }
}
