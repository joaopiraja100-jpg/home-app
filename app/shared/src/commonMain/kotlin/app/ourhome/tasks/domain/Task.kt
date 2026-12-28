package app.ourhome.tasks.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** One occurrence of a routine. It is not stored: the routine and the [date] identify it. */
data class Task(
    val routineId: String,
    val date: LocalDate,
    val name: String,
    val category: Category,
    /** When it was completed, or null while it is still to be done. */
    val completedAt: LocalTime?,
    /** The name of the other person, when they were the one who completed it. */
    val completedByOther: String?,
)
