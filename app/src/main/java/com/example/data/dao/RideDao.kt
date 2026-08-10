package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.models.RideSession
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDao {
    @Query("SELECT * FROM ride_sessions ORDER BY startTimeMillis DESC")
    fun getAllRides(): Flow<List<RideSession>>

    @Query("SELECT * FROM ride_sessions WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveRide(): RideSession?

    @Query("SELECT * FROM ride_sessions ORDER BY startTimeMillis DESC LIMIT 1")
    fun getLastRideFlow(): Flow<RideSession?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRide(ride: RideSession): Long

    @Update
    suspend fun updateRide(ride: RideSession)
}
