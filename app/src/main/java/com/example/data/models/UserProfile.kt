package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val fullName: String,
    val phoneNumber: String,
    val isOnboardingCompleted: Boolean = true,
    val sensitivityLevel: String = "NORMAL", // LOW, NORMAL, HIGH
    val countdownDurationSeconds: Int = 60,
    val isDarkTheme: Boolean = true
)
