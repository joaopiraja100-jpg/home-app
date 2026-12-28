package app.ourhome.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import app.ourhome.tasks.Category
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** For now a routine happens once, on [date]. */
@Entity(tableName = "routine", indices = [Index("date")])
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: Category,
    val date: LocalDate,
    val createdAt: Instant,
)

/** Undoing keeps the row, so the other phone can learn about it. */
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

class Converters {
    @TypeConverter fun dateToText(date: LocalDate): String = date.toString()

    @TypeConverter fun textToDate(text: String): LocalDate = LocalDate.parse(text)

    @TypeConverter fun instantToMillis(instant: Instant?): Long? = instant?.toEpochMilliseconds()

    @TypeConverter fun millisToInstant(millis: Long?): Instant? = millis?.let(Instant::fromEpochMilliseconds)
}
