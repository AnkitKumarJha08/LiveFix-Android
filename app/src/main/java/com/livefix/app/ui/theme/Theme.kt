package com.livefix.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CivicBluePrimary = Color(0xFF0F62FE)
val CivicTealSecondary = Color(0xFF00897B)
val CivicAmberAccent = Color(0xFFF59E0B)
val CivicEmerald = Color(0xFF10B981)
val SlateBackgroundDark = Color(0xFF0B1120)
val SlateSurfaceDark = Color(0xFF151F32)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    secondary = Color(0xFF2DD4BF),
    tertiary = CivicAmberAccent,
    background = SlateBackgroundDark,
    surface = SlateSurfaceDark,
    surfaceVariant = Color(0xFF1E293B),
    onPrimary = Color(0xFF081226),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF1F5F9)
)

private val LightColorScheme = lightColorScheme(
    primary = CivicBluePrimary,
    secondary = CivicTealSecondary,
    tertiary = CivicAmberAccent,
    background = Color(0xFFF4F7FB),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EEF7),
    onPrimary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF1E293B)
)

@Composable
fun LiveFixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}