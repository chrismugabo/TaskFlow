package com.cst3115.enterprise.taskflow.data

import kotlinx.coroutines.flow.Flow

// The repository is the only class the screens (through the ViewModels) talk to for tasks.
// It doesn't do anything clever yet. It passes requests to the DAO.
// Keeping this layer means the screens never need to know about Room.
//
// It takes a TaskDao in its constructor. This is called "dependency injection":
// the repository is given the tools it needs instead of creating them itself.
class TaskRepository(private val taskDao: TaskDao) {

    // Returns every task, sorted by due date. Flow means the list updates
    // automatically whenever a task is added, changed, or deleted.
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    // Returns only the tasks that aren't finished yet.
    fun getOpenTasks(): Flow<List<Task>> = taskDao.getOpenTasks()

    // Returns only the finished tasks.
    fun getDoneTasks(): Flow<List<Task>> = taskDao.getDoneTasks()

    // Finds one task by its id. Returns null if no task has that id.
    // suspend means it runs in the background, so the screen doesn't freeze.
    suspend fun getTaskById(taskId: Long): Task? = taskDao.getTaskById(taskId)

    // Saves a new task and returns the id the database gave it.
    suspend fun addTask(task: Task): Long = taskDao.insertTask(task)

    // Saves changes to an existing task.
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)

    // Removes a task from the database.
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)

    // Marks a task as finished.
    // Tasks are immutable data objects, so we copy the task with isCompleted set to true,
    // then save that copy. copy() makes a new Task with only the named field changed.
    suspend fun markComplete(taskId: Long) {
        val task = taskDao.getTaskById(taskId) ?: return // If the task doesn't exist, stop here.
        taskDao.updateTask(task.copy(isCompleted = true))
    }
}