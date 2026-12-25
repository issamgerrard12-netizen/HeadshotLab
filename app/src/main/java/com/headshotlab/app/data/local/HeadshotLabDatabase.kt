package com.headshotlab.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrainingSessionEntity::class,
        SensitivityProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HeadshotLabDatabase : RoomDatabase() {
    abstract fun trainingSessionDao(): TrainingSessionDao
    abstract fun sensitivityProfileDao(): SensitivityProfileDao

    companion object {
        @Volatile
        private var INSTANCE: HeadshotLabDatabase? = null

        fun getInstance(context: Context): HeadshotLabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HeadshotLabDatabase::class.java,
                    "headshot_lab.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
