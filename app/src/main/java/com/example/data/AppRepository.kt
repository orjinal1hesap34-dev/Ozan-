package com.example.data

import com.example.data.models.EmergencyContact
import com.example.data.models.CrashLog
import com.example.data.models.RideSession
import com.example.data.models.UserProfile
import kotlinx.coroutines.flow.Flow

class AppRepository(private val database: AppDatabase) {

    val userProfileFlow: Flow<UserProfile?> = database.profileDao().getProfileFlow()
    val emergencyContactsFlow: Flow<List<EmergencyContact>> = database.contactDao().getAllContacts()
    val allRidesFlow: Flow<List<RideSession>> = database.rideDao().getAllRides()
    val lastRideFlow: Flow<RideSession?> = database.rideDao().getLastRideFlow()
    val crashLogsFlow: Flow<List<CrashLog>> = database.crashLogDao().getAllCrashLogs()

    suspend fun getProfile(): UserProfile? = database.profileDao().getProfile()

    suspend fun saveProfile(profile: UserProfile) {
        database.profileDao().insertOrUpdateProfile(profile)
    }

    suspend fun getEmergencyContactsList(): List<EmergencyContact> {
        return database.contactDao().getContactsList()
    }

    suspend fun addEmergencyContact(contact: EmergencyContact): Long {
        return database.contactDao().insertContact(contact)
    }

    suspend fun deleteEmergencyContact(contact: EmergencyContact) {
        database.contactDao().deleteContact(contact)
    }

    suspend fun deleteEmergencyContactById(id: Long) {
        database.contactDao().deleteById(id)
    }

    suspend fun startNewRide(startTimeMillis: Long = System.currentTimeMillis()): Long {
        val ride = RideSession(
            startTimeMillis = startTimeMillis,
            isActive = true
        )
        return database.rideDao().insertRide(ride)
    }

    suspend fun getActiveRide(): RideSession? {
        return database.rideDao().getActiveRide()
    }

    suspend fun updateRide(ride: RideSession) {
        database.rideDao().updateRide(ride)
    }

    suspend fun saveCrashLog(log: CrashLog): Long {
        return database.crashLogDao().insertLog(log)
    }
}
