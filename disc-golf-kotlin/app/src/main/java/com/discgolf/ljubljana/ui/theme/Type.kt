package com.discgolf.ljubljana.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.R

// Three families, bundled (the course often has no signal, and share cards must render the
// same on every phone). All OFL; licences in /licenses/fonts. Every file was checked for the
// Slovene letters č š ž ć đ; Barlow and Manrope carry tabular figures, Anton does not (it is
// only used for Wrapped display type, never for aligned numbers).

private fun manrope(weight: Int) = Font(
    R.font.manrope, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

/** UI text: headings, body, labels. Variable font (weight axis 200–800). */
val Manrope = FontFamily(manrope(400), manrope(500), manrope(600), manrope(700), manrope(800))

/** Numbers in the Daylight theme: scores, ratings, totals. */
val BarlowSemiCondensed = FontFamily(
    Font(R.font.barlow_semi_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semi_condensed_bold, FontWeight.Bold),
)

/** Neon pitch numbers and ALL-CAPS labels. */
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)

/** Wrapped posters and share cards only. No tabular figures — never for columns of numbers. */
val Anton = FontFamily(Font(R.font.anton))

/** Columns of numbers must line up: tabular figures everywhere digits are compared. */
private const val TNUM = "tnum"

internal val DgTypography: Typography = Typography().let { d ->
    fun TextStyle.ui(weight: FontWeight) = copy(fontFamily = Manrope, fontWeight = weight)
    Typography(
        displayLarge = d.displayLarge.ui(FontWeight.ExtraBold),
        displayMedium = d.displayMedium.ui(FontWeight.ExtraBold),
        displaySmall = d.displaySmall.ui(FontWeight.ExtraBold),
        headlineLarge = d.headlineLarge.ui(FontWeight.ExtraBold),
        headlineMedium = d.headlineMedium.ui(FontWeight.ExtraBold).copy(fontSize = 26.sp, lineHeight = 30.sp),
        headlineSmall = d.headlineSmall.ui(FontWeight.ExtraBold),
        titleLarge = d.titleLarge.ui(FontWeight.ExtraBold).copy(fontSize = 20.sp, lineHeight = 24.sp),
        titleMedium = d.titleMedium.ui(FontWeight.Bold),
        titleSmall = d.titleSmall.ui(FontWeight.Bold),
        bodyLarge = d.bodyLarge.ui(FontWeight.Medium),
        bodyMedium = d.bodyMedium.ui(FontWeight.Medium),
        bodySmall = d.bodySmall.ui(FontWeight.Medium),
        labelLarge = d.labelLarge.ui(FontWeight.Bold),
        labelMedium = d.labelMedium.ui(FontWeight.Bold).copy(letterSpacing = 0.02.em),
        labelSmall = d.labelSmall.ui(FontWeight.Bold).copy(letterSpacing = 0.02.em),
    )
}

/** Number styles that the Material type scale doesn't cover. */
object NumberStyles {
    /** The one big number on a screen: hole number, hero DGR (Daylight). */
    val hero = TextStyle(fontFamily = BarlowSemiCondensed, fontWeight = FontWeight.Bold, fontSize = 64.sp,
        lineHeight = 64.sp, fontFeatureSettings = TNUM)
    /** Bento tile values, round totals. */
    val tile = TextStyle(fontFamily = BarlowSemiCondensed, fontWeight = FontWeight.Bold, fontSize = 30.sp,
        lineHeight = 32.sp, fontFeatureSettings = TNUM)
    /** The score being entered on the Hole screen. */
    val score = TextStyle(fontFamily = BarlowSemiCondensed, fontWeight = FontWeight.Bold, fontSize = 40.sp,
        lineHeight = 40.sp, fontFeatureSettings = TNUM)
    /** Numbers inside text rows: standings, tables, pills. */
    val inline = TextStyle(fontFamily = BarlowSemiCondensed, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
        lineHeight = 20.sp, fontFeatureSettings = TNUM)
    /** Neon pitch: condensed caps numbers and labels. */
    val neonHero = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 72.sp,
        lineHeight = 64.sp, fontFeatureSettings = TNUM)
    val neonLabel = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 14.sp,
        lineHeight = 18.sp, letterSpacing = 0.08.em, fontFeatureSettings = TNUM)
    /** Wrapped posters. */
    val poster = TextStyle(fontFamily = Anton, fontSize = 56.sp, lineHeight = 54.sp)
}
