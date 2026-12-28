package app.ourhome.tasks.infrastructure

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.ourhome.homes.domain.Person
import app.ourhome.tasks.domain.Category
import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.Routine
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

@Entity(tableName = "routine", indices = [Index("date")])
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: Category,
    val date: LocalDate,
    val createdAt: Instant,
)

/** It has no foreign key, because the API can send a completion before its routine. */
@Entity(tableName = "completion", indices = [Index("routineId", "taskDate")])
data class CompletionEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val taskDate: LocalDate,
    val markedAt: Instant,
    val completedBy: String?,
    val undoneAt: Instant?,
)

/** A completion as the screens read it, with the name of who made it. */
data class NamedCompletion(
    @Embedded val completion: CompletionEntity,
    val completedByName: String?,
)

internal fun RoutineEntity.toRoutine() = Routine(id, name, category, date, createdAt)

internal fun Routine.toEntity() = RoutineEntity(id, name, category, date, createdAt)

/** Only the person's own name can be missing, before the first sync, and it is never shown. */
internal fun NamedCompletion.toCompletion() =
    Completion(
        completion.id,
        completion.routineId,
        completion.taskDate,
        completion.markedAt,
        completion.completedBy?.let { Person(it, completedByName.orEmpty()) },
        completion.undoneAt,
    )

internal fun Completion.toEntity() = CompletionEntity(id, routineId, taskDate, markedAt, completedBy?.id, undoneAt)
