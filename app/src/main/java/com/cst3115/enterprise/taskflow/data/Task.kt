package com.cst3115.enterprise.taskflow.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// @Entity tells Room: "make a table in the database for this class."
// tableName = "tasks" names that table.
@Entity(tableName = "tasks")
data class Task(
    // The unique number for each task. Room fills it in automatically.
    // The default 0 means "not saved yet."
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // The task's name. Required, so it has no default.
    val title: String,

    // Extra details. Empty by default, so it's optional.
    val description: String = "",

    // When the task is due, stored as milliseconds since 1970 (Long).
    // Storing a number makes sorting by date easy.
    val dueDate: Long,

    // LOW, MEDIUM, or HIGH. Defaults to MEDIUM.
    val priority: Priority = Priority.MEDIUM,

    // false = still open, true = done. Drives the Open and Done filters.
    val isCompleted: Boolean = false,

    // When the task was created, also in milliseconds.
    // Set once, automatically, when a new Task object is made.
    val createdAt: Long = System.currentTimeMillis()
)

// The three priority levels. Room stores an enum as text, so no extra converter is needed.
enum class Priority { LOW, MEDIUM, HIGH }