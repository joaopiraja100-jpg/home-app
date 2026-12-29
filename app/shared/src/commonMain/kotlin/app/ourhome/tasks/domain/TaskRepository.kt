package app.ourhome.tasks.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Where the routines and completions of the home are kept. What is changed here also reaches the other phone. */
interface TaskRepository {
    /** The day's routines, oldest first, with their completions. Emits again when any of them changes. */
    fun routinesOn(date: LocalDate): Flow<Map<Routine, List<Completion>>>

    suspend fun add(change: RoutineAdded)

    /**
     * Gives the task's completions to [decide] and makes the changes it returns.
     * Nothing else changes them in between.
     */
    suspend fun changeTask(
        routineId: String,
        date: LocalDate,
        decide: (List<Completion>) -> List<TaskChange>,
    )
}
