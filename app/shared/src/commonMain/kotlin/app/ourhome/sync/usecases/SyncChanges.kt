package app.ourhome.sync.usecases

import app.ourhome.sync.domain.ChangeRepository
import app.ourhome.sync.domain.HomeApi
import app.ourhome.sync.domain.NoAnswer
import app.ourhome.sync.domain.SyncEvent
import app.ourhome.sync.domain.event
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/** Sends the queue, one change at a time and in order, and then asks for what changed (ADR 0002). */
class SyncChanges(
    private val changeRepository: ChangeRepository,
    private val homeApi: HomeApi,
    private val clock: Clock,
    private val log: (SyncEvent) -> Unit,
) {
    private val oneAtATime = Mutex()
    private var failure: String? = null

    /** False when there was no answer, and it has to be tried again later. */
    suspend operator fun invoke(): Boolean = oneAtATime.withLock { sendAndReceive() }

    private suspend fun sendAndReceive(): Boolean {
        try {
            sendQueue()
            receiveChanges()
        } catch (noAnswer: NoAnswer) {
            logFailure(noAnswer.reason)
            return false
        }
        if (failure != null) log(SyncEvent("sync_restored"))
        failure = null
        return true
    }

    private suspend fun sendQueue() {
        while (true) {
            val change = changeRepository.nextToSend() ?: return
            val rejection = homeApi.send(change)
            if (rejection == null) {
                changeRepository.removeFromQueue(change)
                log(change.event("change_sent"))
            } else {
                changeRepository.discard(change)
                log(change.event("change_rejected").copy(reason = rejection.reason))
            }
        }
    }

    private suspend fun receiveChanges() {
        do {
            val cursor = changeRepository.cursor()
            val changed = homeApi.changedAfter(cursor)
            changeRepository.receive(changed)
            if (cursor == null) {
                log(SyncEvent("copy_replaced"))
            } else {
                (changed.routines.map { it.id } + changed.completions.map { it.id }).forEach { log(SyncEvent("received", record = it)) }
            }
        } while (changed.more)
    }

    /** Offline, the app tries every few seconds. Only the first failure of each kind is worth a line. */
    private suspend fun logFailure(reason: String) {
        if (reason == failure) return
        failure = reason
        val waiting = changeRepository.waiting()
        val minutes = waiting.since?.let { (clock.now() - it).inWholeMinutes }
        log(SyncEvent("sync_failed", reason = reason, waiting = waiting.count, waitingMinutes = minutes))
    }
}
