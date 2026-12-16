package com.cst3115.enterprise.taskflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cst3115.enterprise.taskflow.data.Priority
import com.cst3115.enterprise.taskflow.ui.AddEditTaskViewModel
import com.cst3115.enterprise.taskflow.ui.EXTRA_TASK_ID
import com.cst3115.enterprise.taskflow.ui.dueDateToPickerMillis
import com.cst3115.enterprise.taskflow.ui.formatDueDate
import com.cst3115.enterprise.taskflow.ui.pickerMillisToDueDate
import com.cst3115.enterprise.taskflow.ui.priorityLabel
import com.cst3115.enterprise.taskflow.ui.theme.TaskFlowTheme

// The screen for adding a new task or editing an existing one.
// It is opened from the task list (add) or from the task details (edit) with an explicit intent.
class AddEditTaskActivity : ComponentActivity() {

    private val viewModel: AddEditTaskViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Read the task id from the intent. -1 means "no id was sent", so we're adding a new task.
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val isEditing = taskId != -1L
        if (isEditing) {
            viewModel.loadTask(taskId) // Fill the form with the task we're editing
        }

        setContent {
            TaskFlowTheme {
                // When the ViewModel says the task is saved, close this screen.
                // finish() returns to the previous screen, which updates by itself through Flow.
                LaunchedEffect(viewModel.isSaved) {
                    if (viewModel.isSaved) finish()
                }

                AddEditTaskScreen(
                    isEditing = isEditing,
                    title = viewModel.title,
                    description = viewModel.description,
                    dueDate = viewModel.dueDate,
                    priority = viewModel.priority,
                    showTitleError = viewModel.showTitleError,
                    onTitleChange = viewModel::onTitleChange,
                    onDescriptionChange = viewModel::onDescriptionChange,
                    onDueDateChange = viewModel::onDueDateChange,
                    onPriorityChange = viewModel::onPriorityChange,
                    onSave = viewModel::save,
                    onCancel = { finish() } // Cancel closes the screen without saving
                )
            }
        }
    }
}

// The form itself: title, description, due date, priority, and Save / Cancel.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskScreen(
    isEditing: Boolean,
    title: String,
    description: String,
    dueDate: Long,
    priority: Priority,
    showTitleError: Boolean,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDueDateChange: (Long) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    // Whether the calendar pop-up is open. remember keeps the value while the screen redraws.
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit task" else "New task") },
                navigationIcon = {
                    // The back arrow in the top-left corner works like Cancel.
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding() // Moves the form up when the keyboard opens
                .verticalScroll(rememberScrollState()) // Lets the form scroll on small phones
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title box. If the user tries to save with no title, it turns red with a message.
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("Title") },
                singleLine = true,
                isError = showTitleError,
                supportingText = { if (showTitleError) Text("Please enter a title") },
                modifier = Modifier.fillMaxWidth()
            )

            // Description box. minLines = 3 makes it taller, since descriptions can be longer.
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                label = { Text("Description (optional)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Due date. Tapping the button opens a calendar.
            Text("Due date", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { showDatePicker = true }) {
                Icon(Icons.Filled.DateRange, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(formatDueDate(dueDate))
            }

            // Priority. One chip per level; the selected one is highlighted.
            Text("Priority", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.values().forEach { level ->
                    FilterChip(
                        selected = level == priority,
                        onClick = { onPriorityChange(level) },
                        label = { Text(priorityLabel(level)) }
                    )
                }
            }

            // Cancel and Save buttons, side by side, each taking half the width.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Text("Save")
                }
            }
        }
    }

    // The calendar pop-up, only shown while showDatePicker is true.
    if (showDatePicker) {
        // The picker starts on the task's current due date.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateToPickerMillis(dueDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false }, // Tapping outside closes it
            confirmButton = {
                TextButton(onClick = {
                    // Save the chosen day (if one was picked), then close the pop-up.
                    pickerState.selectedDateMillis?.let { onDueDateChange(pickerMillisToDueDate(it)) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
