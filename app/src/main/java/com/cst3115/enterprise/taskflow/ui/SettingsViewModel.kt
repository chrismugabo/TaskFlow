package com.cst3115.enterprise.taskflow.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.cst3115.enterprise.taskflow.data.ReminderWorker
import com.cst3115.enterprise.taskflow.data.SettingsRepository

// Holds the reminder settings and saves every change straight away.
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    // Chris's settings storage. Everything saved here is encrypted on the phone.
    private val settings = SettingsRepository(application)

    // Start with the values that are already saved.
    var remindersEnabled by mutableStateOf(settings.remindersEnabled)
        private set
    var reminderHour by mutableStateOf(settings.reminderHour)
        private set
    var reminderMinute by mutableStateOf(settings.reminderMinute)
        private set

    // Called when the user flips the reminder switch.
    fun onRemindersEnabledChange(enabled: Boolean) {
        remindersEnabled = enabled      // Update the screen
        settings.remindersEnabled = enabled // Save it (encrypted)
        rescheduleReminder()
    }

    // Called when the user picks a new time in the clock pop-up.
    fun onReminderTimeChange(hour: Int, minute: Int) {
        reminderHour = hour
        reminderMinute = minute
        settings.reminderHour = hour
        settings.reminderMinute = minute
        rescheduleReminder()
    }

    // Chris's notes say to call schedule() whenever the switch or the time changes.
    // It replaces the old daily job with one at the new time.
    // If reminders are off, the job still runs but sends nothing, because the worker checks the switch.
    private fun rescheduleReminder() {
        ReminderWorker.schedule(getApplication<Application>())
    }
}
