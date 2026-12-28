package app.ourhome.tasks

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Where the routines and completions of the home are kept. */
interface TaskRepository {
    /** The day's routines, oldest first, with their completions. Emits again when any of them changes. */
    fun routinesOn(date: LocalDate): Flow<Map<Routine, List<Completion>>>

    suspend fun add(routine: Routine)

    /**
     * Gives the task's completions to [change] and saves the ones it returns.
     * Nothing else changes them in between.
     */
    suspend fun changeCompletions(
        routineId: String,
        date: LocalDate,
        change: (List<Completion>) -> List<Completion>,
    )
}
