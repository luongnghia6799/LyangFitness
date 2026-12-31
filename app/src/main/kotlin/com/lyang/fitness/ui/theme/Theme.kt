package com.lyang.fitness.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lyang.fitness.R

enum class AppPalette(
    val id: String,
    val labelVi: String,
    val primary: Color,
    val dark: Color,
    val light: Color,
    val soft: Color,
    val darkContainer: Color,
    val onDarkContainer: Color,
) {
    SOLAR_CORAL(
        id = "solar_coral",
        labelVi = "Solar Cam",
        primary = Color(0xFFFF6B00),
        dark = Color(0xFFE05500),
        light = Color(0xFFFF8A2B),
        soft = Color(0xFFFFF0E5),
        darkContainer = Color(0xFF4D2200),
        onDarkContainer = Color(0xFFFFDCC2),
    ),
    ELECTRIC_COBALT(
        id = "electric_cobalt",
        labelVi = "Xanh Cobalt",
        primary = Color(0xFF2563EB),
        dark = Color(0xFF1D4ED8),
        light = Color(0xFF60A5FA),
        soft = Color(0xFFEFF6FF),
        darkContainer = Color(0xFF172554),
        onDarkContainer = Color(0xFFDBEAFE),
    ),
    EMERALD_MINT(
        id = "emerald_mint",
        labelVi = "Ngọc Lục",
        primary = Color(0xFF10B981),
        dark = Color(0xFF059669),
        light = Color(0xFF34D399),
        soft = Color(0xFFECFDF5),
        darkContainer = Color(0xFF064E3B),
        onDarkContainer = Color(0xFFD1FAE5),
    ),
    ROYAL_VIOLET(
        id = "royal_violet",
        labelVi = "Tím Studio",
        primary = Color(0xFF7C3AED),
        dark = Color(0xFF6D28D9),
        light = Color(0xFFA78BFA),
        soft = Color(0xFFF5F3FF),
        darkContainer = Color(0xFF2E1065),
        onDarkContainer = Color(0xFFEDE9FE),
    ),
    CRIMSON_PULSE(
        id = "crimson_pulse",
        labelVi = "Đỏ Năng Lượng",
        primary = Color(0xFFE11D48),
        dark = Color(0xFFBE123C),
        light = Color(0xFFFB7185),
        soft = Color(0xFFFFF1F2),
        darkContainer = Color(0xFF4C0519),
        onDarkContainer = Color(0xFFFFE4E6),
    ),
}

enum class AppThemeMode(val id: String, val labelVi: String) {
    SYSTEM("system", "Hệ thống"),
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối"),
}

object AppThemeState {
    private const val PREFS_NAME = "lyang_theme_prefs"
    private const val KEY_PALETTE = "palette_id"
    private const val KEY_THEME_MODE = "theme_mode_id"

    var palette by mutableStateOf(AppPalette.SOLAR_CORAL)
        private set
    var themeMode by mutableStateOf(AppThemeMode.SYSTEM)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPalette = prefs.getString(KEY_PALETTE, null)
        val savedMode = prefs.getString(KEY_THEME_MODE, null)
        palette = AppPalette.entries.firstOrNull { it.id == savedPalette } ?: AppPalette.SOLAR_CORAL
        themeMode = AppThemeMode.entries.firstOrNull { it.id == savedMode } ?: AppThemeMode.SYSTEM
    }

    fun setPalette(context: Context, value: AppPalette) {
        palette = value
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PALETTE, value.id)
            .apply()
    }

    fun setThemeMode(context: Context, value: AppThemeMode) {
        themeMode = value
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, value.id)
            .apply()
    }
}

val CoralPrimary: Color get() = AppThemeState.palette.primary
val CoralDark: Color get() = AppThemeState.palette.dark
val SolarOrangeLight: Color get() = AppThemeState.palette.light
val SolarOrangeSoft: Color get() = AppThemeState.palette.soft
val SolarAccentTint: Color get() = AppThemeState.palette.onDarkContainer

val GoogleSansFamily = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_bold, FontWeight.Bold),
    Font(R.font.google_sans_bold, FontWeight.ExtraBold),
    Font(R.font.google_sans_bold, FontWeight.Black),
)

val DisplayTitleFamily = FontFamily(
    Font(R.font.bricolage_semibold, FontWeight.Normal),
    Font(R.font.bricolage_semibold, FontWeight.Medium),
    Font(R.font.bricolage_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_bold, FontWeight.Bold),
    Font(R.font.bricolage_extrabold, FontWeight.ExtraBold),
    Font(R.font.bricolage_extrabold, FontWeight.Black),
)

private val BaseTypography = Typography()

val LyangTypography = Typography(
    // Expressive editorial display font (Bricolage Grotesque) for headlines & all card titles
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.8).sp),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.6).sp),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.5).sp),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.5).sp),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.4).sp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.3).sp),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.3).sp),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.2).sp),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = DisplayTitleFamily, letterSpacing = (-0.15).sp),

    // Crisp Vietnamese Google Sans Flex for all UI body, chips, labels & buttons
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = GoogleSansFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = GoogleSansFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = GoogleSansFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = GoogleSansFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = GoogleSansFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = GoogleSansFamily),
)

val InkBlack = Color(0xFF111216)
val SoftSurface = Color(0xFFF4F4F6)
val SoftPill = Color(0xFFECECEF)
val MutedText = Color(0xFF7C808B)
val EmeraldGood = Color(0xFF1E9E6E)
val AmberWarn = Color(0xFFF59E0B)

@Composable
fun LyangFitnessTheme(
    darkTheme: Boolean = when (AppThemeState.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    },
    content: @Composable () -> Unit,
) {
    val p = AppThemeState.palette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = p.primary,
            onPrimary = Color.White,
            primaryContainer = p.darkContainer,
            onPrimaryContainer = p.onDarkContainer,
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
    } else {
        lightColorScheme(
            primary = p.primary,
            onPrimary = Color.White,
            primaryContainer = p.soft,
            onPrimaryContainer = p.dark,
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
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LyangTypography,
        content = content,
    )
}
