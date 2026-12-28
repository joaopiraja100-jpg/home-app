package app.ourhome.sync.domain

import app.ourhome.homes.domain.Person
import app.ourhome.tasks.domain.Completion
import app.ourhome.tasks.domain.Routine

/** What changed in the home, for the phone to catch up. */
data class HomeChanges(
    val people: List<Person>,
    val routines: List<Routine>,
    val completions: List<Completion>,
    val cursor: Long,
    /** Whether there is more to ask for after [cursor]. */
    val more: Boolean,
)
