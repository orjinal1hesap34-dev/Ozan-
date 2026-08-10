package com.example

import com.example.engine.CrashDetectionEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class CrashDetectionEngineTest {

    private val engine = CrashDetectionEngine(
        sensitivityThreshold = 70,
        onCrashDetected = { _, _ -> }
    )

    @Test
    fun testGForceScoreCalculation() {
        assertEquals(40, engine.calculateGForceScore(5.0f))
        assertEquals(30, engine.calculateGForceScore(3.5f))
        assertEquals(15, engine.calculateGForceScore(2.5f))
        assertEquals(0, engine.calculateGForceScore(1.2f))
    }

    @Test
    fun testGyroScoreCalculation() {
        assertEquals(25, engine.calculateGyroScore(4.5f))
        assertEquals(15, engine.calculateGyroScore(2.5f))
        assertEquals(0, engine.calculateGyroScore(0.5f))
    }

    @Test
    fun testMotionScoreCalculation() {
        assertEquals(20, engine.calculateMotionScore(30f, 0f))
        assertEquals(10, engine.calculateMotionScore(8f, 0f))
        assertEquals(0, engine.calculateMotionScore(2f, 0f))
    }

    @Test
    fun testImmobilityScoreCalculation() {
        // Active impact, within 1.5s - 5s window, low G-force and low rotation => 15 pts
        val score = engine.calculateImmobilityScore(
            impactFlag = true,
            timeSinceImpactMs = 2500,
            currentGForce = 1.0f,
            currentGyro = 0.2f
        )
        assertEquals(15, score)

        // Outside time window => 0 pts
        val expiredScore = engine.calculateImmobilityScore(
            impactFlag = true,
            timeSinceImpactMs = 10000,
            currentGForce = 1.0f,
            currentGyro = 0.2f
        )
        assertEquals(0, expiredScore)
    }
}
