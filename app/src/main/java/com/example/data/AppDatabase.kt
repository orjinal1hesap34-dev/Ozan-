package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.ContactDao
import com.example.data.dao.CrashLogDao
import com.example.data.dao.ProfileDao
import com.example.data.dao.RideDao
import com.example.data.models.EmergencyContact
import com.example.data.models.CrashLog
import com.example.data.models.RideSession
import com.example.data.models.UserProfile

@Database(
    entities = [UserProfile::class, EmergencyContact::class, RideSession::class, CrashLog::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun contactDao(): ContactDao
    abstract fun rideDao(): RideDao
    abstract fun crashLogDao(): CrashLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "motosafe_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
