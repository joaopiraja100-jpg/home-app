package app.ourhome.changes

import app.ourhome.tasks.TaskChange
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** The home as this phone keeps it, with the queue of changes that were not sent yet. */
interface PhoneCopy {
    /** Emits when there is something new to send. */
    val changeMade: Flow<Unit>

    suspend fun nextToSend(): TaskChange?

    suspend fun removeFromQueue(change: TaskChange)

    /** Also makes the next answer replace the whole copy, because the phone already showed a change that will not happen. */
    suspend fun discard(change: TaskChange)

    /** How far this copy goes. Null when it has to be downloaded again. */
    suspend fun cursor(): Long?

    /** Saves what changed in the home. What was not sent yet stays on top of it. */
    suspend fun receive(changed: Changed)

    suspend fun waiting(): Waiting
}

/** How many changes were not sent yet, and when the oldest was made. */
data class Waiting(
    val count: Int,
    val since: Instant?,
)
