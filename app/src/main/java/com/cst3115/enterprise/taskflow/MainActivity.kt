package com.cst3115.enterprise.taskflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cst3115.enterprise.taskflow.data.ReminderWorker
import com.cst3115.enterprise.taskflow.data.Task
import com.cst3115.enterprise.taskflow.ui.EXTRA_TASK_ID
import com.cst3115.enterprise.taskflow.ui.PriorityBadge
import com.cst3115.enterprise.taskflow.ui.TaskFilter
import com.cst3115.enterprise.taskflow.ui.TaskListViewModel
import com.cst3115.enterprise.taskflow.ui.formatDueDate
import com.cst3115.enterprise.taskflow.ui.isOverdue
import com.cst3115.enterprise.taskflow.ui.theme.TaskFlowTheme

// MainActivity is the first screen the user sees: the task list.
// From here, explicit intents open the other three activities (add/edit, details, settings).
class MainActivity : ComponentActivity() {

    // "by viewModels()" creates the ViewModel once and keeps it when the phone rotates.
    private val viewModel: TaskListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Start (or refresh) the daily reminder job when the app opens, as Chris's notes ask.
        ReminderWorker.schedule(this)

        setContent {
            TaskFlowTheme {
                // Ask for notification permission once when the screen first appears (Android 13+ only).
                RequestNotificationPermission()

                // collectAsStateWithLifecycle reads the Flow and redraws the screen when it changes.
                // It also pauses when the app is in the background.
                val tasks by viewModel.tasks.collectAsStateWithLifecycle()
                val filter by viewModel.filter.collectAsStateWithLifecycle()

                TaskListScreen(
                    tasks = tasks,
                    filter = filter,
                    onFilterChange = { viewModel.setFilter(it) },
                    onCheckedChange = { task, checked -> viewModel.setCompleted(task, checked) },
                    // Explicit intents: we name the exact activity class we want to open.
                    onTaskClick = { task ->
                        val intent = Intent(this, TaskDetailActivity::class.java)
                        intent.putExtra(EXTRA_TASK_ID, task.id) // Tell the details screen which task to show
                        startActivity(intent)
                    },
                    onAddClick = {
                        // No task id is passed, so the add/edit screen knows this is a NEW task.
                        startActivity(Intent(this, AddEditTaskActivity::class.java))
                    },
                    onSettingsClick = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                )
            }
        }
    }
}

// On Android 13 and newer, apps must ask before showing notifications.
// This asks once, when the task list first opens. If the user says no, reminders stay silent.
@Composable
fun RequestNotificationPermission() {
    // Older Android versions don't need to ask, so do nothing.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    // The launcher shows the system "Allow notifications?" pop-up.
    // We don't need to do anything with the answer, so the result block is empty.
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // LaunchedEffect(Unit) runs once, when this part of the screen first appears.
    LaunchedEffect(Unit) {
        val alreadyAllowed = ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!alreadyAllowed) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

// The task list screen. It only draws things; all the data and actions come in as parameters.
// This makes the screen easy to understand and easy to preview.
// The OptIn line allows two newer Material features (the top bar and the row animation).
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TaskListScreen(
    tasks: List<Task>,
    filter: TaskFilter,
    onFilterChange: (TaskFilter) -> Unit,
    onCheckedChange: (Task, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    // Scaffold is Material Design's standard page layout: top bar, content, floating button.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TaskFlow") },
                actions = {
                    // The gear icon opens Settings. IconButton is 48dp, the minimum touch size.
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            // The round "+" button in the corner adds a new task.
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = "Add task")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // Keeps content out from under the top bar
        ) {
            // The All / Open / Done filter buttons.
            FilterRow(selected = filter, onSelect = onFilterChange)

            if (tasks.isEmpty()) {
                // A friendly message instead of a blank screen when there's nothing to show.
                EmptyMessage(filter)
            } else {
                // LazyColumn only draws the rows that fit on screen, so long lists stay fast.
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // key = task.id lets Compose track each task, which makes the move animation work.
                    items(tasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onCheckedChange = { checked -> onCheckedChange(task, checked) },
                            onClick = { onTaskClick(task) },
                            // animateItemPlacement slides rows smoothly when the list changes.
                            modifier = Modifier.animateItemPlacement()
                        )
                    }
                }
            }
        }
    }
}

// The row of three filter chips.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterRow(selected: TaskFilter, onSelect: (TaskFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // TaskFilter.values() gives us ALL, OPEN and DONE, so we make one chip for each.
        TaskFilter.values().forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) }
            )
        }
    }
}

// One task shown as a card: checkbox, title, due date and priority.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskCard(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val overdue = task.isOverdue()

    // animateColorAsState fades the card color smoothly when a task is marked done.
    val background by animateColorAsState(
        targetValue = if (task.isCompleted) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "cardColor"
    )

    Card(
        onClick = onClick, // Tapping the card opens the task's details
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = background),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        // Overdue tasks get a red outline, so they stand out without reading the date.
        border = if (overdue) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else null
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The Material checkbox animates its tick when tapped.
            Checkbox(checked = task.isCompleted, onCheckedChange = onCheckedChange)

            // weight(1f) lets the text take all the space the badge doesn't need.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis, // Long titles end with "..."
                    // Done tasks get a line through them.
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    // "Overdue" is written as a word too, not only shown as a red outline.
                    text = if (overdue) "Overdue · was due ${formatDueDate(task.dueDate)}"
                    else "Due ${formatDueDate(task.dueDate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error else Color.Unspecified
                )
            }
            PriorityBadge(task.priority)
        }
    }
}

// The message shown when the current filter has no tasks.
@Composable
fun EmptyMessage(filter: TaskFilter) {
    val message = when (filter) {
        TaskFilter.ALL -> "No tasks yet. Tap + to add one."
        TaskFilter.OPEN -> "Nothing open. Nice work!"
        TaskFilter.DONE -> "No finished tasks yet."
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}
