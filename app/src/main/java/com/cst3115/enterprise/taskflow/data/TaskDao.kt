package com.cst3115.enterprise.taskflow.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// @Dao marks this interface as the list of database actions for Task.
@Dao
interface TaskDao {

    // Get every task, earliest due date first.
    // Flow means the list updates by itself whenever the tasks change.
    @Query("SELECT * FROM tasks ORDER BY dueDate ASC")
    fun getAllTasks(): Flow<List<Task>>

    // Get only tasks that are not done yet (isCompleted = 0 means false).
    @Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY dueDate ASC")
    fun getOpenTasks(): Flow<List<Task>>

    // Get only finished tasks (isCompleted = 1 means true).
    @Query("SELECT * FROM tasks WHERE isCompleted = 1 ORDER BY dueDate ASC")
    fun getDoneTasks(): Flow<List<Task>>

    // Get one task by its id. Returns null if no task has that id.
    // :taskId connects this text to the function parameter below.
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): Task?

    // "suspend" means this runs in the background, so the screen doesn't freeze.
    // Adds a new task and returns its new id.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    // Saves changes to a task that already exists.
    @Update
    suspend fun updateTask(task: Task)

    // Removes a task from the database.
    @Delete
    suspend fun deleteTask(task: Task)
}