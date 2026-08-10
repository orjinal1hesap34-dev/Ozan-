package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "crash_logs")
data class CrashLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val crashScore: Int,
    val userCancelled: Boolean,
    val emergencyProcedureTriggered: Boolean,
    val note: String = ""
)
