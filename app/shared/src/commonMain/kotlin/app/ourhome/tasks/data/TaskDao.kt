package app.ourhome.tasks.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
abstract class TaskDao {
    @Query(
        """
        SELECT * FROM routine
        LEFT JOIN completion ON completion.routineId = routine.id AND completion.taskDate = :date
        WHERE routine.date = :date
        ORDER BY routine.createdAt, routine.id
        """,
    )
    abstract fun routinesOn(date: LocalDate): Flow<Map<RoutineEntity, List<CompletionEntity>>>

    @Insert
    abstract suspend fun insert(routine: RoutineEntity)

    @Transaction
    open suspend fun changeCompletions(
        routineId: String,
        date: LocalDate,
        change: (List<CompletionEntity>) -> List<CompletionEntity>,
    ) = save(change(completions(routineId, date)))

    @Query("SELECT * FROM completion WHERE routineId = :routineId AND taskDate = :date")
    protected abstract suspend fun completions(
        routineId: String,
        date: LocalDate,
    ): List<CompletionEntity>

    @Upsert
    protected abstract suspend fun save(completions: List<CompletionEntity>)
}
