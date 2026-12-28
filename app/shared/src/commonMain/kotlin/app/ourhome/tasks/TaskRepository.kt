package app.ourhome.tasks

import app.ourhome.tasks.data.CompletionEntity
import app.ourhome.tasks.data.RoutineEntity
import app.ourhome.tasks.data.TaskDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.uuid.Uuid

class TaskRepository(
    private val dao: TaskDao,
    private val clock: Clock,
    private val timeZone: TimeZone,
) {
    fun today(): LocalDate = clock.todayIn(timeZone)

    fun tasksOn(date: LocalDate): Flow<List<Task>> =
        dao.tasksOn(date).map { rows ->
            rows.map { row ->
                Task(
                    routineId = row.routineId,
                    date = date,
                    name = row.name,
                    category = row.category,
                    completedAt = row.completedAt?.toLocalDateTime(timeZone)?.time,
                )
            }
        }

    suspend fun addRoutineForToday(
        name: String,
        category: Category,
    ) = dao.insert(
        RoutineEntity(
            id = Uuid.random().toString(),
            name = name,
            category = category,
            date = today(),
            createdAt = clock.now(),
        ),
    )

    suspend fun complete(task: Task) =
        dao.complete(
            CompletionEntity(
                id = Uuid.random().toString(),
                routineId = task.routineId,
                taskDate = task.date,
                markedAt = clock.now(),
                undoneAt = null,
            ),
        )

    suspend fun undoCompletion(task: Task) = dao.undoCompletion(task.routineId, task.date, clock.now())
}
