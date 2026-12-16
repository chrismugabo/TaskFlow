package com.cst3115.enterprise.taskflow.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cst3115.enterprise.taskflow.data.AppDatabase
import com.cst3115.enterprise.taskflow.data.Priority
import com.cst3115.enterprise.taskflow.data.Task
import com.cst3115.enterprise.taskflow.data.TaskRepository
import kotlinx.coroutines.launch
import java.time.LocalDate

// Holds what the user is typing on the add/edit screen, and saves it.
// The same screen is used for both: if we are given a task id, we are editing; if not, we are adding.
class AddEditTaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository =
        TaskRepository(AppDatabase.getDatabase(application).taskDao())

    // mutableStateOf holds a value that Compose watches. When it changes, the screen redraws.
    // "private set" means only this ViewModel can change the value; the screen can only read it.
    var title by mutableStateOf("")
        private set
    var description by mutableStateOf("")
        private set
    // A new task is due tomorrow by default.
    var dueDate by mutableStateOf(endOfDayMillis(LocalDate.now().plusDays(1)))
        private set
    var priority by mutableStateOf(Priority.MEDIUM)
        private set

    // true when the user tried to save without a title, so we can show a red error message.
    var showTitleError by mutableStateOf(false)
        private set

    // Becomes true after saving, which tells the activity to close the screen.
    var isSaved by mutableStateOf(false)
        private set

    // The task we are editing, or null if we are adding a new one.
    private var existingTask: Task? = null

    // Remembers which id we already loaded, so rotating the phone doesn't reload and erase typing.
    private var loadedId: Long? = null

    // Called by the activity when it was opened with a task id (edit mode).
    fun loadTask(taskId: Long) {
        if (loadedId == taskId) return // Already loaded, nothing to do
        loadedId = taskId
        viewModelScope.launch {
            val task = repository.getTaskById(taskId) ?: return@launch // Task was deleted, stop
            existingTask = task
            // Fill the form with the task's current values.
            title = task.title
            description = task.description
            dueDate = task.dueDate
            priority = task.priority
        }
    }

    // These are called every time the user types or picks something.
    fun onTitleChange(newTitle: String) {
        title = newTitle
        if (newTitle.isNotBlank()) showTitleError = false // Hide the error once they type something
    }

    fun onDescriptionChange(newDescription: String) {
        description = newDescription
    }

    fun onDueDateChange(newDueDate: Long) {
        dueDate = newDueDate
    }

    fun onPriorityChange(newPriority: Priority) {
        priority = newPriority
    }

    // Called when the user taps Save.
    fun save() {
        // A task must have a title. If it's empty, show the error and don't save.
        if (title.isBlank()) {
            showTitleError = true
            return
        }
        // In edit mode, wait until the task has finished loading.
        // Otherwise a very fast tap on Save could create a second copy of the task.
        if (loadedId != null && existingTask == null) return

        viewModelScope.launch {
            val old = existingTask
            if (old == null) {
                // Adding: make a brand new Task. Room gives it an id when it's saved.
                repository.addTask(
                    Task(
                        title = title.trim(),
                        description = description.trim(),
                        dueDate = dueDate,
                        priority = priority
                    )
                )
            } else {
                // Editing: copy the old task with the new values, keeping its id and done status.
                repository.updateTask(
                    old.copy(
                        title = title.trim(),
                        description = description.trim(),
                        dueDate = dueDate,
                        priority = priority
                    )
                )
            }
            isSaved = true
        }
    }
}
