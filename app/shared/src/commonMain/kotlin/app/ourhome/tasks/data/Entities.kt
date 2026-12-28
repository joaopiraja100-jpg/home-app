package app.ourhome.tasks.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.ourhome.tasks.Category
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
