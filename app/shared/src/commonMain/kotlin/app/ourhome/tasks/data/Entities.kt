package app.ourhome.tasks.data

import androidx.room.Entity
import androidx.room.ForeignKey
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

@Entity(
    tableName = "completion",
    foreignKeys = [ForeignKey(RoutineEntity::class, parentColumns = ["id"], childColumns = ["routineId"])],
    indices = [Index("routineId", "taskDate")],
)
data class CompletionEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val taskDate: LocalDate,
    val markedAt: Instant,
    val undoneAt: Instant?,
)
