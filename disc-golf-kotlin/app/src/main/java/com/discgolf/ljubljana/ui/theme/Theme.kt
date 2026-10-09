package com.discgolf.ljubljana.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import kotlin.math.sign

/** Score and rating colours for the current theme. */
val LocalScoreColors = staticCompositionLocalOf { DaylightScores }

/** Sticker currencies and the call-to-action colour for the current theme. */
val LocalAccents = staticCompositionLocalOf { DaylightAccents }

/** True in the Sun theme: components size up (bigger type, thicker borders) for glare. */
val LocalSunMode = staticCompositionLocalOf { false }

/** The design system's extras on top of MaterialTheme. */
object DgTheme {
    val scores: ScoreColors @Composable @ReadOnlyComposable get() = LocalScoreColors.current
    val accents: AccentColors @Composable @ReadOnlyComposable get() = LocalAccents.current
    val sun: Boolean @Composable @ReadOnlyComposable get() = LocalSunMode.current
}

// ── Names the pre-redesign screens use, now theme-aware ─────────────────────
// They used to be fixed Material-500 colours (bogey #FFC107 was 1.6:1 on the light surface).
val ScoreEagle: Color @Composable @ReadOnlyComposable get() = LocalScoreColors.current.eagle
val ScoreBirdie: Color @Composable @ReadOnlyComposable get() = LocalScoreColors.current.birdie
val ScorePar: Color @Composable @ReadOnlyComposable get() = LocalScoreColors.current.par
val ScoreBogey: Color @Composable @ReadOnlyComposable get() = LocalScoreColors.current.bogey
val ScoreDoublePlus: Color @Composable @ReadOnlyComposable get() = LocalScoreColors.current.double

val GoldMedal = Color(0xFFFFD54F)
val SilverMedal = Color(0xFFB0BEC5)
val BronzeMedal = Color(0xFFBCAAA4)

/** Card tone the old screens used (was a translucent surfaceVariant; now the real role). */
val ColorScheme.surfaceHigh: Color get() = surfaceContainerHigh

@Composable @ReadOnlyComposable
fun relParColor(diff: Int): Color = LocalScoreColors.current.forDiff(diff)

/**
 * The direction of an average against par as it reads to one decimal (Fmt.signed(x, 1)):
 * 0 when it shows "0.0", so a +0.03 isn't coloured as a bogey next to a neutral-looking number.
 */
fun relParTenthsSign(avgVsPar: Float): Int = Math.round(avgVsPar * 10f).sign

/** Colour for an average against par shown to one decimal; see [relParTenthsSign]. */
@Composable @ReadOnlyComposable
fun relParTenthsColor(avgVsPar: Float): Color = LocalScoreColors.current.forDiff(relParTenthsSign(avgVsPar))

@Composable @ReadOnlyComposable
fun ratingColor(rating: Float): Color = LocalScoreColors.current.forRating(rating)

@Composable @ReadOnlyComposable
fun formColor(form: Float): Color = LocalScoreColors.current.forForm(form)

/** Form delta to hundredths, truncated toward zero as before, so a flat ±0.009 reads "0.00". */
fun formatForm(form: Float): String = Fmt.signed((form * 100).toInt() / 100f, 2)

fun formatRelPar(diff: Int): String = Fmt.relPar(diff)

fun holeName(score: Int, par: Int): String = when (score - par) {
    in Int.MIN_VALUE..-3 -> S.albatross
    -2 -> S.eagle
    -1 -> S.birdie
    0 -> S.parName
    1 -> S.bogey
    2 -> S.dblBogey
    else -> "+${score - par}"
}

/**
 * Daylight field card by day, Neon pitch by night, Sun for glare, Trail at dusk on request. The old Dynamic (wallpaper
 * colours) option is retired: it overrode the app's identity and the score colours, so a phone
 * that still has it stored simply follows the system, like SYSTEM.
 */
@Composable
fun DiscGolfTheme(themePref: ThemePref = ThemePref.SYSTEM, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val mode = when (themePref) {
        ThemePref.LIGHT -> ThemeMode.DAYLIGHT
        ThemePref.DARK -> ThemeMode.NEON
        ThemePref.HIGH_CONTRAST -> ThemeMode.SUN
        ThemePref.TRAIL -> ThemeMode.TRAIL
        ThemePref.SYSTEM, ThemePref.DYNAMIC -> if (systemDark) ThemeMode.NEON else ThemeMode.DAYLIGHT
    }

    // Keep the status-/navigation-bar icons legible against whatever background the
    // chosen scheme uses (dark icons on light surfaces, light icons on dark surfaces).
    val lightBars = mode.scheme.surface.luminance() > 0.5f
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }
    }

    CompositionLocalProvider(
        LocalScoreColors provides mode.scores,
        LocalAccents provides mode.accents,
        LocalSunMode provides (mode == ThemeMode.SUN),
    ) {
        MaterialTheme(colorScheme = mode.scheme, typography = DgTypography, shapes = DgShapes, content = content)
    }
}

internal enum class ThemeMode(val scheme: ColorScheme, val scores: ScoreColors, val accents: AccentColors) {
    DAYLIGHT(DaylightScheme, DaylightScores, DaylightAccents),
    NEON(NeonScheme, NeonScores, NeonAccents),
    SUN(SunScheme, SunScores, SunAccents),
    TRAIL(TrailScheme, TrailScores, TrailAccents),
}
