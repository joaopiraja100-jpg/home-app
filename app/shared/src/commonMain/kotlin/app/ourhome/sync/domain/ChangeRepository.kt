package app.ourhome.sync.domain

import app.ourhome.tasks.domain.TaskChange
import kotlinx.coroutines.flow.Flow

/** The changes this phone still has to send, and the ones it received from the home. */
interface ChangeRepository {
    /** Emits when there is something new to send. */
    val changeMade: Flow<Unit>

    suspend fun nextToSend(): TaskChange?

    suspend fun removeFromQueue(change: TaskChange)

    /** Also makes the next answer replace the whole copy, because the phone already showed a change that will not happen. */
    suspend fun discard(change: TaskChange)

    /** How far this copy goes. Null when it has to be downloaded again. */
    suspend fun cursor(): Long?

    /** Saves what changed in the home. What was not sent yet stays on top of it. */
    suspend fun receive(changed: HomeChanges)

    suspend fun waiting(): WaitingChanges
}
