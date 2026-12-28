package app.ourhome.tasks.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import app.ourhome.tasks.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class TaskRow(
    val routineId: String,
    val name: String,
    val category: Category,
    val completedAt: Instant?,
)

@Dao
abstract class TaskDao {
    // The completion marked first is the one that counts (ADR 0002).
    @Query(
        """
        SELECT r.id AS routineId, r.name, r.category,
            (SELECT MIN(c.markedAt) FROM completion c
             WHERE c.routineId = r.id AND c.taskDate = r.date AND c.undoneAt IS NULL) AS completedAt
        FROM routine r
        WHERE r.date = :date
        ORDER BY r.createdAt, r.id
        """,
    )
    abstract fun tasksOn(date: LocalDate): Flow<List<TaskRow>>

    @Insert
    abstract suspend fun insert(routine: RoutineEntity)

    /** Does nothing when the task is already completed, so a double tap records it once. */
    @Transaction
    open suspend fun complete(completion: CompletionEntity) {
        if (!isCompleted(completion.routineId, completion.taskDate)) insert(completion)
    }

    @Query("UPDATE completion SET undoneAt = :at WHERE routineId = :routineId AND taskDate = :date AND undoneAt IS NULL")
    abstract suspend fun undoCompletion(
        routineId: String,
        date: LocalDate,
        at: Instant,
    )

    @Query("SELECT EXISTS(SELECT 1 FROM completion WHERE routineId = :routineId AND taskDate = :date AND undoneAt IS NULL)")
    protected abstract suspend fun isCompleted(
        routineId: String,
        date: LocalDate,
    ): Boolean

    @Insert
    protected abstract suspend fun insert(completion: CompletionEntity)
}
