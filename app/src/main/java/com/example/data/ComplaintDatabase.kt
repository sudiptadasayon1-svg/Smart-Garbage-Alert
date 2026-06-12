package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Complaint::class, User::class], version = 1, exportSchema = false)
abstract class ComplaintDatabase : RoomDatabase() {
    abstract fun complaintDao(): ComplaintDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: ComplaintDatabase? = null

        fun getDatabase(context: Context): ComplaintDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ComplaintDatabase::class.java,
                    "garbage_alert_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
