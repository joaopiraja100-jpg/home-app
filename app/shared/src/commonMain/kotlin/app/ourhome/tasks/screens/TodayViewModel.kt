package app.ourhome.tasks.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ourhome.tasks.Task
import app.ourhome.tasks.TaskRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** [tasks] is null until they are read from the phone. */
data class TodayState(
    val date: LocalDate,
    val tasks: List<Task>?,
) {
    val left: Int? get() = tasks?.count { it.completedAt == null }
}

class TodayViewModel(
    private val repository: TaskRepository,
) : ViewModel() {
    private val date = MutableStateFlow(repository.today())

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<TodayState> =
        date
            .flatMapLatest { day -> repository.tasksOn(day).map { TodayState(day, it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), TodayState(date.value, tasks = null))

    /** The app may have been open since yesterday. */
    fun refreshDate() {
        date.value = repository.today()
    }

    fun toggle(task: Task) {
        viewModelScope.launch {
            if (task.completedAt == null) repository.complete(task) else repository.undoCompletion(task)
        }
    }
}
