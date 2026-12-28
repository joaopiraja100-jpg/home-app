package app.ourhome.sync.infrastructure

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import app.ourhome.database.HomeDatabase
import app.ourhome.homes.infrastructure.PersonEntity
import app.ourhome.sync.domain.ChangeRepository
import app.ourhome.sync.domain.HomeChanges
import app.ourhome.sync.domain.WaitingChanges
import app.ourhome.tasks.domain.TaskChange
import app.ourhome.tasks.infrastructure.TaskTables
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

/** The only code that writes the tables of the home. A new subject adds its tables here. */
class RoomChangeRepository(
    private val database: HomeDatabase,
) : ChangeRepository {
    private val queue = database.pendingChanges()
    private val tasks = TaskTables(database.tasks())

    override val changeMade: Flow<Unit> =
        queue
            .lastPosition()
            .filterNotNull()
            .distinctUntilChanged()
            .map { }

    /** Puts the changes that [decide] returns in the queue and applies them to the tables: all of it, or nothing. */
    suspend fun make(decide: suspend () -> List<TaskChange>): List<TaskChange> = inTransaction { queueAndApply(decide()) }

    private suspend fun queueAndApply(changes: List<TaskChange>): List<TaskChange> {
        for (change in changes) {
            queue.add(change.toPending())
            tasks.apply(change)
        }
        return changes
    }

    override suspend fun nextToSend(): TaskChange? = queue.first()?.toChange()

    override suspend fun removeFromQueue(change: TaskChange) = queue.delete(change.id)

    override suspend fun discard(change: TaskChange) {
        inTransaction {
            queue.delete(change.id)
            queue.forgetCursor()
        }
    }

    override suspend fun cursor(): Long? = queue.cursor()

    override suspend fun receive(changed: HomeChanges) {
        inTransaction {
            if (queue.cursor() == null) tasks.deleteAll()
            database.people().save(changed.people.map { PersonEntity(it.id, it.name) })
            tasks.save(changed.routines, changed.completions)
            queue.all().forEach { tasks.apply(it.toChange()) }
            queue.save(CursorEntity(changed.cursor))
        }
    }

    override suspend fun waiting(): WaitingChanges {
        val changes = queue.all()
        return WaitingChanges(changes.size, changes.firstOrNull()?.madeAt)
    }

    private suspend fun <T> inTransaction(work: suspend () -> T): T {
        val result = database.useWriterConnection { connection -> connection.immediateTransaction { work() } }
        // Room does this by itself only for a transaction that starts in a DAO.
        database.invalidationTracker.refreshAsync()
        return result
    }
}
