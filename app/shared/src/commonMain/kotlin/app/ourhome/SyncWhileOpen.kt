package app.ourhome

import app.ourhome.sync.domain.ChangeRepository
import app.ourhome.sync.usecases.SyncChanges
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** While the app is open: at once, after each change, when the connection comes back, and every few seconds. */
class SyncWhileOpen(
    private val syncChanges: SyncChanges,
    private val changeRepository: ChangeRepository,
    private val connectionReturned: Flow<Unit>,
    private val pause: suspend (Duration) -> Unit,
) {
    /** Runs until it is cancelled. A reason that arrives during a sync leads to one more. */
    suspend operator fun invoke() = merge(regularly(), changeRepository.changeMade, connectionReturned).conflate().collect { syncChanges() }

    private fun regularly() =
        flow {
            while (true) {
                emit(Unit)
                pause(interval)
            }
        }

    private companion object {
        val interval = 10.seconds
    }
}
