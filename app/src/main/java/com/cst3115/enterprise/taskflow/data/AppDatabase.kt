package com.cst3115.enterprise.taskflow.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// @Database lists every table (entities) in the database.
// version = 1 is the first version. If you change Task's fields later, you raise this number.
// exportSchema = false skips writing schema files, which we don't need for this project.
@Database(entities = [Task::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    // Gives the rest of the app access to the task actions.
    abstract fun taskDao(): TaskDao

    // A companion object holds code that belongs to the class itself, not to one object.
    companion object {

        // @Volatile means every thread sees the latest value of INSTANCE.
        // It starts as null, meaning the database hasn't been created yet.
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Returns the one shared database. Creates it the first time it's called.
        // This is called a singleton: the whole app uses the same database object.
        fun getDatabase(context: Context): AppDatabase {
            // If it already exists, return it. Otherwise, create it.
            return INSTANCE ?: synchronized(this) {
                // synchronized makes sure only one thread creates the database at a time.
                val instance = Room.databaseBuilder(
                    // applicationContext lives as long as the whole app, which avoids leaks.
                    context.applicationContext,
                    AppDatabase::class.java,
                    // The name of the database file on the phone.
                    "taskflow_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}