package com.discgolf.ljubljana.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.util.Locale

// The hybrid palette (signed off on the Claude Design canvas, Gate A):
//  - Daylight field card (light): warm off-white ground, white tiles, fairway green, one
//    disc-orange call to action.
//  - Neon pitch (dark): near-black ground, green-black surfaces, one volt accent.
//  - Sun: pure black for OLED and glare, brighter text and accent.
//  - Trail at dusk (picked from the "New directions" canvas page): forest-green ground, cream
//    text, one sunset-orange accent.
// Every scheme sets EVERY surface role: Material 3 components read surfaceContainer*, and a
// role left unset falls back to the baseline purple neutrals.

internal object Daylight {
    val ground = Color(0xFFF7F6F1)
    val card = Color(0xFFFFFFFF)
    val hairline = Color(0xFFE2E4DC)
    val subtle = Color(0xFFEDEEE8)
    val ink = Color(0xFF121512)
    val ink2 = Color(0xFF404842)
    val muted = Color(0xFF5A625B)
    val fairway = Color(0xFF1F7A4D)
    val fairwayContainer = Color(0xFFD8EEDD)
    val onFairwayContainer = Color(0xFF0B3D22)
    val cta = Color(0xFFCC4409)       // white text on it is 4.8:1
    val discOrange = Color(0xFFFF6116) // non-text accents only
}

internal object Neon {
    val ground = Color(0xFF0B0E0C)
    val surface = Color(0xFF141A16)
    val raised = Color(0xFF1C241F)
    val hairline = Color(0xFF2A332D)
    val text = Color(0xFFF2F5F0)
    val text2 = Color(0xFFB4BDB5)
    val volt = Color(0xFFD4FF3A)
}

internal object Sun {
    val ground = Color(0xFF000000)
    val surface = Color(0xFF111111)
    val raised = Color(0xFF1C1C1C)
    val hairline = Color(0xFF3A3A3A)
    val text = Color(0xFFFFFFFF)
    val text2 = Color(0xFFE0E6E0)
    val accent = Color(0xFFE4FF4A)
}

internal object Trail {
    val ground = Color(0xFF10221A)
    val surface = Color(0xFF18301F)
    val raised = Color(0xFF24402F)
    val hairline = Color(0xFF2E4A37)
    val cream = Color(0xFFEDE6D3)
    val text2 = Color(0xFFB8C2B0)
    val sunset = Color(0xFFF08A4B)  // 6.8:1 on the ground
    val mint = Color(0xFF7FD6A0)
}

internal val DaylightScheme: ColorScheme = lightColorScheme(
    primary = Daylight.fairway,
    onPrimary = Color.White,
    primaryContainer = Daylight.fairwayContainer,
    onPrimaryContainer = Daylight.onFairwayContainer,
    inversePrimary = Color(0xFF7CDC8E),
    secondary = Color(0xFF4E5B51),
    onSecondary = Color.White,
    secondaryContainer = Daylight.subtle,
    onSecondaryContainer = Daylight.ink,
    tertiary = Daylight.cta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCB),
    onTertiaryContainer = Color(0xFF3A0B00),
    background = Daylight.ground,
    onBackground = Daylight.ink,
    surface = Daylight.ground,
    onSurface = Daylight.ink,
    surfaceVariant = Daylight.subtle,
    onSurfaceVariant = Daylight.ink2,
    surfaceTint = Daylight.fairway,
    inverseSurface = Color(0xFF2A2F2B),
    inverseOnSurface = Color(0xFFF2F5F0),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFBE0E0),
    onErrorContainer = Color(0xFF5C0A0A),
    outline = Color(0xFF767D77),
    outlineVariant = Daylight.hairline,
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE2E1DB),
    surfaceContainerLowest = Daylight.card,
    surfaceContainerLow = Color(0xFFFBFAF6),
    surfaceContainer = Color(0xFFF1F0EA),
    surfaceContainerHigh = Daylight.subtle,
    surfaceContainerHighest = Color(0xFFE6E7E0),
)

internal val NeonScheme: ColorScheme = darkColorScheme(
    primary = Neon.volt,
    onPrimary = Neon.ground,
    primaryContainer = Color(0xFF33400F),
    onPrimaryContainer = Color(0xFFE9FFA0),
    inversePrimary = Color(0xFF4A5E00),
    secondary = Color(0xFF9AA59C),
    onSecondary = Neon.ground,
    secondaryContainer = Neon.raised,
    onSecondaryContainer = Neon.text,
    tertiary = Neon.volt,
    onTertiary = Neon.ground,
    tertiaryContainer = Color(0xFF33400F),
    onTertiaryContainer = Color(0xFFE9FFA0),
    background = Neon.ground,
    onBackground = Neon.text,
    surface = Neon.ground,
    onSurface = Neon.text,
    surfaceVariant = Neon.raised,
    onSurfaceVariant = Neon.text2,
    surfaceTint = Neon.volt,
    inverseSurface = Neon.text,
    inverseOnSurface = Neon.surface,
    error = Color(0xFFFF5D6C),
    onError = Color(0xFF1A0004),
    errorContainer = Color(0xFF5C1A22),
    onErrorContainer = Color(0xFFFFD9DC),
    outline = Color(0xFF6E7A71),
    outlineVariant = Neon.hairline,
    scrim = Color.Black,
    surfaceBright = Neon.hairline,
    surfaceDim = Neon.ground,
    surfaceContainerLowest = Color(0xFF080A09),
    surfaceContainerLow = Color(0xFF101512),
    surfaceContainer = Neon.surface,
    surfaceContainerHigh = Neon.raised,
    surfaceContainerHighest = Color(0xFF242E28),
)

internal val SunScheme: ColorScheme = darkColorScheme(
    primary = Sun.accent,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3A4410),
    onPrimaryContainer = Color.White,
    inversePrimary = Color(0xFF4A5E00),
    secondary = Color(0xFFC6E7C6),
    onSecondary = Color.Black,
    secondaryContainer = Sun.raised,
    onSecondaryContainer = Color.White,
    tertiary = Sun.accent,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF3A4410),
    onTertiaryContainer = Color.White,
    background = Sun.ground,
    onBackground = Sun.text,
    surface = Sun.ground,
    onSurface = Sun.text,
    surfaceVariant = Sun.raised,
    onSurfaceVariant = Sun.text2,
    surfaceTint = Sun.accent,
    inverseSurface = Color.White,
    inverseOnSurface = Color.Black,
    error = Color(0xFFFF6B6B),
    onError = Color.Black,
    errorContainer = Color(0xFF930006),
    onErrorContainer = Color.White,
    outline = Color(0xFF9AA69A),
    outlineVariant = Sun.hairline,
    scrim = Color.Black,
    surfaceBright = Color(0xFF262626),
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Sun.surface,
    surfaceContainerHigh = Sun.raised,
    surfaceContainerHighest = Color(0xFF262626),
)

internal val TrailScheme: ColorScheme = darkColorScheme(
    primary = Trail.sunset,
    onPrimary = Trail.ground,
    primaryContainer = Color(0xFF4A2A14),
    onPrimaryContainer = Color(0xFFFFDCC6),
    inversePrimary = Color(0xFF9A4A16),
    secondary = Trail.mint,
    onSecondary = Trail.ground,
    secondaryContainer = Trail.raised,
    onSecondaryContainer = Trail.cream,
    tertiary = Trail.sunset,
    onTertiary = Trail.ground,
    tertiaryContainer = Color(0xFF4A2A14),
    onTertiaryContainer = Color(0xFFFFDCC6),
    background = Trail.ground,
    onBackground = Trail.cream,
    surface = Trail.ground,
    onSurface = Trail.cream,
    surfaceVariant = Trail.raised,
    onSurfaceVariant = Trail.text2,
    surfaceTint = Trail.sunset,
    inverseSurface = Trail.cream,
    inverseOnSurface = Trail.ground,
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF1A0004),
    errorContainer = Color(0xFF5C1A22),
    onErrorContainer = Color(0xFFFFD9DC),
    outline = Color(0xFF6F8573),
    outlineVariant = Trail.hairline,
    scrim = Color.Black,
    surfaceBright = Trail.hairline,
    surfaceDim = Trail.ground,
    surfaceContainerLowest = Color(0xFF0C1B14),
    surfaceContainerLow = Color(0xFF142A1D),
    surfaceContainer = Trail.surface,
    surfaceContainerHigh = Trail.raised,
    surfaceContainerHighest = Color(0xFF2C4A37),
)

/**
 * A DGR rating as it is shown: rounded to the two decimals on screen, by the very formatting
 * Fmt.dgr uses (float arithmetic would round a 0.945 up to 0.95 while the text reads "0.94").
 * Bands are picked from this value, so the colour and band name always agree with the number
 * next to them.
 */
fun shownDgr(rating: Float): Float =
    if (rating.isNaN()) rating else String.format(Locale.ROOT, "%.2f", rating).toFloat()

/**
 * Score colours relative to par, per scheme. Each also has a SHAPE in golf notation (see
 * ScoreGlyph), so the meaning survives glare and colour-blindness. [container] tints sit behind
 * the colour; text on them stays readable (≥ 4.5:1 in Daylight).
 */
@Immutable
data class ScoreColors(
    val eagle: Color, val eagleContainer: Color,
    val birdie: Color, val birdieContainer: Color,
    val par: Color, val parContainer: Color,
    val bogey: Color, val bogeyContainer: Color,
    val double: Color, val doubleContainer: Color,
    /** Text/icon colour on a filled rating pill of any band. */
    val onPill: Color,
) {
    fun forDiff(diff: Int): Color = when {
        diff <= -2 -> eagle
        diff == -1 -> birdie
        diff == 0 -> par
        diff == 1 -> bogey
        else -> double
    }

    fun containerForDiff(diff: Int): Color = when {
        diff <= -2 -> eagleContainer
        diff == -1 -> birdieContainer
        diff == 0 -> parContainer
        diff == 1 -> bogeyContainer
        else -> doubleContainer
    }

    /**
     * DGR bands (1.00 = a typical group round): Exceptional, Great, Solid, Below, Rough. Picked
     * from the rating as shown ([shownDgr]), so a 1.149 that reads "1.15" is coloured as 1.15.
     */
    fun forRating(rating: Float): Color {
        val shown = shownDgr(rating)
        return when {
            shown >= 1.15f -> eagle
            shown >= 1.05f -> birdie
            shown >= 0.95f -> par
            shown >= 0.85f -> bogey
            else -> double
        }
    }

    /** Form = latest DGR minus the player's average. */
    fun forForm(form: Float): Color = when {
        form >= 0.10f -> eagle
        form >= 0.03f -> birdie
        form >= -0.03f -> par
        form >= -0.10f -> bogey
        else -> double
    }
}

internal val DaylightScores = ScoreColors(
    eagle = Color(0xFF3B4FD8), eagleContainer = Color(0xFFE3E7FF),
    // #1A7838, a shade darker than the canvas' #1B7F3A: that one is 4.3:1 on its own container.
    birdie = Color(0xFF1A7838), birdieContainer = Color(0xFFDDF2E3),
    par = Color(0xFF5F6368), parContainer = Color(0xFFECEDEE),
    bogey = Color(0xFF8A5A00), bogeyContainer = Color(0xFFFBEBCB),
    double = Color(0xFFC62828), doubleContainer = Color(0xFFFBE0E0),
    onPill = Color.White,
)

private fun tint(c: Color) = c.copy(alpha = 0.14f)

internal val NeonScores = ScoreColors(
    eagle = Color(0xFF7FA8FF), eagleContainer = tint(Color(0xFF7FA8FF)),
    birdie = Color(0xFF5CF08A), birdieContainer = tint(Color(0xFF5CF08A)),
    par = Color(0xFF9AA59C), parContainer = tint(Color(0xFF9AA59C)),
    bogey = Color(0xFFFFB020), bogeyContainer = tint(Color(0xFFFFB020)),
    double = Color(0xFFFF5D6C), doubleContainer = tint(Color(0xFFFF5D6C)),
    onPill = Neon.ground,
)

internal val SunScores = ScoreColors(
    eagle = Color(0xFF9DBEFF), eagleContainer = tint(Color(0xFF9DBEFF)),
    birdie = Color(0xFF6BFF97), birdieContainer = tint(Color(0xFF6BFF97)),
    par = Color(0xFFC4CCC5), parContainer = tint(Color(0xFFC4CCC5)),
    bogey = Color(0xFFFFC04D), bogeyContainer = tint(Color(0xFFFFC04D)),
    double = Color(0xFFFF7A86), doubleContainer = tint(Color(0xFFFF7A86)),
    onPill = Color.Black,
)

// Bogey is amber rather than orange so it never reads as the sunset call to action.
internal val TrailScores = ScoreColors(
    eagle = Color(0xFF9BBEFF), eagleContainer = tint(Color(0xFF9BBEFF)),
    birdie = Trail.mint, birdieContainer = tint(Trail.mint),
    par = Trail.text2, parContainer = tint(Trail.text2),
    bogey = Color(0xFFF2C14E), bogeyContainer = tint(Color(0xFFF2C14E)),
    double = Color(0xFFFF7A7A), doubleContainer = tint(Color(0xFFFF7A7A)),
    onPill = Trail.ground,
)

/**
 * The sticker "currencies" (achievements, streaks, the beer ledger, rivalry belts) and the
 * disc-orange call to action. Same hues in every scheme; stickers carry their own ink.
 */
@Immutable
data class AccentColors(
    val cta: Color, val onCta: Color,
    val streak: Color = Color(0xFFFF9600), val onStreak: Color = Color(0xFF3A1A00),
    val gold: Color = Color(0xFFFFC800), val onGold: Color = Color(0xFF3A2A00),
    val beer: Color = Color(0xFFF2A900), val onBeer: Color = Color(0xFF3A2600),
    val belt: Color = Color(0xFFB57BFF), val onBelt: Color = Color(0xFF2A0A4A),
    val ink: Color = Color(0xFF121512),
    val medalGold: Color = Color(0xFFFFD54F),
    val medalSilver: Color = Color(0xFFB0BEC5),
    val medalBronze: Color = Color(0xFFBCAAA4),
)

internal val DaylightAccents = AccentColors(cta = Daylight.cta, onCta = Color.White)
internal val NeonAccents = AccentColors(cta = Neon.volt, onCta = Neon.ground)
internal val SunAccents = AccentColors(cta = Sun.accent, onCta = Color.Black)
internal val TrailAccents = AccentColors(cta = Trail.sunset, onCta = Trail.ground)
