package com.zelagentic.studio.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Neon palette shared by every screen.
val ZelNeonGreen = Color(0xFF00E5A0)
val ZelViolet = Color(0xFF7C4DFF)
val ZelGold = Color(0xFFFFD700)
val ZelCyan = Color(0xFF00BFFF)
val ZelBackground = Color(0xFF0A0E1A)
val ZelSurface = Color(0xFF121826)
val ZelSurfaceHigh = Color(0xFF1B2436)
val ZelOutline = Color(0xFF2C3A55)
val ZelTextPrimary = Color(0xFFF2F5FF)
val ZelTextMuted = Color(0xFF8A94AD)
val ZelDanger = Color(0xFFFF5C7A)

private val ZelDarkColorScheme = darkColorScheme(
    primary = ZelNeonGreen,
    onPrimary = Color.Black,
    secondary = ZelViolet,
    onSecondary = Color.White,
    tertiary = ZelCyan,
    onTertiary = Color.Black,
    background = ZelBackground,
    onBackground = ZelTextPrimary,
    surface = ZelSurface,
    onSurface = ZelTextPrimary,
    surfaceVariant = ZelSurfaceHigh,
    onSurfaceVariant = ZelTextMuted,
    outline = ZelOutline,
    error = ZelDanger,
    onError = Color.Black
)

private val ZelTypography = Typography()

/**
 * The single theme used by the application. Zel Studio is always rendered in
 * its dark neon skin, the system setting is only used to keep the status bar
 * contrast consistent.
 */
@Composable
fun ZelAlphaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZelDarkColorScheme,
        typography = ZelTypography,
        content = content
    )
}
