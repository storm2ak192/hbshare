package com.mohamed.hbshare.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HbBg = Color(0xFF0A0A0F)
val HbSurface = Color(0xFF14141F)
val HbSurface2 = Color(0xFF1E1E2D)
val HbPurple = Color(0xFFA888FF)
val HbPurpleDeep = Color(0xFF7C5CFF)
val HbText = Color(0xFFEDEBF5)
val HbMuted = Color(0xFF9E9BB5)

private val Colors = darkColorScheme(
    primary = HbPurple,
    onPrimary = Color(0xFF16082E),
    primaryContainer = HbPurpleDeep,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF6E5BFF),
    onSecondary = Color.White,
    background = HbBg,
    onBackground = HbText,
    surface = HbSurface,
    onSurface = HbText,
    surfaceVariant = HbSurface2,
    onSurfaceVariant = HbMuted,
    outline = Color(0xFF2E2E44),
    error = Color(0xFFFF6B6B),
)

@Composable
fun HyperShareTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
