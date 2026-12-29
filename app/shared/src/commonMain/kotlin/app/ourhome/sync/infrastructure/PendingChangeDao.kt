package app.ourhome.sync.infrastructure

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingChangeDao {
    @Insert
    suspend fun add(change: PendingChangeEntity)

    @Query("SELECT * FROM pending_change ORDER BY position")
    suspend fun all(): List<PendingChangeEntity>

    @Query("SELECT * FROM pending_change ORDER BY position LIMIT 1")
    suspend fun first(): PendingChangeEntity?

    /** Null when nothing is waiting. */
    @Query("SELECT MAX(position) FROM pending_change")
    fun lastPosition(): Flow<Long?>

    @Query("DELETE FROM pending_change WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT cursor FROM sync_cursor")
    suspend fun cursor(): Long?

    @Upsert
    suspend fun save(cursor: CursorEntity)

    @Query("DELETE FROM sync_cursor")
    suspend fun forgetCursor()
}
