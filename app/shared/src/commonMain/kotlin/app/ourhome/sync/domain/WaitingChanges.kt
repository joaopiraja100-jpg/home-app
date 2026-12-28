package app.ourhome.sync.domain

import kotlin.time.Instant

/** How many changes were not sent yet, and when the oldest was made. */
data class WaitingChanges(
    val count: Int,
    val since: Instant?,
)
