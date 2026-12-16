package com.cst3115.enterprise.taskflow.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cst3115.enterprise.taskflow.data.AppDatabase
import com.cst3115.enterprise.taskflow.data.Task
import com.cst3115.enterprise.taskflow.data.TaskRepository
import kotlinx.coroutines.launch

// Holds the one task shown on the details screen, and the actions for it.
class TaskDetailViewModel(application: Application) : AndroidViewModel(application) {

    private val repository =
        TaskRepository(AppDatabase.getDatabase(application).taskDao())

    // The task being shown. It starts as null while it loads from the database.
    var task by mutableStateOf<Task?>(null)
        private set

    // Becomes true after the task is deleted, which tells the activity to close the screen.
    var isDeleted by mutableStateOf(false)
        private set

    // Loads (or reloads) the task. The activity calls this every time the screen comes back
    // into view, so changes made on the edit screen show up here.
    fun loadTask(taskId: Long) {
        viewModelScope.launch {
            task = repository.getTaskById(taskId)
        }
    }

    // "Mark complete" button: uses Chris's markComplete, then reloads to show the new status.
    fun markComplete() {
        val current = task ?: return // Nothing loaded yet, so nothing to do
        viewModelScope.launch {
            repository.markComplete(current.id)
            task = repository.getTaskById(current.id)
        }
    }

    // "Delete" button (after the user confirms): removes the task, then closes the screen.
    fun delete() {
        val current = task ?: return
        viewModelScope.launch {
            repository.deleteTask(current)
            isDeleted = true
        }
    }
}
