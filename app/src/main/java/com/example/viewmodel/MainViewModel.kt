package com.example.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.models.CrashLog
import com.example.data.models.EmergencyContact
import com.example.data.models.RideSession
import com.example.data.models.UserProfile
import com.example.service.LiveRideState
import com.example.service.RideService
import com.example.util.EmergencyManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class EmergencyCountdownState(
    val isActive: Boolean = false,
    val totalSeconds: Int = 60,
    val remainingSeconds: Int = 60,
    val triggerSource: String = "CRASH", // "CRASH" or "SOS"
    val crashScore: Int = 0,
    val detailsText: String = "",
    val emergencySent: Boolean = false,
    val lastSmsStatusText: String = ""
)

data class SosBufferState(
    val isBufferActive: Boolean = false,
    val remainingBufferSeconds: Int = 3
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository = AppRepository(AppDatabase.getInstance(application))

    val userProfile: StateFlow<UserProfile?> = repository.userProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val emergencyContacts: StateFlow<List<EmergencyContact>> = repository.emergencyContactsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allRides: StateFlow<List<RideSession>> = repository.allRidesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val lastRide: StateFlow<RideSession?> = repository.lastRideFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val crashLogs: StateFlow<List<CrashLog>> = repository.crashLogsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _liveRideState = MutableStateFlow(LiveRideState())
    val liveRideState: StateFlow<LiveRideState> = _liveRideState.asStateFlow()

    private val _emergencyCountdown = MutableStateFlow(EmergencyCountdownState())
    val emergencyCountdown: StateFlow<EmergencyCountdownState> = _emergencyCountdown.asStateFlow()

    private val _sosBuffer = MutableStateFlow(SosBufferState())
    val sosBuffer: StateFlow<SosBufferState> = _sosBuffer.asStateFlow()

    private var rideService: RideService? = null
    private var isServiceBound = false

    private var countdownJob: Job? = null
    private var sosBufferJob: Job? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as RideService.LocalBinder
            rideService = binder.getService()
            isServiceBound = true

            // Observe live ride state from service
            viewModelScope.launch {
                binder.getService().rideState.collect { state ->
                    _liveRideState.value = state

                    // Trigger emergency countdown if crash detected in service
                    if (state.crashDetectedTrigger && !_emergencyCountdown.value.isActive) {
                        val profile = userProfile.value
                        val duration = profile?.countdownDurationSeconds ?: 60
                        startEmergencyCountdown(
                            source = "CRASH",
                            score = state.crashScoreAtTrigger,
                            details = state.crashDetailsAtTrigger,
                            totalSec = duration
                        )
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            rideService = null
            isServiceBound = false
        }
    }

    init {
        // Bind to service
        bindToRideService()
    }

    private fun bindToRideService() {
        val context = getApplication<Application>()
        val intent = Intent(context, RideService::class.java)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun saveUserProfile(fullName: String, phoneNumber: String) {
        viewModelScope.launch {
            val existing = repository.getProfile()
            val newProfile = UserProfile(
                id = 1,
                fullName = fullName,
                phoneNumber = phoneNumber,
                isOnboardingCompleted = true,
                sensitivityLevel = existing?.sensitivityLevel ?: "NORMAL",
                countdownDurationSeconds = existing?.countdownDurationSeconds ?: 60,
                isDarkTheme = existing?.isDarkTheme ?: true
            )
            repository.saveProfile(newProfile)
        }
    }

    fun addEmergencyContact(name: String, phone: String, relationship: String = "") {
        viewModelScope.launch {
            repository.addEmergencyContact(EmergencyContact(name = name, phoneNumber = phone, relationship = relationship))
        }
    }

    fun deleteEmergencyContact(contact: EmergencyContact) {
        viewModelScope.launch {
            repository.deleteEmergencyContact(contact)
        }
    }

    fun updateSettings(sensitivity: String, countdownSec: Int, isDark: Boolean) {
        viewModelScope.launch {
            val current = repository.getProfile()
            if (current != null) {
                val updated = current.copy(
                    sensitivityLevel = sensitivity,
                    countdownDurationSeconds = countdownSec,
                    isDarkTheme = isDark
                )
                repository.saveProfile(updated)
            }
        }
    }

    fun startRide() {
        val context = getApplication<Application>()
        val intent = Intent(context, RideService::class.java).apply {
            action = RideService.ACTION_START_RIDE
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopRide() {
        val context = getApplication<Application>()
        val intent = Intent(context, RideService::class.java).apply {
            action = RideService.ACTION_STOP_RIDE
        }
        context.startService(intent)
    }

    fun triggerTestCrash() {
        val profile = userProfile.value
        val duration = profile?.countdownDurationSeconds ?: 60
        startEmergencyCountdown(
            source = "TEST KAZASI",
            score = 85,
            details = "G-Force: 4.2G, Gyro: 4.8 rad/s, Hız: 42 km/h (Test Simülasyonu)",
            totalSec = duration
        )
    }

    fun triggerSosWithBuffer() {
        sosBufferJob?.cancel()
        _sosBuffer.value = SosBufferState(isBufferActive = true, remainingBufferSeconds = 3)

        sosBufferJob = viewModelScope.launch {
            var left = 3
            while (left > 0 && isActive) {
                delay(1000)
                left--
                _sosBuffer.value = _sosBuffer.value.copy(remainingBufferSeconds = left)
            }
            if (isActive) {
                _sosBuffer.value = SosBufferState(isBufferActive = false)
                val profile = userProfile.value
                val duration = profile?.countdownDurationSeconds ?: 60
                startEmergencyCountdown(
                    source = "SOS",
                    score = 100,
                    details = "Kullanıcı manuel SOS çağrısı başlattı.",
                    totalSec = duration
                )
            }
        }
    }

    fun cancelSosBuffer() {
        sosBufferJob?.cancel()
        sosBufferJob = null
        _sosBuffer.value = SosBufferState(isBufferActive = false)
    }

    fun startEmergencyCountdown(source: String, score: Int, details: String, totalSec: Int = 60) {
        countdownJob?.cancel()
        _emergencyCountdown.value = EmergencyCountdownState(
            isActive = true,
            totalSeconds = totalSec,
            remainingSeconds = totalSec,
            triggerSource = source,
            crashScore = score,
            detailsText = details,
            emergencySent = false
        )

        val context = getApplication<Application>()
        EmergencyManager.triggerEmergencyVibration(context)

        countdownJob = viewModelScope.launch {
            var rem = totalSec
            while (rem > 0 && isActive) {
                delay(1000)
                rem--
                _emergencyCountdown.value = _emergencyCountdown.value.copy(remainingSeconds = rem)
            }

            if (isActive && rem <= 0) {
                onCountdownFinished()
            }
        }
    }

    fun cancelEmergencyAlarm() {
        countdownJob?.cancel()
        countdownJob = null

        val context = getApplication<Application>()
        EmergencyManager.cancelVibration(context)

        viewModelScope.launch {
            // Log user cancellation in database
            val currentState = _emergencyCountdown.value
            val liveState = _liveRideState.value

            repository.saveCrashLog(
                CrashLog(
                    timestampMillis = System.currentTimeMillis(),
                    latitude = liveState.latitude,
                    longitude = liveState.longitude,
                    crashScore = currentState.crashScore,
                    userCancelled = true,
                    emergencyProcedureTriggered = false,
                    note = "Kullanıcı 60s içinde 'İYİYİM' butonuna basarak iptal etti (${currentState.triggerSource})"
                )
            )
        }

        _emergencyCountdown.value = EmergencyCountdownState(isActive = false)
        rideService?.dismissCrashTrigger()
    }

    private fun onCountdownFinished() {
        val context = getApplication<Application>()
        EmergencyManager.cancelVibration(context)

        val profile = userProfile.value
        val contacts = emergencyContacts.value
        val liveState = _liveRideState.value
        val currentCountdown = _emergencyCountdown.value

        val driverName = profile?.fullName ?: "Motosiklet Sürücüsü"
        val messageText = EmergencyManager.buildEmergencySmsText(
            driverName = driverName,
            latitude = liveState.latitude,
            longitude = liveState.longitude,
            speedKmh = liveState.currentSpeedKmh
        )

        // Execute SMS send
        val (sentCount, statusMsg) = EmergencyManager.sendEmergencySms(context, contacts, messageText)

        viewModelScope.launch {
            // Record in Crash Database
            repository.saveCrashLog(
                CrashLog(
                    timestampMillis = System.currentTimeMillis(),
                    latitude = liveState.latitude,
                    longitude = liveState.longitude,
                    crashScore = currentCountdown.crashScore,
                    userCancelled = false,
                    emergencyProcedureTriggered = true,
                    note = "Acil Durum Prosedürü Başlatıldı. SMS Durumu: $statusMsg"
                )
            )
        }

        _emergencyCountdown.value = currentCountdown.copy(
            remainingSeconds = 0,
            emergencySent = true,
            lastSmsStatusText = statusMsg
        )
    }

    override fun onCleared() {
        super.onCleared()
        if (isServiceBound) {
            try {
                getApplication<Application>().unbindService(serviceConnection)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Unbind service error", e)
            }
        }
    }
}
