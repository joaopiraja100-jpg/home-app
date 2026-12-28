package app.ourhome.changes.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import app.ourhome.changes.Changed
import app.ourhome.changes.PhoneCopy
import app.ourhome.changes.Waiting
import app.ourhome.database.HomeDatabase
import app.ourhome.homes.data.PersonEntity
import app.ourhome.tasks.TaskChange
import app.ourhome.tasks.data.apply
import app.ourhome.tasks.data.deleteAll
import app.ourhome.tasks.data.save
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

/** The only code that writes the tables of the home. A new subject adds its tables here. */
class RoomPhoneCopy(
    private val database: HomeDatabase,
) : PhoneCopy {
    private val queue = database.pendingChanges()
    private val tasks = database.tasks()

    override val changeMade: Flow<Unit> =
        queue
            .lastPosition()
            .filterNotNull()
            .distinctUntilChanged()
            .map { }

    /** Puts the changes that [decide] returns in the queue and applies them to the tables: all of it, or nothing. */
    suspend fun make(decide: suspend () -> List<TaskChange>): List<TaskChange> =
        inTransaction {
            decide().onEach { change ->
                queue.add(change.toPending())
                tasks.apply(change)
            }
        }

    override suspend fun nextToSend(): TaskChange? = queue.first()?.toChange()

    override suspend fun removeFromQueue(change: TaskChange) = queue.delete(change.id)

    override suspend fun discard(change: TaskChange) =
        inTransaction {
            queue.delete(change.id)
            queue.forgetCursor()
        }

    override suspend fun cursor(): Long? = queue.cursor()

    override suspend fun receive(changed: Changed) =
        inTransaction {
            if (queue.cursor() == null) tasks.deleteAll()
            database.people().save(changed.people.map { PersonEntity(it.id, it.name) })
            tasks.save(changed.routines, changed.completions)
            queue.all().forEach { tasks.apply(it.toChange()) }
            queue.save(CursorEntity(changed.cursor))
        }

    override suspend fun waiting(): Waiting = queue.all().let { Waiting(it.size, it.firstOrNull()?.madeAt) }

    private suspend fun <T> inTransaction(work: suspend () -> T): T =
        database
            .useWriterConnection { connection -> connection.immediateTransaction { work() } }
            // Room does this by itself only for a transaction that starts in a DAO.
            .also { database.invalidationTracker.refreshAsync() }
}
