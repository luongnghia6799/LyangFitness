package com.lyang.fitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CoralPrimary = Color(0xFFFF5A4E)
val CoralDark = Color(0xFFD93F34)
val EmeraldGood = Color(0xFF1E9E6E)
val AmberWarn = Color(0xFFF59E0B)

private val LightColors = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E2),
    onPrimaryContainer = Color(0xFF5C110B),
    secondary = Color(0xFF2B6CB0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEBFF),
    onSecondaryContainer = Color(0xFF0E2A47),
    tertiary = EmeraldGood,
    onTertiary = Color.White,
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF12151A),
    surface = Color.White,
    onSurface = Color(0xFF12151A),
    surfaceVariant = Color(0xFFEBEFF5),
    onSurfaceVariant = Color(0xFF525D6E),
    outline = Color(0xFFD0D7E2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6F64),
    onPrimary = Color(0xFF2B0705),
    primaryContainer = Color(0xFF4F1814),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFF73B0FF),
    onSecondary = Color(0xFF072342),
    secondaryContainer = Color(0xFF173557),
    onSecondaryContainer = Color(0xFFD6E7FF),
    tertiary = Color(0xFF4AD295),
    onTertiary = Color(0xFF003822),
    background = Color(0xFF0F131A),
    onBackground = Color(0xFFEDF1F7),
    surface = Color(0xFF171D27),
    onSurface = Color(0xFFEDF1F7),
    surfaceVariant = Color(0xFF232C3B),
    onSurfaceVariant = Color(0xFF9BA7BA),
    outline = Color(0xFF333F52),
)

@Composable
fun LyangFitnessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
