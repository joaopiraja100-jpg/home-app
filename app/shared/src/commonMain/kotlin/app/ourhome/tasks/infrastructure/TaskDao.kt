package app.ourhome.tasks.infrastructure

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

@Dao
interface TaskDao {
    @Query(
        """
        SELECT routine.*, completion.*, person.name AS completedByName FROM routine
        LEFT JOIN completion ON completion.routineId = routine.id AND completion.taskDate = :date
        LEFT JOIN person ON person.id = completion.completedBy
        WHERE routine.date = :date
        ORDER BY routine.createdAt, routine.id
        """,
    )
    fun routinesOn(date: LocalDate): Flow<Map<RoutineEntity, List<NamedCompletion>>>

    @Query(
        """
        SELECT completion.*, person.name AS completedByName FROM completion
        LEFT JOIN person ON person.id = completion.completedBy
        WHERE routineId = :routineId AND taskDate = :date
        """,
    )
    suspend fun completionsOf(
        routineId: String,
        date: LocalDate,
    ): List<NamedCompletion>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addIfNew(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addIfNew(completion: CompletionEntity)

    @Query("UPDATE completion SET undoneAt = :undoneAt WHERE id = :id AND undoneAt IS NULL")
    suspend fun undo(
        id: String,
        undoneAt: Instant,
    )

    @Upsert
    suspend fun saveRoutines(routines: List<RoutineEntity>)

    @Upsert
    suspend fun saveCompletions(completions: List<CompletionEntity>)

    @Query("DELETE FROM routine")
    suspend fun deleteRoutines()

    @Query("DELETE FROM completion")
    suspend fun deleteCompletions()
}
