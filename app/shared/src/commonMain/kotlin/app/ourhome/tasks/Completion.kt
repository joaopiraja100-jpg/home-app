package app.ourhome.tasks

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class Completion(
    val id: String,
    val routineId: String,
    val taskDate: LocalDate,
    val markedAt: Instant,
    /** Undoing keeps the completion, so the other phone can learn about it. */
    val undoneAt: Instant?,
)

/** The one marked first, among those nobody undid (ADR 0002). */
fun List<Completion>.theOneThatCounts(): Completion? = filter { it.undoneAt == null }.minByOrNull { it.markedAt }
