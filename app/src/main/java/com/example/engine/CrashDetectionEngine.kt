package com.example.engine

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.sqrt

/**
 * MotoSafe Multi-Sensor Crash Detection Engine.
 * Evaluates Accelerometer, Gyroscope, GPS Speed, and Post-Impact Immobility
 * to generate a dynamically calculated Crash Score (0..100).
 */
class CrashDetectionEngine(
    private var sensitivityThreshold: Int = 70, // Default threshold = 70
    private val onCrashDetected: (score: Int, details: String) -> Unit
) : SensorEventListener {

    private var currentGForce: Float = 1.0f
    private var currentGyroVal: Float = 0.0f
    private var currentSpeedKmh: Float = 0.0f

    private var maxRecentGForce: Float = 1.0f
    private var maxRecentGyro: Float = 0.0f
    private var preImpactSpeedKmh: Float = 0.0f

    private var lastImpactTimeMs: Long = 0
    private var impactDetectedFlag: Boolean = false
    private var postImpactImmobilityScore: Int = 0

    // Dynamic state exposure
    var currentCrashScore: Int = 0
        private set

    fun updateSensitivity(threshold: Int) {
        this.sensitivityThreshold = threshold
    }

    fun updateGpsSpeed(speedKmh: Float) {
        this.currentSpeedKmh = speedKmh
        if (!impactDetectedFlag && speedKmh > 5f) {
            this.preImpactSpeedKmh = speedKmh
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val accelMag = sqrt((ax * ax + ay * ay + az * az).toDouble()).toFloat()
                // Convert m/s^2 to G-force (1G ~= 9.80665 m/s^2)
                currentGForce = accelMag / 9.80665f

                if (currentGForce > maxRecentGForce) {
                    maxRecentGForce = currentGForce
                }

                checkImpactSpike(currentGForce)
            }

            Sensor.TYPE_GYROSCOPE -> {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]
                currentGyroVal = sqrt((gx * gx + gy * gy + gz * gz).toDouble()).toFloat()

                if (currentGyroVal > maxRecentGyro) {
                    maxRecentGyro = currentGyroVal
                }
            }
        }

        evaluateCrashScore()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun checkImpactSpike(gForce: Float) {
        val now = System.currentTimeMillis()
        if (gForce >= 2.8f && !impactDetectedFlag) {
            impactDetectedFlag = true
            lastImpactTimeMs = now
            Log.d("CrashEngine", "Impact Spike Detected! G-Force: $gForce, Gyro: $currentGyroVal, Speed: $currentSpeedKmh km/h")
        }
    }

    private fun evaluateCrashScore() {
        val now = System.currentTimeMillis()

        val gScore = calculateGForceScore(maxRecentGForce)
        val gyroScore = calculateGyroScore(maxRecentGyro)
        val motionScore = calculateMotionScore(preImpactSpeedKmh, currentSpeedKmh)
        val immobilityScore = calculateImmobilityScore(impactDetectedFlag, now - lastImpactTimeMs, currentGForce, currentGyroVal)

        val totalScore = (gScore + gyroScore + motionScore + immobilityScore).coerceIn(0, 100)
        currentCrashScore = totalScore

        if (totalScore >= sensitivityThreshold) {
            val details = "G-Force: %.1fG, Gyro: %.1f rad/s, Speed: %.1f km/h (Scores: G=$gScore, Gyro=$gyroScore, Motion=$motionScore, Immobility=$immobilityScore)".format(
                maxRecentGForce, maxRecentGyro, preImpactSpeedKmh
            )
            onCrashDetected(totalScore, details)
            resetWindow()
        }

        // Decay peak values every 6 seconds if no crash triggered
        if (impactDetectedFlag && (now - lastImpactTimeMs > 6000)) {
            resetWindow()
        }
    }

    /**
     * Calculates peak G-Force score contribution (0..40 pts)
     */
    fun calculateGForceScore(maxGForce: Float): Int {
        return when {
            maxGForce >= 4.5f -> 40
            maxGForce >= 3.2f -> 30
            maxGForce >= 2.2f -> 15
            else -> 0
        }
    }

    /**
     * Calculates gyroscope rotation rate score contribution (0..25 pts)
     */
    fun calculateGyroScore(maxGyro: Float): Int {
        return when {
            maxGyro >= 4.0f -> 25
            maxGyro >= 2.0f -> 15
            else -> 0
        }
    }

    /**
     * Calculates pre/post impact vehicle speed motion contribution (0..20 pts)
     */
    fun calculateMotionScore(preSpeedKmh: Float, currentSpeedKmh: Float): Int {
        return when {
            preSpeedKmh >= 15f || currentSpeedKmh >= 15f -> 20
            preSpeedKmh >= 5f || currentSpeedKmh >= 5f -> 10
            else -> 0
        }
    }

    /**
     * Calculates post-impact immobility score contribution (0..15 pts)
     */
    fun calculateImmobilityScore(impactFlag: Boolean, timeSinceImpactMs: Long, currentGForce: Float, currentGyro: Float): Int {
        if (!impactFlag) return 0
        if (timeSinceImpactMs in 1500..5000) {
            if (currentGForce < 1.4f && currentGyro < 0.8f) {
                return 15
            }
        }
        return 0
    }

    fun resetWindow() {
        impactDetectedFlag = false
        maxRecentGForce = 1.0f
        maxRecentGyro = 0.0f
        postImpactImmobilityScore = 0
        currentCrashScore = 0
    }
}
