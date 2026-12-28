package app.ourhome.sync.domain

import app.ourhome.tasks.domain.TaskChange

/** What the logs say about the sync. It has only known fields, never anything a person typed. See docs/observability.md. */
data class SyncEvent(
    val name: String,
    /** The key of the change, the same one the API logs. */
    val change: String? = null,
    /** The routine or completion, which links the change to what the other phone received. */
    val record: String? = null,
    val reason: String? = null,
    val waiting: Int? = null,
    val waitingMinutes: Long? = null,
) {
    override fun toString() =
        listOf(
            "event" to name,
            "change" to change,
            "record" to record,
            "reason" to reason,
            "waiting" to waiting,
            "waitingMinutes" to waitingMinutes,
        ).filter { (_, value) -> value != null }
            .joinToString(" ") { (field, value) -> "$field=$value" }
}

fun TaskChange.event(name: String) = SyncEvent(name, change = id, record = recordId)
