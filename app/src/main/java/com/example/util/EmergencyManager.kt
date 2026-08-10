package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.SmsManager
import android.util.Log
import com.example.data.models.EmergencyContact
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EmergencyManager {

    fun buildEmergencySmsText(
        driverName: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Double,
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val timeFormat = SimpleDateFormat("HH:mm - dd.MM.yyyy", Locale("tr", "TR"))
        val formattedTime = timeFormat.format(Date(timestampMs))
        val mapsUrl = if (latitude != 0.0 || longitude != 0.0) {
            "https://maps.google.com/?q=%.6f,%.6f".format(Locale.US, latitude, longitude)
        } else {
            "Konum alınamadı"
        }

        return """
            🚨 ACİL DURUM
            MotoSafe olası bir motosiklet kazası algıladı.
            Sürücü belirlenen süre içinde yanıt vermedi.

            Sürücü: $driverName
            Konum: $mapsUrl
            Masa/Saat: $formattedTime
            Son Bilinen Hız: %.1f km/s

            Lütfen sürücüyle acilen iletişime geçin.
        """.trimIndent()
    }

    fun sendEmergencySms(
        context: Context,
        contacts: List<EmergencyContact>,
        messageText: String
    ): Pair<Int, String> {
        if (contacts.isEmpty()) {
            return Pair(0, "Kayıtlı acil durum kişisi bulunamadı.")
        }

        var successCount = 0
        var failureCount = 0

        try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            for (contact in contacts) {
                val cleanPhone = contact.phoneNumber.replace("\\s".toRegex(), "")
                if (cleanPhone.isNotBlank()) {
                    try {
                        val parts = smsManager.divideMessage(messageText)
                        smsManager.sendMultipartTextMessage(cleanPhone, null, parts, null, null)
                        successCount++
                        Log.d("EmergencyManager", "SMS sent to ${contact.name} ($cleanPhone)")
                    } catch (e: Exception) {
                        Log.e("EmergencyManager", "Failed to send SMS to ${contact.name}", e)
                        failureCount++
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("EmergencyManager", "SmsManager initialization error", e)
            return Pair(0, "SMS servisi başlatılamadı: ${e.localizedMessage}")
        }

        return if (successCount > 0) {
            Pair(successCount, "$successCount kişiye acil durum SMS'i başarıyla gönderildi.")
        } else {
            Pair(0, "SMS gönderimi başarısız oldu.")
        }
    }

    fun launchSmsAppWithPreparedMessage(context: Context, phoneNumber: String, messageText: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$phoneNumber")
                putExtra("sms_body", messageText)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("EmergencyManager", "Failed to launch SMS intent", e)
        }
    }

    fun launch112EmergencyCall(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:112")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("EmergencyManager", "Failed to launch 112 dialer", e)
        }
    }

    fun triggerEmergencyVibration(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                val vibrator = vibratorManager.defaultVibrator
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500), 0))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 500, 200, 500), 0)
            }
        } catch (e: Exception) {
            Log.e("EmergencyManager", "Vibration error", e)
        }
    }

    fun cancelVibration(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.cancel()
            }
        } catch (e: Exception) {
            Log.e("EmergencyManager", "Cancel vibration error", e)
        }
    }
}
