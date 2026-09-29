package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.ui.components.DestructiveConfirmCard
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Space

// Showcases for the score and stat components, one look each, for the screenshot tests in
// src/screenshotTest (the Android Studio previews next to each component show all three looks
// at once). The data is the group's real season: Aleks, Bodo, Bert, Jesse on the par-58 course.

private val SampleHoles = listOf(3 to 64, 3 to 68, 3 to 73, 3 to 89, 3 to 99, 3 to 49, 3 to 75, 3 to 81, 4 to 148)
    .mapIndexed { i, (par, m) -> HoleData(number = i + 1, par = par, distance = m) }

private val SampleRows = listOf(
    ScorecardRow("Aleks", listOf(3, 3, 4, 3, 3, 2, 3, 4, null)),
    ScorecardRow("Bodo", listOf(3, 4, 2, 3, 5, 3, 3, 4, null)),
    ScorecardRow("Bert", listOf(4, 3, 3, 4, 3, 3, 3, 4, null)),
    ScorecardRow("Jesse", listOf(4, 6, 4, 5, 4, 3, 4, 4, null)),
)

/** The broadcast table, down to rank 12: a two-digit rank must never be cut to "1". */
@Composable
internal fun RankedRowsShowcase(theme: ThemePref) = DsShowcase(theme) {
    val scheme = MaterialTheme.colorScheme
    val look = statLook()
    val rows = listOf(Triple(1, "Aleks", 1.14f), Triple(2, "Bodo", 1.09f), Triple(12, "Jesse", 0.80f))
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(if (look == StatLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .border(look.frame, scheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        rows.forEachIndexed { i, (rank, name, dgr) ->
            if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
            RankedRow(
                rank = rank,
                name = name,
                supporting = ScoreStrings.bandName(RatingBand.of(dgr)),
                supportingColor = DgTheme.scores.forRating(dgr),
                leader = rank == 1,
                onClick = {},
                trailing = { RatingPill(dgr) },
            )
        }
    }
}

/** Home's hero tile with its DGR pill: on a 360 dp phone the pill drops under the number. */
@Composable
internal fun HeroTileShowcase(theme: ThemePref) = DsShowcase(theme) {
    HeroTile(
        label = statSample("Season DGR", "DGR sezone"),
        value = "1.14",
        badge = { RatingPill(1.14f) },
        sub = statSample("+0.02 since your last round", "+0,02 od zadnje igre"),
        subIcon = AppIcons.TrendUp,
        sparkline = { TileSparkline(listOf(1.08f, 1.11f, 1.10f, 1.18f, 1.12f, 1.16f, 1.12f, 1.14f), baseline = 1f) },
        sparklineCaption = statSample("Last 8 rounds", "Zadnjih 8 iger"),
        onClick = {},
    )
}

/** The editable scorecard on hole 9; in Slovene at 200 % the TOT header reads "SKUPAJ" whole. */
@Composable
internal fun ScorecardShowcase(theme: ThemePref) = DsShowcase(theme) {
    Scorecard(
        holes = SampleHoles,
        rows = SampleRows,
        currentHoleIndex = 8,
        onCellClick = { _, _ -> },
        selectedCell = ScorecardCell(row = 3, hole = 1),
    )
    ScoreLegend(Modifier.fillMaxWidth())
}

/** Stickers and badges: on Neon and Sun the press edge is the face darkened, not invisible ink. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StickersShowcase(theme: ThemePref) = DsShowcase(theme) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Sticker("8", StickerKind.STREAK, icon = AppIcons.Flame, caption = statSample("Win streak", "Zmage zapored"))
        Sticker("61", StickerKind.GOLD, icon = AppIcons.Trophy, caption = statSample("Course record", "Rekord igrišča"))
        Sticker(S.beers(8), StickerKind.BEER, icon = AppIcons.Beer, caption = statSample("Bert owes you", "Bert ti dolguje"))
        Sticker(statSample("Belt · 5", "Pas · 5"), StickerKind.BELT, icon = AppIcons.Belt)
        StickerBadge(AppIcons.Flame, StickerKind.STREAK)
        StickerBadge(AppIcons.Star, StickerKind.NEUTRAL)
    }
}

/**
 * The confirm dialog with the longest warning the app has (the strobe one). Recorded in a short
 * window at 200 % text, where the words must scroll and both buttons must stay on screen.
 */
@Composable
internal fun TallConfirmShowcase(theme: ThemePref) = DsShowcase(theme) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .padding(Space.l),
    ) {
        DestructiveConfirmCard(
            title = S.strobeWarningTitle,
            body = S.strobeWarningBody,
            confirmLabel = S.strobeMode,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
