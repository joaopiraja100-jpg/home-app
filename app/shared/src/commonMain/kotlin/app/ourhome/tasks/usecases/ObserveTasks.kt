package app.ourhome.tasks.usecases

import app.ourhome.tasks.Task
import app.ourhome.tasks.TaskRepository
import app.ourhome.tasks.theOneThatCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class ObserveTasks(
    private val repository: TaskRepository,
    private val timeZone: TimeZone,
) {
    operator fun invoke(date: LocalDate): Flow<List<Task>> =
        repository.routinesOn(date).map { routines ->
            routines.map { (routine, completions) ->
                Task(
                    routineId = routine.id,
                    date = date,
                    name = routine.name,
                    category = routine.category,
                    completedAt =
                        completions
                            .theOneThatCounts()
                            ?.markedAt
                            ?.toLocalDateTime(timeZone)
                            ?.time,
                )
            }
        }
}
