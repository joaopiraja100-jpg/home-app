package app.ourhome.changes.data

import app.ourhome.homes.Person
import app.ourhome.tasks.Category
import app.ourhome.tasks.Completion
import app.ourhome.tasks.CompletionUndone
import app.ourhome.tasks.Routine
import app.ourhome.tasks.RoutineAdded
import app.ourhome.tasks.TaskChange
import app.ourhome.tasks.TaskCompleted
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

internal fun TaskChange.toPending(): PendingChangeEntity {
    val (stored, madeAt) =
        when (this) {
            is RoutineAdded -> {
                with(routine) { StoredChange.AddedRoutine(id, name, category, date, createdAt) to createdAt }
            }

            is TaskCompleted -> {
                with(completion) { StoredChange.CompletedTask(id, routineId, taskDate, markedAt, completedBy?.id) to markedAt }
            }

            is CompletionUndone -> {
                StoredChange.UndoneCompletion(completionId, undoneAt) to undoneAt
            }
        }
    return PendingChangeEntity(id = id, content = Json.encodeToString<StoredChange>(stored), madeAt = madeAt)
}

internal fun PendingChangeEntity.toChange(): TaskChange =
    when (val stored = Json.decodeFromString<StoredChange>(content)) {
        is StoredChange.AddedRoutine -> RoutineAdded(id, with(stored) { Routine(id, name, category, date, createdAt) })
        is StoredChange.CompletedTask -> TaskCompleted(id, stored.toCompletion())
        is StoredChange.UndoneCompletion -> CompletionUndone(id, stored.completionId, stored.undoneAt)
    }

/** The name is not kept: the tables and the API only need to know who it was. */
private fun StoredChange.CompletedTask.toCompletion() =
    Completion(id, routineId, taskDate, markedAt, completedBy?.let { Person(it, name = "") }, undoneAt = null)
