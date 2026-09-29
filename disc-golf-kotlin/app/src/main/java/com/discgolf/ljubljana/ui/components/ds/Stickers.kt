package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SportsBar
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.AccentColors
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// Stickers: the app's "currencies" (streaks, records, the beer ledger, rivalry belts) as
// die-cut labels with an ink outline and a thicker press edge underneath. The owner's rule:
// nothing that carries text or an icon is ever tilted, so unlike the canvas these stay level.

/** Which currency a sticker spends; picks its fill and ink from [AccentColors]. */
enum class StickerKind { STREAK, GOLD, BEER, BELT, NEUTRAL }

/**
 * Fill and text colour. Same in every theme: a sticker carries its own ink, so it reads the
 * same on the Daylight card, the Neon pitch and in Sun. Every pair is ≥ 4.5:1.
 */
@Composable
@ReadOnlyComposable
private fun StickerKind.colors(): Pair<Color, Color> {
    val a = DgTheme.accents
    return when (this) {
        StickerKind.STREAK -> a.streak to a.onStreak
        StickerKind.GOLD -> a.gold to a.onGold
        StickerKind.BEER -> a.beer to a.onBeer
        StickerKind.BELT -> a.belt to a.onBelt
        StickerKind.NEUTRAL -> Color.White to a.ink
    }
}

/** The press edge: the outline is [StatLook.stroke] all round, deeper at the bottom. Sun thickens both. */
private fun StatLook.stickerEdge(): Dp = if (this == StatLook.SUN) 5.dp else 4.dp

/**
 * The ink frame: an ink shape with the fill inset by the outline on three sides and by the
 * press edge at the bottom. Drawn as two backgrounds rather than a border, so the inner corner
 * stays concentric with the outer one.
 */
@Composable
private fun StickerFrame(
    fill: Color,
    corner: Dp,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    content: @Composable () -> Unit,
) {
    val look = statLook()
    val outline = look.stroke
    Box(
        modifier = modifier
            .background(DgTheme.accents.ink, RoundedCornerShape(corner))
            .padding(start = outline, top = outline, end = outline, bottom = look.stickerEdge()),
    ) {
        Box(
            modifier = Modifier
                .background(fill, RoundedCornerShape(corner - outline))
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/**
 * A sticker label: optional [icon], an optional small [caption] line above the main [text]
 * ("Beer ledger" over "Jesse owes 3"). Neon and Sun set it in condensed caps. One TalkBack node
 * reading caption then text; the icon is decorative. Always level, never rotated.
 */
@Composable
fun Sticker(
    text: String,
    kind: StickerKind,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    caption: String? = null,
) {
    val look = statLook()
    val (fill, ink) = kind.colors()
    val textStyle = stickerTextStyle(look)
    StickerFrame(
        fill = fill,
        corner = 12.dp,
        modifier = modifier.semantics(mergeDescendants = true) {},
        contentPadding = PaddingValues(horizontal = Space.m, vertical = Space.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(look.up(if (caption != null) 20.dp else 16.dp)))
            }
            Column {
                if (caption != null) {
                    StatText(
                        text = caption,
                        style = textStyle.copy(fontSize = look.up(11.sp), lineHeight = look.up(14.sp)),
                        color = ink,
                        caps = look.caps,
                    )
                }
                StatText(text = text, style = textStyle, color = ink, caps = look.caps)
            }
        }
    }
}

/** Manrope 800 by day; Barlow Condensed caps at night (the canvas' banter sticker). */
private fun stickerTextStyle(look: StatLook): TextStyle =
    if (look.caps) {
        NumberStyles.neonLabel.copy(fontWeight = FontWeight.ExtraBold, fontSize = look.up(15.sp), lineHeight = look.up(20.sp), letterSpacing = 0.04.em)
    } else {
        TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 18.sp)
    }

/**
 * An icon-only sticker (the square badge on a bento tile). Decorative unless given a
 * [contentDescription]: the tile around it already says what it is.
 */
@Composable
fun StickerBadge(
    icon: ImageVector,
    kind: StickerKind,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    contentDescription: String? = null,
) {
    val look = statLook()
    val (fill, ink) = kind.colors()
    val outline = look.stroke
    val edge = look.stickerEdge()
    val side = look.up(size)
    StickerFrame(
        fill = fill,
        corner = 8.dp,
        modifier = modifier
            .size(side)
            .clearAndSetSemantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier.size(width = side - outline * 2, height = side - outline - edge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(side / 2))
        }
    }
}

// ── Previews ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@StatPreviews
@Composable
private fun StickerPreview() = StatShowcase {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Sticker("3", StickerKind.STREAK, icon = Icons.Rounded.LocalFireDepartment, caption = statSample("Win streak", "Zmage zapored"))
        Sticker("61", StickerKind.GOLD, icon = Icons.Rounded.EmojiEvents, caption = statSample("Course record", "Rekord igrišča"))
        Sticker(statSample("Jesse owes 3", "Jesse dolguje 3"), StickerKind.BEER, icon = Icons.Rounded.SportsBar, caption = statSample("Beer ledger", "Pivski dolg"))
        Sticker(statSample("Bodo is 2 back", "Bodo zaostaja za 2"), StickerKind.BELT, icon = Icons.Rounded.WorkspacePremium)
        Sticker(statSample("First ace", "Prvi as"), StickerKind.NEUTRAL, icon = Icons.Rounded.Star)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        StickerBadge(Icons.Rounded.LocalFireDepartment, StickerKind.STREAK)
        StickerBadge(Icons.Rounded.EmojiEvents, StickerKind.GOLD)
        StickerBadge(Icons.Rounded.SportsBar, StickerKind.BEER)
        StickerBadge(Icons.Rounded.WorkspacePremium, StickerKind.BELT)
        StickerBadge(Icons.Rounded.Star, StickerKind.NEUTRAL)
    }
}
