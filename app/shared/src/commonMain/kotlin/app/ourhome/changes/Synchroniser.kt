package app.ourhome.changes

import app.ourhome.tasks.TaskChange
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/** Sends the queue, one change at a time and in order, and then asks for what changed (ADR 0002). */
class Synchroniser(
    private val copy: PhoneCopy,
    private val api: HomeApi,
    private val clock: Clock,
    private val log: (SyncEvent) -> Unit,
) {
    private val oneAtATime = Mutex()
    private var failure: String? = null

    /** False when there was no answer, and it has to be tried again later. */
    suspend fun sync(): Boolean =
        oneAtATime.withLock {
            try {
                sendQueue()
                receiveChanges()
                if (failure != null) log(SyncEvent("sync_restored"))
                failure = null
                true
            } catch (noAnswer: NoAnswer) {
                logFailure(noAnswer.reason)
                false
            }
        }

    private suspend fun sendQueue() {
        while (true) {
            val change = copy.nextToSend() ?: return
            val rejection = api.send(change)
            if (rejection == null) {
                copy.removeFromQueue(change)
                log(change.event("change_sent"))
            } else {
                copy.discard(change)
                log(change.event("change_rejected").copy(reason = rejection.reason))
            }
        }
    }

    private suspend fun receiveChanges() {
        do {
            val cursor = copy.cursor()
            val changed = api.changedAfter(cursor)
            copy.receive(changed)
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
        val waiting = copy.waiting()
        val minutes = waiting.since?.let { (clock.now() - it).inWholeMinutes }
        log(SyncEvent("sync_failed", reason = reason, waiting = waiting.count, waitingMinutes = minutes))
    }
}

fun TaskChange.event(name: String) = SyncEvent(name, change = id, record = recordId)
