package com.cst3115.enterprise.taskflow.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

// A worker is a job that WorkManager runs in the background, even if the app is closed.
// CoroutineWorker lets us use suspend functions (like reading the database) inside it.
class ReminderWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    // doWork() is the code that runs each time the job fires.
    override suspend fun doWork(): Result {
        // If the user has switched reminders off, do nothing.
        val settings = SettingsRepository(applicationContext)
        if (!settings.remindersEnabled) return Result.success()

        // Read the open tasks. first() takes the current list once, instead of listening for changes.
        val repository = TaskRepository(AppDatabase.getDatabase(applicationContext).taskDao())
        val openTasks = repository.getOpenTasks().first()

        val now = System.currentTimeMillis()
        val soon = now + TimeUnit.HOURS.toMillis(24)

        // count { } counts the tasks that match the condition inside the braces.
        val overdue = openTasks.count { it.dueDate < now }
        val dueSoon = openTasks.count { it.dueDate in now..soon }

        // Nothing to report, so no notification.
        if (overdue == 0 && dueSoon == 0) return Result.success()

        showNotification("$overdue overdue, $dueSoon due in the next 24 hours")
        return Result.success()
    }

    // Shows the notification on the phone.
    @SuppressLint("MissingPermission") // We check the permission ourselves below.
    private fun showNotification(message: String) {
        // On Android 13 and newer, stop here if the user hasn't allowed notifications.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        createChannel()

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // A built-in icon, so we don't need our own image
            .setContentTitle("TaskFlow reminder")
            .setContentText(message)
            .setAutoCancel(true) // The notification disappears when tapped
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    // Android 8.0 and newer require every notification to belong to a channel.
    // A channel is a category the user can control in phone settings.
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    // The companion object holds values and functions that belong to the class itself.
    companion object {
        const val CHANNEL_ID = "taskflow_reminders"
        const val NOTIFICATION_ID = 1
        const val WORK_NAME = "taskflow_daily_reminder"

        // Schedules the daily job at the reminder time saved in settings.
        // Bethel's settings screen calls this again whenever the time changes.
        fun schedule(context: Context) {
            val settings = SettingsRepository(context)
            val now = Calendar.getInstance()

            // Work out the next time the reminder should run.
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, settings.reminderHour)
                set(Calendar.MINUTE, settings.reminderMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                // If that time has already passed today, use tomorrow.
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val initialDelay = target.timeInMillis - now.timeInMillis

            // A periodic request repeats every 1 day, starting after initialDelay.
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .build()

            // "Unique" means only one copy of this job exists.
            // UPDATE replaces the old schedule, so a changed time takes effect.
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}