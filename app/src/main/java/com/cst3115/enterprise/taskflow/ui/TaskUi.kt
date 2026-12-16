package com.cst3115.enterprise.taskflow.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cst3115.enterprise.taskflow.data.Priority
import com.cst3115.enterprise.taskflow.data.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// This file holds small helpers that more than one screen uses,
// so we write them once instead of copying them into every screen.

// The key we use to pass a task's id from one activity to another inside an Intent.
// Every activity uses this same name, so they always agree.
const val EXTRA_TASK_ID = "extra_task_id"

// Turns a due date (milliseconds) into text like "Dec 16, 2026".
private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun formatDueDate(millis: Long): String {
    // ZoneId.systemDefault() is the phone's own time zone.
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return dateFormatter.format(date)
}

// A task is overdue if it is not done and its due date has already passed.
fun Task.isOverdue(): Boolean = !isCompleted && dueDate < System.currentTimeMillis()

// We save a due date as the END of the chosen day (11:59 pm),
// so a task due today only counts as overdue after today is over.
fun endOfDayMillis(date: LocalDate): Long =
    date.atTime(23, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

// The Material date picker works in UTC (world time). These two functions
// convert between the picker's value and our saved due date.
fun pickerMillisToDueDate(pickerMillis: Long): Long {
    val date = Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return endOfDayMillis(date)
}

fun dueDateToPickerMillis(dueDate: Long): Long {
    val date = Instant.ofEpochMilli(dueDate).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

// Each priority gets its own color. Red for high, orange for medium, green for low.
fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.HIGH -> Color(0xFFC62828)
    Priority.MEDIUM -> Color(0xFFEF6C00)
    Priority.LOW -> Color(0xFF2E7D32)
}

// Turns HIGH into "High", so it reads nicely on screen.
fun priorityLabel(priority: Priority): String =
    priority.name.lowercase().replaceFirstChar { it.uppercase() }

// A small colored badge that shows the priority as BOTH a color and a word.
// Using text as well as color means people who can't tell colors apart can still read it.
@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    Surface(
        color = priorityColor(priority),
        shape = RoundedCornerShape(50), // Fully rounded ends, like a pill
        modifier = modifier
    ) {
        Text(
            text = priorityLabel(priority),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
