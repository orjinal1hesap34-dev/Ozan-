package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.models.CrashLog
import kotlinx.coroutines.flow.Flow

@Dao
interface CrashLogDao {
    @Query("SELECT * FROM crash_logs ORDER BY timestampMillis DESC")
    fun getAllCrashLogs(): Flow<List<CrashLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CrashLog): Long
}
