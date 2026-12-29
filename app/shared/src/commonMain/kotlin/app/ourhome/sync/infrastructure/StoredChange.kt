package app.ourhome.sync.infrastructure

import app.ourhome.homes.domain.Person
import app.ourhome.tasks.domain.Category
import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.CompletionUndone
import app.ourhome.tasks.domain.Routine
import app.ourhome.tasks.domain.RoutineAdded
import app.ourhome.tasks.domain.TaskChange
import app.ourhome.tasks.domain.TaskCompleted
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * How a change waits in the queue. A phone can be updated with changes in it, so these names can never change
 * and a new field needs a default value.
 */
@Serializable
sealed interface StoredChange {
    @Serializable
    @SerialName("routine_added")
    data class AddedRoutine(
        val id: String,
        val name: String,
        val category: Category,
        val date: LocalDate,
        val createdAt: Instant,
    ) : StoredChange

    @Serializable
    @SerialName("task_completed")
    data class CompletedTask(
        val id: String,
        val routineId: String,
        val taskDate: LocalDate,
        val markedAt: Instant,
        val completedBy: String?,
    ) : StoredChange

    @Serializable
    @SerialName("completion_undone")
    data class UndoneCompletion(
        val completionId: String,
        val undoneAt: Instant,
    ) : StoredChange
}

internal fun TaskChange.toPending() =
    PendingChangeEntity(id = id, content = Json.encodeToString<StoredChange>(toStored()), madeAt = madeAt())

private fun TaskChange.toStored(): StoredChange =
    when (this) {
        is RoutineAdded -> {
            StoredChange.AddedRoutine(routine.id, routine.name, routine.category, routine.date, routine.createdAt)
        }

        is TaskCompleted -> {
            StoredChange.CompletedTask(
                completion.id,
                completion.routineId,
                completion.taskDate,
                completion.markedAt,
                completion.completedBy?.id,
            )
        }

        is CompletionUndone -> {
            StoredChange.UndoneCompletion(completionId, undoneAt)
        }
    }

private fun TaskChange.madeAt(): Instant =
    when (this) {
        is RoutineAdded -> routine.createdAt
        is TaskCompleted -> completion.markedAt
        is CompletionUndone -> undoneAt
    }

internal fun PendingChangeEntity.toChange(): TaskChange =
    when (val stored = Json.decodeFromString<StoredChange>(content)) {
        is StoredChange.AddedRoutine -> RoutineAdded(id, stored.toRoutine())
        is StoredChange.CompletedTask -> TaskCompleted(id, stored.toCompletion())
        is StoredChange.UndoneCompletion -> CompletionUndone(id, stored.completionId, stored.undoneAt)
    }

private fun StoredChange.AddedRoutine.toRoutine() = Routine(id, name, category, date, createdAt)

/** The name is not kept: the tables and the API only need to know who it was. */
private fun StoredChange.CompletedTask.toCompletion() =
    Completion(id, routineId, taskDate, markedAt, completedBy?.let { Person(it, name = "") }, undoneAt = null)
