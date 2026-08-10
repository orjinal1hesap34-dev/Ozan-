package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.models.RideSession
import com.example.engine.CrashDetectionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class LiveRideState(
    val isRideActive: Boolean = false,
    val rideId: Long = 0,
    val durationSeconds: Long = 0,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val crashScore: Int = 0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val crashDetectedTrigger: Boolean = false,
    val crashScoreAtTrigger: Int = 0,
    val crashDetailsAtTrigger: String = ""
)

class RideService : Service(), LocationListener {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())

    private lateinit var repository: AppRepository
    private lateinit var sensorManager: SensorManager
    private lateinit var locationManager: LocationManager
    private var crashEngine: CrashDetectionEngine? = null

    private var currentRideId: Long = 0
    private var startTimeMs: Long = 0
    private var lastLocation: Location? = null
    private var totalDistanceMeters: Double = 0.0
    private var maxSpeedKmh: Double = 0.0
    private var totalSpeedSamplesSum: Double = 0.0
    private var speedSamplesCount: Long = 0

    private var timerJob: Job? = null

    private val _rideState = MutableStateFlow(LiveRideState())
    val rideState: StateFlow<LiveRideState> = _rideState.asStateFlow()

    inner class LocalBinder : Binder() {
        fun getService(): RideService = this@RideService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(applicationContext)
        repository = AppRepository(db)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        createNotificationChannel()

        // Load profile sensitivity setting
        serviceScope.launch {
            val profile = repository.getProfile()
            val threshold = when (profile?.sensitivityLevel) {
                "HIGH" -> 60
                "LOW" -> 80
                else -> 70
            }
            initCrashEngine(threshold)
        }
    }

    private fun initCrashEngine(threshold: Int) {
        crashEngine = CrashDetectionEngine(
            sensitivityThreshold = threshold,
            onCrashDetected = { score, details ->
                Log.w("RideService", "🚨 CRASH DETECTED! Score: $score ($details)")
                _rideState.value = _rideState.value.copy(
                    crashDetectedTrigger = true,
                    crashScoreAtTrigger = score,
                    crashDetailsAtTrigger = details
                )
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RIDE -> startRideTracking()
            ACTION_STOP_RIDE -> stopRideTracking()
            ACTION_TRIGGER_TEST_CRASH -> triggerTestCrash()
            ACTION_DISMISS_CRASH_TRIGGER -> dismissCrashTrigger()
        }
        return START_STICKY
    }

    fun startRideTracking() {
        if (_rideState.value.isRideActive) return

        startTimeMs = System.currentTimeMillis()
        totalDistanceMeters = 0.0
        maxSpeedKmh = 0.0
        totalSpeedSamplesSum = 0.0
        speedSamplesCount = 0
        lastLocation = null

        startForeground(NOTIFICATION_ID, buildNotification("🏍️ MotoSafe Güvenlik Sistemi Aktif"))

        // Create ride entry in DB
        serviceScope.launch {
            currentRideId = repository.startNewRide(startTimeMs)
            _rideState.value = LiveRideState(
                isRideActive = true,
                rideId = currentRideId,
                durationSeconds = 0
            )
        }

        // Register sensors
        crashEngine?.let { engine ->
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensorManager.registerListener(engine, it, SensorManager.SENSOR_DELAY_GAME)
            }
            sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                sensorManager.registerListener(engine, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }

        // Register Location
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    2.0f,
                    this
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    5.0f,
                    this
                )
            }
        } catch (e: SecurityException) {
            Log.e("RideService", "Location permission missing", e)
        }

        // Start timer job
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000)
                val elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000
                val currentScore = crashEngine?.currentCrashScore ?: 0

                val avgSpeed = if (speedSamplesCount > 0) totalSpeedSamplesSum / speedSamplesCount else 0.0

                _rideState.value = _rideState.value.copy(
                    durationSeconds = elapsedSec,
                    avgSpeedKmh = avgSpeed,
                    maxSpeedKmh = maxSpeedKmh,
                    distanceKm = totalDistanceMeters / 1000.0,
                    crashScore = currentScore
                )

                // Update notification text with live metrics
                val notificationText = "Süre: ${formatTime(elapsedSec)} | Mesafe: %.1f km".format(totalDistanceMeters / 1000.0)
                updateNotification(notificationText)
            }
        }
    }

    fun stopRideTracking() {
        if (!_rideState.value.isRideActive) return

        timerJob?.cancel()
        timerJob = null

        // Unregister sensors & location
        crashEngine?.let { sensorManager.unregisterListener(it) }
        try {
            locationManager.removeUpdates(this)
        } catch (e: Exception) {
            Log.e("RideService", "Error unregistering location", e)
        }

        val endTimeMs = System.currentTimeMillis()
        val finalState = _rideState.value
        val finalDurationSec = (endTimeMs - startTimeMs) / 1000

        // Save session to DB
        serviceScope.launch {
            if (currentRideId != 0L) {
                val rideSession = RideSession(
                    id = currentRideId,
                    startTimeMillis = startTimeMs,
                    endTimeMillis = endTimeMs,
                    durationSeconds = finalDurationSec,
                    distanceKm = finalState.distanceKm,
                    avgSpeedKmh = finalState.avgSpeedKmh,
                    maxSpeedKmh = finalState.maxSpeedKmh,
                    isActive = false
                )
                repository.updateRide(rideSession)
            }
        }

        _rideState.value = LiveRideState(isRideActive = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    fun triggerTestCrash() {
        Log.d("RideService", "Test Crash Triggered")
        _rideState.value = _rideState.value.copy(
            crashDetectedTrigger = true,
            crashScoreAtTrigger = 85,
            crashDetailsAtTrigger = "TEST KAZASI - Simülasyon Modu"
        )
    }

    fun dismissCrashTrigger() {
        _rideState.value = _rideState.value.copy(
            crashDetectedTrigger = false,
            crashScoreAtTrigger = 0,
            crashDetailsAtTrigger = ""
        )
        crashEngine?.resetWindow()
    }

    override fun onLocationChanged(location: Location) {
        val speedKmh = (location.speed * 3.6).toDouble() // m/s -> km/h
        crashEngine?.updateGpsSpeed(speedKmh.toFloat())

        if (speedKmh > maxSpeedKmh) {
            maxSpeedKmh = speedKmh
        }

        if (speedKmh > 1.0) {
            totalSpeedSamplesSum += speedKmh
            speedSamplesCount++
        }

        lastLocation?.let { prev ->
            val dist = prev.distanceTo(location)
            if (dist > 1.0) { // filter noise
                totalDistanceMeters += dist
            }
        }
        lastLocation = location

        _rideState.value = _rideState.value.copy(
            latitude = location.latitude,
            longitude = location.longitude,
            currentSpeedKmh = speedKmh,
            maxSpeedKmh = maxSpeedKmh,
            distanceKm = totalDistanceMeters / 1000.0
        )
    }

    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MotoSafe Sürüş Güvenlik Servisi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Aktif sürüş esnasında kaza ve konum takibi bildirimi"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🏍️ MotoSafe Güvenlik Sistemi Aktif")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    private fun formatTime(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return "%02d:%02d".format(mins, secs)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRideTracking()
    }

    companion object {
        const val CHANNEL_ID = "motosafe_ride_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START_RIDE = "com.example.motosafe.START_RIDE"
        const val ACTION_STOP_RIDE = "com.example.motosafe.STOP_RIDE"
        const val ACTION_TRIGGER_TEST_CRASH = "com.example.motosafe.TRIGGER_TEST_CRASH"
        const val ACTION_DISMISS_CRASH_TRIGGER = "com.example.motosafe.DISMISS_CRASH_TRIGGER"
    }
}
