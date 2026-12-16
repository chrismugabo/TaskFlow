package com.cst3115.enterprise.taskflow.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cst3115.enterprise.taskflow.data.AppDatabase
import com.cst3115.enterprise.taskflow.data.Task
import com.cst3115.enterprise.taskflow.data.TaskRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// The three filter buttons at the top of the task list.
enum class TaskFilter { ALL, OPEN, DONE }

// A ViewModel holds the data for one screen and survives screen rotation.
// AndroidViewModel gives us the "application", which we need to open the database.
class TaskListViewModel(application: Application) : AndroidViewModel(application) {

    // Chris's repository. All task data goes through it, never straight to the database.
    private val repository =
        TaskRepository(AppDatabase.getDatabase(application).taskDao())

    // Which filter is selected. Open tasks are shown first, because that's what people need most.
    // "private val _filter" can be changed here; "val filter" is read-only for the screen.
    private val _filter = MutableStateFlow(TaskFilter.OPEN)
    val filter: StateFlow<TaskFilter> = _filter.asStateFlow()

    // The list of tasks the screen shows.
    // flatMapLatest means: every time the filter changes, switch to the matching list from the repository.
    // Because these are Flows, the list also updates by itself when a task is added, edited or deleted.
    @OptIn(ExperimentalCoroutinesApi::class)
    val tasks: StateFlow<List<Task>> = _filter
        .flatMapLatest { filter ->
            when (filter) {
                TaskFilter.ALL -> repository.getAllTasks()
                TaskFilter.OPEN -> repository.getOpenTasks()
                TaskFilter.DONE -> repository.getDoneTasks()
            }
        }
        // stateIn turns the Flow into a StateFlow the screen can read.
        // It stops listening 5 seconds after the screen is hidden, to save battery.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Called when the user taps a filter button.
    fun setFilter(newFilter: TaskFilter) {
        _filter.value = newFilter
    }

    // Called when the user taps a task's checkbox.
    // Checking it marks the task done; unchecking it opens the task again.
    // viewModelScope.launch runs the database work in the background, so the screen doesn't freeze.
    fun setCompleted(task: Task, completed: Boolean) {
        viewModelScope.launch {
            if (completed) {
                repository.markComplete(task.id)
            } else {
                repository.updateTask(task.copy(isCompleted = false))
            }
        }
    }
}
