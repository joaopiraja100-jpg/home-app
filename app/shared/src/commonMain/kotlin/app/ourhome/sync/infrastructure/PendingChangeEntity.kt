package app.ourhome.sync.infrastructure

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/** A change that was not sent yet. [position] is the order they were made in, and is never used twice. */
@Entity(tableName = "pending_change", indices = [Index("id", unique = true)])
data class PendingChangeEntity(
    @PrimaryKey(autoGenerate = true) val position: Long = 0,
    val id: String,
    /** A [StoredChange] as JSON. */
    val content: String,
    val madeAt: Instant,
)

/** How far the copy goes. The table is empty until the first download, and when the copy has to be replaced. */
@Entity(tableName = "sync_cursor")
data class CursorEntity(
    val cursor: Long,
    @PrimaryKey val id: Int = 0,
)
