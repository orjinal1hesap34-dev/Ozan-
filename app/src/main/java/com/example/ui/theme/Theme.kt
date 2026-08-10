package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MotoSafeDarkColorScheme = darkColorScheme(
    primary = EmergencyRedBright,
    onPrimary = Color.White,
    primaryContainer = EmergencyRedDark,
    onPrimaryContainer = Color.White,
    secondary = SafeGreenBright,
    onSecondary = Color.White,
    secondaryContainer = SafeGreenPrimary,
    onSecondaryContainer = Color.White,
    tertiary = WarningGold,
    onTertiary = Color.Black,
    background = DarkAnthraciteBackground,
    onBackground = TextPrimaryWhite,
    surface = DarkSurfaceCard,
    onSurface = TextPrimaryWhite,
    surfaceVariant = DarkSurfaceCardVariant,
    onSurfaceVariant = TextSecondaryGrey,
    error = EmergencyRedBright,
    onError = Color.White
)

private val MotoSafeLightColorScheme = lightColorScheme(
    primary = EmergencyRedPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    secondary = SafeGreenPrimary,
    onSecondary = Color.White,
    tertiary = WarningGold,
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF191C1E),
    surface = Color.White,
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurfaceVariant = Color(0xFF44464F),
    error = EmergencyRedPrimary,
    onError = Color.White
)

@Composable
fun MotoSafeTheme(
    darkTheme: Boolean = true, // Default to high-contrast dark theme for motorcycle HUD/night use
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MotoSafeDarkColorScheme else MotoSafeLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
