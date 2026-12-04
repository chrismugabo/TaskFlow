package com.cst3115.enterprise.taskflow.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

// This class saves app settings in encrypted storage.
// Settings are small values (a yes/no switch, a time), not lists of tasks.
// Tasks live in Room; settings live here.
class SettingsRepository(context: Context) {

    // A MasterKey is the secret key that locks and unlocks the saved values.
    // Android keeps it in a secure area of the phone (the Android Keystore).
    private val masterKey: MasterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM) // Strong encryption standard
        .build()

    // The encrypted storage itself. It works like normal SharedPreferences,
    // but everything written to it is encrypted before it is saved.
    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "taskflow_secure_prefs", // The name of the settings file on the phone
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    // Keys are the names we use to save each value.
    // Keeping them in one place avoids typing mistakes.
    private object Keys {
        const val REMINDERS_ENABLED = "reminders_enabled"
        const val REMINDER_HOUR = "reminder_hour"
        const val REMINDER_MINUTE = "reminder_minute"
    }

    // Whether reminder notifications are switched on. Default: on.
    var remindersEnabled: Boolean
        get() = prefs.getBoolean(Keys.REMINDERS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(Keys.REMINDERS_ENABLED, value).apply()

    // The hour (0 to 23) the daily reminder runs. Default: 20 (8 pm).
    var reminderHour: Int
        get() = prefs.getInt(Keys.REMINDER_HOUR, 20)
        set(value) = prefs.edit().putInt(Keys.REMINDER_HOUR, value).apply()

    // The minute (0 to 59) the daily reminder runs. Default: 0.
    var reminderMinute: Int
        get() = prefs.getInt(Keys.REMINDER_MINUTE, 0)
        set(value) = prefs.edit().putInt(Keys.REMINDER_MINUTE, value).apply()
}