package app.ourhome.tasks.domain

import app.ourhome.homes.domain.Person
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class Completion(
    val id: String,
    val routineId: String,
    val taskDate: LocalDate,
    val markedAt: Instant,
    /** Null when it was done on this phone before anyone signed in. */
    val completedBy: Person?,
    /** Undoing keeps the completion, so the other phone can learn about it. */
    val undoneAt: Instant?,
)

/**
 * The one marked first, among those nobody undid (ADR 0002).
 * The ID settles a tie, so that both phones choose the same one.
 */
fun List<Completion>.theOneThatCounts(): Completion? = filter { it.undoneAt == null }.minWithOrNull(compareBy({ it.markedAt }, { it.id }))
