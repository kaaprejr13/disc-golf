package com.discgolf.ljubljana.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7CDC8E),
    onPrimary = Color(0xFF003915),
    primaryContainer = Color(0xFF005322),
    onPrimaryContainer = Color(0xFF97F9A8),
    secondary = Color(0xFFB7CCB9),
    onSecondary = Color(0xFF233527),
    secondaryContainer = Color(0xFF394B3D),
    onSecondaryContainer = Color(0xFFD3E8D4),
    tertiary = Color(0xFFA1CED5),
    onTertiary = Color(0xFF00363C),
    tertiaryContainer = Color(0xFF1F4D53),
    onTertiaryContainer = Color(0xFFBCEBF1),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF1A1C19),
    onSurface = Color(0xFFE2E3DD),
    surfaceVariant = Color(0xFF424940),
    onSurfaceVariant = Color(0xFFC2C9BD),
    outline = Color(0xFF8C9388),
    outlineVariant = Color(0xFF424940),
    inverseSurface = Color(0xFFE2E3DD),
    inverseOnSurface = Color(0xFF1A1C19),
)

// Brand-green light scheme — used when the user picks Light, or System + OS light mode.
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006E2B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF97F9A8),
    onPrimaryContainer = Color(0xFF00210A),
    secondary = Color(0xFF52634F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E8CF),
    onSecondaryContainer = Color(0xFF101F0F),
    tertiary = Color(0xFF39656B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBCEBF1),
    onTertiaryContainer = Color(0xFF001F23),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surface = Color(0xFFFCFDF6),
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFDDE5D8),
    onSurfaceVariant = Color(0xFF414942),
    outline = Color(0xFF717971),
    outlineVariant = Color(0xFFC1C9BE),
    inverseSurface = Color(0xFF2E312D),
    inverseOnSurface = Color(0xFFF0F1EB),
)

// Pure-black, high-luminance "Sun" scheme for maximum outdoor legibility (OLED-friendly).
private val HighContrastScheme = darkColorScheme(
    primary = Color(0xFF5AF07A),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF00A83B),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFFC6E7C6),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF2A3A2A),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF7FE0EC),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF00363C),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF930006),
    onErrorContainer = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2A2E2A),
    onSurfaceVariant = Color(0xFFE8EDE6),
    outline = Color(0xFF9AA69A),
    outlineVariant = Color(0xFF3A3F3A),
    inverseSurface = Color(0xFFFFFFFF),
    inverseOnSurface = Color(0xFF000000),
)

// Compat helpers for surface tones (surfaceContainer* not available in this BOM)
val ColorScheme.surfaceHigh: Color get() = surfaceVariant.copy(alpha = 0.5f)
val ColorScheme.surfaceHighest: Color get() = surfaceVariant.copy(alpha = 0.7f)
val ColorScheme.surfaceMid: Color get() = surfaceVariant.copy(alpha = 0.3f)

// Score colors
val ScoreBirdie = Color(0xFF4CAF50)
val ScorePar = Color(0xFF9E9E9E)
val ScoreBogey = Color(0xFFFFC107)
val ScoreDoublePlus = Color(0xFFFF5722)
val ScoreEagle = Color(0xFF2196F3)

val GoldMedal = Color(0xFFFFD54F)
val SilverMedal = Color(0xFFB0BEC5)
val BronzeMedal = Color(0xFFBCAAA4)

fun relParColor(diff: Int): Color = when {
    diff <= -2 -> ScoreEagle
    diff == -1 -> ScoreBirdie
    diff == 0 -> ScorePar
    diff == 1 -> ScoreBogey
    else -> ScoreDoublePlus
}

fun ratingColor(rating: Float): Color = when {
    rating >= 1.15f -> ScoreEagle    // Exceptional
    rating >= 1.05f -> ScoreBirdie   // Great
    rating >= 0.95f -> ScorePar      // Solid (≈ average round)
    rating >= 0.85f -> ScoreBogey    // Below avg
    else -> ScoreDoublePlus          // Rough
}

fun formColor(form: Float): Color = when {
    form >= 0.10f -> ScoreEagle     // Way above average
    form >= 0.03f -> ScoreBirdie    // Above average
    form >= -0.03f -> ScorePar      // Around average
    form >= -0.10f -> ScoreBogey    // Below average
    else -> ScoreDoublePlus         // Way below average
}

fun formatForm(form: Float): String {
    val rounded = (form * 100).toInt() / 100f
    return if (rounded >= 0) "+%.2f".format(rounded) else "%.2f".format(rounded)
}

fun formatRelPar(diff: Int): String = when {
    diff == 0 -> "E"
    diff > 0 -> "+$diff"
    else -> "$diff"
}

fun holeName(score: Int, par: Int): String = when (score - par) {
    in Int.MIN_VALUE..-3 -> S.albatross
    -2 -> S.eagle
    -1 -> S.birdie
    0 -> S.parName
    1 -> S.bogey
    2 -> S.dblBogey
    else -> "+${score - par}"
}

@Composable
fun DiscGolfTheme(themePref: ThemePref = ThemePref.SYSTEM, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when (themePref) {
        ThemePref.LIGHT -> LightColorScheme
        ThemePref.DARK -> DarkColorScheme
        ThemePref.HIGH_CONTRAST -> HighContrastScheme
        ThemePref.DYNAMIC -> if (dynamicAvailable) {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (systemDark) DarkColorScheme else LightColorScheme
        ThemePref.SYSTEM -> if (systemDark) DarkColorScheme else LightColorScheme
    }

    // Keep the status-/navigation-bar icons legible against whatever background the
    // chosen scheme uses (dark icons on light surfaces, light icons on dark surfaces).
    val lightBars = colorScheme.surface.luminance() > 0.5f
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
