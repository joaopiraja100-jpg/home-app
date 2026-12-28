package app.ourhome.tasks.domain

import kotlin.time.Instant

/** Something a person did to the tasks. Its [id] is the key that makes it count once, however many times it is sent (ADR 0002). */
sealed interface TaskChange {
    val id: String

    /** The routine or completion it changes. */
    val recordId: String
}

data class RoutineAdded(
    override val id: String,
    val routine: Routine,
) : TaskChange {
    override val recordId get() = routine.id
}

data class TaskCompleted(
    override val id: String,
    val completion: Completion,
) : TaskChange {
    override val recordId get() = completion.id
}

data class CompletionUndone(
    override val id: String,
    val completionId: String,
    val undoneAt: Instant,
) : TaskChange {
    override val recordId get() = completionId
}
