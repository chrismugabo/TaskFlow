package com.cst3115.enterprise.taskflow

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cst3115.enterprise.taskflow.ui.SettingsViewModel
import com.cst3115.enterprise.taskflow.ui.theme.TaskFlowTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// The settings screen: turn the daily reminder on or off, and choose its time.
// Opened from the gear icon on the task list with an explicit intent.
class SettingsActivity : ComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TaskFlowTheme {
                SettingsScreen(
                    remindersEnabled = viewModel.remindersEnabled,
                    reminderHour = viewModel.reminderHour,
                    reminderMinute = viewModel.reminderMinute,
                    onRemindersEnabledChange = viewModel::onRemindersEnabledChange,
                    onReminderTimeChange = viewModel::onReminderTimeChange,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    remindersEnabled: Boolean,
    reminderHour: Int,
    reminderMinute: Int,
    onRemindersEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Shows the system "Allow notifications?" pop-up. Used when the user turns reminders on.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // Shows the time as "8:00 PM" (or "20:00" if the phone uses the 24-hour clock).
    val is24Hour = DateFormat.is24HourFormat(context)
    val timeText = LocalTime.of(reminderHour, reminderMinute)
        .format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
        ) {
            Text(
                "Reminders",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
            )

            // Row 1: the on/off switch. ListItem is Material's standard settings row.
            ListItem(
                headlineContent = { Text("Daily reminder") },
                supportingContent = { Text("Get a notification about overdue tasks and tasks due within 24 hours") },
                trailingContent = {
                    Switch(
                        checked = remindersEnabled,
                        onCheckedChange = { turnedOn ->
                            onRemindersEnabledChange(turnedOn)
                            // On Android 13+, ask for notification permission when reminders are switched on.
                            // If permission was already given, Android doesn't show the pop-up again.
                            if (turnedOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }
            )

            HorizontalDivider()

            // Row 2: the reminder time. Tapping it opens a clock pop-up.
            // It's greyed out and can't be tapped while reminders are off.
            ListItem(
                headlineContent = { Text("Reminder time") },
                supportingContent = { Text(timeText) },
                modifier = Modifier.clickable(enabled = remindersEnabled) {
                    // Android's built-in time picker, starting at the saved time.
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onReminderTimeChange(hour, minute) }, // Runs when the user taps OK
                        reminderHour,
                        reminderMinute,
                        is24Hour
                    ).show()
                },
                colors = if (remindersEnabled) {
                    ListItemDefaults.colors()
                } else {
                    ListItemDefaults.colors(
                        headlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        supportingColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }
            )
        }
    }
}
