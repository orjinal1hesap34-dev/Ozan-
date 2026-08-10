package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CrashHistoryScreen
import com.example.ui.screens.EmergencyCountdownOverlay
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RideHistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DarkAnthraciteBackground
import com.example.ui.theme.DarkSurfaceCard
import com.example.ui.theme.EmergencyRedBright
import com.example.ui.theme.EmergencyRedPrimary
import com.example.ui.theme.MotoSafeTheme
import com.example.viewmodel.MainViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Ana Ekran", Icons.Default.Shield)
    object Rides : Screen("rides", "Sürüşlerim", Icons.Default.DirectionsBike)
    object Crashes : Screen("crashes", "Kaza Geçmişi", Icons.Default.Warning)
    object Settings : Screen("settings", "Ayarlar", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: MainViewModel = viewModel()
            val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
            val contacts by viewModel.emergencyContacts.collectAsStateWithLifecycle()
            val allRides by viewModel.allRides.collectAsStateWithLifecycle()
            val lastRide by viewModel.lastRide.collectAsStateWithLifecycle()
            val crashLogs by viewModel.crashLogs.collectAsStateWithLifecycle()
            val liveRideState by viewModel.liveRideState.collectAsStateWithLifecycle()
            val emergencyCountdown by viewModel.emergencyCountdown.collectAsStateWithLifecycle()
            val sosBuffer by viewModel.sosBuffer.collectAsStateWithLifecycle()

            val context = LocalContext.current

            // Request necessary permissions on start
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { }

            LaunchedEffect(Unit) {
                val permsNeeded = mutableListOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.CALL_PHONE
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permsNeeded.add(Manifest.permission.POST_NOTIFICATIONS)
                }

                val hasAll = permsNeeded.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }

                if (!hasAll) {
                    permissionLauncher.launch(permsNeeded.toTypedArray())
                }
            }

            MotoSafeTheme(darkTheme = userProfile?.isDarkTheme ?: true) {
                if (userProfile == null || !userProfile!!.isOnboardingCompleted) {
                    OnboardingScreen(
                        onSaveProfile = { driverName, driverPhone, contactName, contactPhone ->
                            viewModel.saveUserProfile(driverName, driverPhone)
                            viewModel.addEmergencyContact(contactName, contactPhone, "Birincil Acil Durum")
                        }
                    )
                } else {
                    var selectedTab by remember { mutableIntStateOf(0) }
                    val screens = listOf(Screen.Dashboard, Screen.Rides, Screen.Crashes, Screen.Settings)

                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            containerColor = DarkAnthraciteBackground,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = DarkSurfaceCard,
                                    modifier = Modifier.testTag("main_navigation_bar")
                                ) {
                                    screens.forEachIndexed { index, screen ->
                                        NavigationBarItem(
                                            selected = selectedTab == index,
                                            onClick = { selectedTab = index },
                                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                                            label = { Text(screen.title, fontSize = 11.sp) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = EmergencyRedBright,
                                                selectedTextColor = EmergencyRedBright,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (selectedTab) {
                                    0 -> MainDashboardScreen(
                                        userProfile = userProfile,
                                        contacts = contacts,
                                        lastRide = lastRide,
                                        liveRideState = liveRideState,
                                        sosBufferActive = sosBuffer.isBufferActive,
                                        sosBufferRemaining = sosBuffer.remainingBufferSeconds,
                                        onStartRide = { viewModel.startRide() },
                                        onStopRide = { viewModel.stopRide() },
                                        onTriggerSos = { viewModel.triggerSosWithBuffer() },
                                        onCancelSosBuffer = { viewModel.cancelSosBuffer() },
                                        onTriggerTestCrash = { viewModel.triggerTestCrash() },
                                        onNavigateToSettings = { selectedTab = 3 }
                                    )
                                    1 -> RideHistoryScreen(rides = allRides)
                                    2 -> CrashHistoryScreen(crashLogs = crashLogs)
                                    3 -> SettingsScreen(
                                        userProfile = userProfile,
                                        contacts = contacts,
                                        onSaveProfile = { name, phone -> viewModel.saveUserProfile(name, phone) },
                                        onAddContact = { name, phone, rel -> viewModel.addEmergencyContact(name, phone, rel) },
                                        onDeleteContact = { contact -> viewModel.deleteEmergencyContact(contact) },
                                        onUpdateSettings = { sens, sec, isDark -> viewModel.updateSettings(sens, sec, isDark) }
                                    )
                                }
                            }
                        }

                        // Fullscreen Emergency Overlay if active
                        if (emergencyCountdown.isActive) {
                            EmergencyCountdownOverlay(
                                state = emergencyCountdown,
                                onCancel = { viewModel.cancelEmergencyAlarm() },
                                onCloseOverlay = { viewModel.cancelEmergencyAlarm() }
                            )
                        }
                    }
                }
            }
        }
    }
}
