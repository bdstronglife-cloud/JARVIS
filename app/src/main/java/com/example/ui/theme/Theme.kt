package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JarvisColorScheme = darkColorScheme(
    primary = BlueHalo,
    secondary = HologramBlue,
    tertiary = ArcOrange,
    background = DarkCosmic,
    surface = SurfaceMetal,
    onPrimary = DarkCosmic,
    onSecondary = HologramText,
    onTertiary = HologramText,
    onBackground = HologramText,
    onSurface = BlueHalo,
    surfaceVariant = DeepNavySec
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme for JARVIS cockpit feel
    dynamicColor: Boolean = false, // Keep Stark-tech colors intact
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = Typography,
        content = content
    )
}
