package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val CyberdarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    secondary = CyberPink,
    tertiary = CyberGreen,
    background = CyberBlack,
    surface = CyberGrayDark,
    onPrimary = CyberBlack,
    onSecondary = CyberWhite,
    onTertiary = CyberBlack,
    onBackground = CyberWhite,
    onSurface = CyberWhite
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force cyberpunk dark mode
    dynamicColor: Boolean = false, // Bypass dynamic wallpaper colors to stick to theme design
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CyberdarkColorScheme,
        typography = Typography,
        content = content
    )
}
