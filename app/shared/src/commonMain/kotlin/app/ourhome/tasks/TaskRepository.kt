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
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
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
    ) {
        val now = clock.now()
        dao.insert(RoutineEntity(newId(now), name, category, date = today(), createdAt = now))
    }

    suspend fun complete(task: Task) {
        val now = clock.now()
        dao.complete(CompletionEntity(newId(now), task.routineId, task.date, markedAt = now, undoneAt = null))
    }

    suspend fun undoCompletion(task: Task) = dao.undoCompletion(task.routineId, task.date, clock.now())

    /** UUID version 7: starts with the time, so new records stay together in the database's indexes. */
    @OptIn(ExperimentalUuidApi::class)
    private fun newId(at: Instant): String = Uuid.generateV7NonMonotonicAt(at).toString()
}
