package app.ourhome.tasks.screens

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ourhome.tasks.domain.Category
import app.ourhome.tasks.usecases.AddRoutine
import kotlinx.coroutines.launch

class NewRoutineViewModel(
    private val addRoutine: AddRoutine,
) : ViewModel() {
    val name = TextFieldState()
    var category by mutableStateOf(Category.HOME)
    val nameMissing get() = triedToSave && name.text.isBlank()

    private var triedToSave by mutableStateOf(false)
    private var saving = false

    fun save(onSaved: () -> Unit) {
        triedToSave = true
        if (name.text.isBlank() || saving) return
        saving = true
        viewModelScope.launch {
            addRoutine(name.text.trim().toString(), category)
            onSaved()
        }
    }
}
