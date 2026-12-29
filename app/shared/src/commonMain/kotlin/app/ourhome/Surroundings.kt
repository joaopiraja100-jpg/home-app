package app.ourhome

import app.ourhome.sync.domain.SyncEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration

/** What the phone gives to the app. The simulation and the tests control it, except sending with the app closed, which only Android does. */
class Surroundings(
    val clock: Clock,
    val timeZone: TimeZone,
    val pause: suspend (Duration) -> Unit = ::delay,
    /** Emits when the phone is online again. */
    val connectionReturned: Flow<Unit> = emptyFlow(),
    /** Asks the phone to send the queue when it can, even if the app closes before that. */
    val sendLater: () -> Unit = {},
    val log: (SyncEvent) -> Unit = {},
)
