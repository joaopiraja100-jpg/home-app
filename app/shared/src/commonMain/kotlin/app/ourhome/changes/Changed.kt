package app.ourhome.changes

import app.ourhome.homes.Person
import app.ourhome.tasks.Completion
import app.ourhome.tasks.Routine

/** What the phone needs to catch up with the home. */
data class Changed(
    val people: List<Person>,
    val routines: List<Routine>,
    val completions: List<Completion>,
    val cursor: Long,
    /** Whether there is more to ask for after [cursor]. */
    val more: Boolean,
)
