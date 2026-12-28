package app.ourhome.sync.domain

import app.ourhome.tasks.domain.TaskChange

/** The home as both phones share it. Both functions throw [NoAnswer] when the phone has to try again later. */
interface HomeApi {
    /** Null when the home has the change, whether it arrived now or before. */
    suspend fun send(change: TaskChange): Rejection?

    /** What changed after the cursor of the last answer. Everything, when there was none. */
    suspend fun changedAfter(cursor: Long?): HomeChanges
}

/** The change can never be applied. [reason] is for the logs. */
class Rejection(
    val reason: String,
)

/** Nobody knows whether the home got the request. [reason] is for the logs. */
class NoAnswer(
    val reason: String,
    cause: Throwable? = null,
) : Exception(reason, cause)
