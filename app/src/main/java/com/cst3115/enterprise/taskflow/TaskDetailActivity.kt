package com.cst3115.enterprise.taskflow

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cst3115.enterprise.taskflow.data.Task
import com.cst3115.enterprise.taskflow.ui.EXTRA_TASK_ID
import com.cst3115.enterprise.taskflow.ui.PriorityBadge
import com.cst3115.enterprise.taskflow.ui.TaskDetailViewModel
import com.cst3115.enterprise.taskflow.ui.formatDueDate
import com.cst3115.enterprise.taskflow.ui.isOverdue
import com.cst3115.enterprise.taskflow.ui.theme.TaskFlowTheme

// The details screen for one task. Opened from the task list with the task's id in the intent.
class TaskDetailActivity : ComponentActivity() {

    private val viewModel: TaskDetailViewModel by viewModels()

    // The id of the task to show. Read once from the intent in onCreate.
    private var taskId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        // If no id was sent, there is nothing to show, so close the screen.
        if (taskId == -1L) {
            finish()
            return
        }

        setContent {
            TaskFlowTheme {
                // After a delete, close this screen and go back to the list.
                LaunchedEffect(viewModel.isDeleted) {
                    if (viewModel.isDeleted) finish()
                }

                TaskDetailScreen(
                    task = viewModel.task,
                    onBack = { finish() },
                    onMarkComplete = viewModel::markComplete,
                    onDelete = viewModel::delete,
                    onEdit = {
                        // Explicit intent to the add/edit screen, sending this task's id so it opens in edit mode.
                        val intent = Intent(this, AddEditTaskActivity::class.java)
                        intent.putExtra(EXTRA_TASK_ID, taskId)
                        startActivity(intent)
                    }
                )
            }
        }
    }

    // onResume runs every time this screen comes back into view,
    // including when the user returns from editing. Reloading here shows their changes.
    override fun onResume() {
        super.onResume()
        if (taskId != -1L) viewModel.loadTask(taskId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    task: Task?,
    onBack: () -> Unit,
    onMarkComplete: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    // Whether the "Delete this task?" pop-up is open.
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Task details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Pencil icon opens the edit screen. Only shown once the task has loaded.
                    if (task != null) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit task")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        // While the task is loading, show a spinner in the middle of the screen.
        if (task == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // The task title, large, with its priority badge next to it.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                PriorityBadge(task.priority)
            }

            // Status line: Done, Overdue (in red), or Open.
            val (statusText, statusColor) = when {
                task.isCompleted -> "Done" to MaterialTheme.colorScheme.primary
                task.isOverdue() -> "Overdue" to MaterialTheme.colorScheme.error
                else -> "Open" to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text("Status: $statusText", color = statusColor, style = MaterialTheme.typography.titleMedium)
            Text("Due: ${formatDueDate(task.dueDate)}", style = MaterialTheme.typography.bodyLarge)
            Text("Created: ${formatDueDate(task.createdAt)}", style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider()

            // Description, or a short note if there isn't one.
            Text("Description", style = MaterialTheme.typography.titleSmall)
            Text(
                text = task.description.ifBlank { "No description." },
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(Modifier.height(8.dp))

            // "Mark complete" only appears for tasks that aren't done yet.
            if (!task.isCompleted) {
                Button(onClick = onMarkComplete, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Mark complete")
                }
            }

            // Delete is red so it looks different from the safe actions.
            // It opens a confirmation pop-up first, because deleting can't be undone.
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Delete")
            }
        }
    }

    // The confirmation pop-up for deleting.
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this task?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
