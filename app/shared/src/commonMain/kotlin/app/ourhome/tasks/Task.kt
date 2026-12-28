package app.ourhome.tasks

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class Category { HOME, PLANTS, PETS, PERSONAL }

/** One occurrence of a routine. It is not stored: the routine and the [date] identify it. */
data class Task(
    val routineId: String,
    val date: LocalDate,
    val name: String,
    val category: Category,
    /** When it was completed, or null while it is still to be done. */
    val completedAt: LocalTime?,
)
