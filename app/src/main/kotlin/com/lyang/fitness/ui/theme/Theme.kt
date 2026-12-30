package com.lyang.fitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CoralPrimary = Color(0xFFFF6B00)
val CoralDark = Color(0xFFE05500)
val SolarOrangeLight = Color(0xFFFF8A2B)
val SolarOrangeSoft = Color(0xFFFFF0E5)
val InkBlack = Color(0xFF111216)
val SoftSurface = Color(0xFFF4F4F6)
val SoftPill = Color(0xFFECECEF)
val MutedText = Color(0xFF7C808B)
val EmeraldGood = Color(0xFF1E9E6E)
val AmberWarn = Color(0xFFF59E0B)

private val LightColors = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = SolarOrangeSoft,
    onPrimaryContainer = Color(0xFF6B2800),
    secondary = InkBlack,
    onSecondary = Color.White,
    secondaryContainer = SoftPill,
    onSecondaryContainer = InkBlack,
    tertiary = EmeraldGood,
    onTertiary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = InkBlack,
    surface = Color(0xFFFFFFFF),
    onSurface = InkBlack,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedText,
    outline = Color(0xFFE4E4EA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7A1A),
    onPrimary = Color(0xFF2B1000),
    primaryContainer = Color(0xFF4D2200),
    onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFE6E8EE),
    onSecondary = Color(0xFF14161C),
    secondaryContainer = Color(0xFF242730),
    onSecondaryContainer = Color(0xFFE6E8EE),
    tertiary = Color(0xFF4AD295),
    onTertiary = Color(0xFF003822),
    background = Color(0xFF0E1015),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF161922),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF202430),
    onSurfaceVariant = Color(0xFF9AA1B2),
    outline = Color(0xFF2E3444),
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
