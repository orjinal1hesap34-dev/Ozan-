package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.EmergencyContact
import com.example.data.models.RideSession
import com.example.data.models.UserProfile
import com.example.service.LiveRideState
import com.example.ui.theme.DarkAnthraciteBackground
import com.example.ui.theme.DarkSurfaceCard
import com.example.ui.theme.DarkSurfaceCardVariant
import com.example.ui.theme.EmergencyRedBright
import com.example.ui.theme.EmergencyRedDark
import com.example.ui.theme.EmergencyRedPrimary
import com.example.ui.theme.SafeGreenBright
import com.example.ui.theme.SafeGreenPrimary
import com.example.ui.theme.TextSecondaryGrey
import com.example.ui.theme.WarningGold

@Composable
fun MainDashboardScreen(
    userProfile: UserProfile?,
    contacts: List<EmergencyContact>,
    lastRide: RideSession?,
    liveRideState: LiveRideState,
    sosBufferActive: Boolean,
    sosBufferRemaining: Int,
    onStartRide: () -> Unit,
    onStopRide: () -> Unit,
    onTriggerSos: () -> Unit,
    onCancelSosBuffer: () -> Unit,
    onTriggerTestCrash: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAnthraciteBackground)
            .padding(16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmergencyRedDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = EmergencyRedBright,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "MotoSafe",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = userProfile?.fullName?.let { "Sürücü: $it" } ?: "Sürücü Güvenliği",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryGrey
                    )
                }
            }

            // Quick status badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (liveRideState.isRideActive) EmergencyRedDark else DarkSurfaceCardVariant)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (liveRideState.isRideActive) " SÜRÜŞ AKTİF" else " GÜVENLİ",
                    color = if (liveRideState.isRideActive) EmergencyRedBright else SafeGreenBright,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("status_card"),
            colors = CardDefaults.cardColors(
                containerColor = if (liveRideState.isRideActive) DarkSurfaceCardVariant else DarkSurfaceCard
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!liveRideState.isRideActive) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(SafeGreenBright)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GÜVENLİ MOD HAZIR",
                            style = MaterialTheme.typography.titleMedium,
                            color = SafeGreenBright,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Kaza algılama ve canlı konum takibini başlatmak için aşağıdaki butona basın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryGrey,
                        fontSize = 13.sp
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DirectionsBike,
                            contentDescription = null,
                            tint = EmergencyRedBright,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SÜRÜŞ AKTİF - KAZA TAKİBİ ÇALIŞIYOR",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmergencyRedBright,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Live Ride Metrics Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricItem(
                            icon = Icons.Default.Timer,
                            label = "Süre",
                            value = formatTime(liveRideState.durationSeconds)
                        )
                        MetricItem(
                            icon = Icons.Default.DirectionsBike,
                            label = "Mesafe",
                            value = "%.1f km".format(liveRideState.distanceKm)
                        )
                        MetricItem(
                            icon = Icons.Default.Speed,
                            label = "Anlık Hız",
                            value = "%.0f km/h".format(liveRideState.currentSpeedKmh)
                        )
                        MetricItem(
                            icon = Icons.Default.Speed,
                            label = "Max Hız",
                            value = "%.0f km/h".format(liveRideState.maxSpeedKmh)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Large Primary Action Button ("SÜRÜŞÜ BAŞLAT" or "SÜRÜŞÜ BİTİR")
        if (!liveRideState.isRideActive) {
            Button(
                onClick = onStartRide,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .testTag("start_ride_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SafeGreenPrimary),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "SÜRÜŞÜ BAŞLAT",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Button(
                onClick = onStopRide,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .testTag("stop_ride_button"),
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceCardVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = null,
                    tint = EmergencyRedBright,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "SÜRÜŞÜ BİTİR",
                    fontSize = 20.sp,
                    color = EmergencyRedBright,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large Red SOS Button with 3s Buffer Cancel
        if (!sosBufferActive) {
            Button(
                onClick = onTriggerSos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .testTag("sos_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmergencyRedPrimary),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "🆘 SOS ACİL DURUM",
                    fontSize = 22.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            // SOS Buffer active (3 seconds count down before alarm)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = EmergencyRedDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🚨 ACİL DURUM BAŞLATILIYOR ($sosBufferRemaining sn)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onCancelSosBuffer,
                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreenBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("cancel_sos_buffer")
                    ) {
                        Text("İPTAL ET", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Emergency Contacts Quick List
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ContactPhone,
                            contentDescription = null,
                            tint = EmergencyRedPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Acil Durum Kişileri (${contacts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToSettings,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRedBright)
                    ) {
                        Text("Yönet", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (contacts.isEmpty()) {
                    Text(
                        text = "⚠️ Henüz acil durum kişisi eklenmedi! Lütfen ayarlardan ekleyin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningGold
                    )
                } else {
                    contacts.forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "👤 ${contact.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = contact.phoneNumber,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryGrey
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Last Ride Summary Card
        lastRide?.let { ride ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = TextSecondaryGrey
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Son Sürüş Bilgisi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondaryGrey
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Süre: ${formatTime(ride.durationSeconds)} | Mesafe: %.1f km".format(ride.distanceKm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Max: %.0f km/h".format(ride.maxSpeedKmh),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryGrey
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Test Crash Simulation Button for Dev/Testing
        OutlinedButton(
            onClick = onTriggerTestCrash,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("test_crash_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningGold),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(imageVector = Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("🧪 TEST KAZASI BİLDİRİMİ SİMÜLE ET", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun MetricItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextSecondaryGrey,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryGrey
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatTime(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
