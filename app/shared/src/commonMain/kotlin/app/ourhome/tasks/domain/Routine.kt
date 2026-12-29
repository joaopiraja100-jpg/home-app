package app.ourhome.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** The database and the queue keep these names, so they can never change. */
enum class Category { HOME, PLANTS, PETS, PERSONAL }

/** For now a routine happens once, on [date]. */
data class Routine(
    val id: String,
    val name: String,
    val category: Category,
    val date: LocalDate,
    val createdAt: Instant,
)
