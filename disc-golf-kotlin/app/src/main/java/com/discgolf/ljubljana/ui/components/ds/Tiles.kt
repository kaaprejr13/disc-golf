package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// The Home dashboard's "bento": small stat tiles, one wide hero tile, and a two-column grid
// that lays them out. White tiles with a 1 dp hairline by day, raised surfaces at night,
// radius 20 (Home-Light / Home-Dark).

// ── Frame ───────────────────────────────────────────────────────────────────

/**
 * The tile surface. With [onClick] the whole tile is one button; without it the tile is still
 * one TalkBack node. [contentDescription] replaces what TalkBack would assemble from the text,
 * for tiles whose numbers need words ("DGR 1.14, season average, Great").
 */
@Composable
private fun TileFrame(
    modifier: Modifier,
    onClick: (() -> Unit)?,
    contentDescription: String?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val look = statLook()
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    // A description replaces the merged text, so it must sit outside (left of) clickable and
    // carry the click action itself.
    val described = if (contentDescription == null) Modifier else Modifier.clearAndSetSemantics {
        this.contentDescription = contentDescription
        if (onClick != null) {
            role = Role.Button
            onClick { onClick(); true }
        }
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (look == StatLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .then(if (look.frame > 0.dp) Modifier.border(look.frame, scheme.outlineVariant, shape) else Modifier)
            .then(described)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.semantics(mergeDescendants = true) {}
            )
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s),
        content = content,
    )
}

/** Tile values: Barlow by day (30 sp), condensed at night, 10 % up in Sun. */
@Composable
@ReadOnlyComposable
private fun tileValueStyle(look: StatLook): TextStyle =
    look.numbers(NumberStyles.tile.copy(fontSize = look.up(30.sp), lineHeight = look.up(32.sp)))

@Composable
@ReadOnlyComposable
private fun tileSubStyle(look: StatLook): TextStyle =
    MaterialTheme.typography.bodySmall.copy(fontSize = look.up(13.sp), lineHeight = look.up(16.sp), fontWeight = FontWeight.SemiBold)

// ── BentoTile ───────────────────────────────────────────────────────────────

/**
 * A small stat tile: [label] over a big [value], an optional [sub] line, and an optional
 * [icon] as a sticker badge in the [iconKind] currency (decorative: the label says it).
 * [valueColor] must keep 4.5:1 on the tile (the score hues and a darkened beer amber do).
 */
@Composable
fun BentoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    valueColor: Color? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    iconKind: StickerKind = StickerKind.NEUTRAL,
    contentDescription: String? = null,
) {
    val look = statLook()
    val scheme = MaterialTheme.colorScheme
    TileFrame(modifier, onClick, contentDescription) {
        StatText(label, statLabelStyle(look), color = scheme.onSurfaceVariant, caps = look.caps, maxLines = 2)
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(value, style = tileValueStyle(look), color = valueColor ?: scheme.onSurface)
                if (sub != null) Text(sub, style = tileSubStyle(look), color = scheme.onSurfaceVariant)
            }
            if (icon != null) StickerBadge(icon, iconKind)
        }
    }
}

// ── HeroTile ────────────────────────────────────────────────────────────────

/**
 * The wide tile with the one big number (Home's season DGR): [label] and an optional [detail]
 * ("· season avg"), the value in [NumberStyles.hero] with an optional [badge] beside it (a band
 * chip, a [RatingPill]), an optional trend line ([sub], [subIcon]) and, on the right, an
 * optional [sparkline] slot (128 × 52 dp) with its [sparklineCaption]. A chevron shows when the
 * tile opens something. At large font scales the sparkline moves under the number.
 *
 * The tile's row is measured with IntrinsicSize.Min so both sides share one height: [badge] and
 * [sparkline] must not use SubcomposeLayout (BoxWithConstraints, LazyRow, Scorecard), which
 * can't answer intrinsic measurements and throws.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    badge: (@Composable () -> Unit)? = null,
    sub: String? = null,
    subColor: Color? = null,
    subIcon: ImageVector? = null,
    valueColor: Color? = null,
    sparkline: (@Composable () -> Unit)? = null,
    sparklineCaption: String? = null,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
) {
    val look = statLook()
    val scheme = MaterialTheme.colorScheme
    val stacked = LocalDensity.current.fontScale > 1.3f
    val hasSide = sparkline != null || sparklineCaption != null || onClick != null

    val main: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                StatText(label, statLabelStyle(look), color = scheme.onSurfaceVariant, caps = look.caps)
                if (detail != null) {
                    StatText(
                        "· $detail",
                        statLabelStyle(look).copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurfaceVariant,
                        caps = look.caps,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            // A flow, not a row: on a narrow phone the badge drops under the number instead of
            // being squeezed into the leftover width (where "1.14" would break into "1.1").
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalArrangement = Arrangement.spacedBy(Space.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    value,
                    style = look.numbers(NumberStyles.hero.copy(fontSize = look.up(56.sp), lineHeight = look.up(56.sp))),
                    color = valueColor ?: scheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                )
                badge?.invoke()
            }
            if (sub != null) {
                val tint = subColor ?: scheme.primary
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    if (subIcon != null) Icon(subIcon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    Text(sub, style = MaterialTheme.typography.labelLarge.copy(fontSize = look.up(14.sp)), color = tint)
                }
            }
        }
    }

    val side: @Composable (Modifier, Alignment.Horizontal) -> Unit = { mod, align ->
        Column(
            modifier = mod,
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
        ) {
            if (onClick != null && !stacked) {
                Icon(AppIcons.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.weight(1f))
            }
            if (sparkline != null) Box(Modifier.size(128.dp, 52.dp)) { sparkline() }
            if (sparklineCaption != null) {
                Text(sparklineCaption, style = tileSubStyle(look).copy(fontSize = look.up(12.sp)), color = scheme.onSurfaceVariant)
            }
        }
    }

    TileFrame(modifier, onClick, contentDescription) {
        if (stacked || !hasSide) {
            main(Modifier.fillMaxWidth())
            if (hasSide) side(Modifier, Alignment.Start)
        } else {
            Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                main(Modifier.weight(1f))
                side(Modifier.fillMaxHeight(), Alignment.End)
            }
        }
    }
}

/**
 * The hero tile's trend line: last points joined, a dashed [baseline] (e.g. DGR 1.00) and the
 * latest point ringed. Decorative: the tile's description carries the numbers.
 */
@Composable
fun TileSparkline(values: List<Float>, modifier: Modifier = Modifier, baseline: Float? = null) {
    if (values.size < 2) return
    val line = MaterialTheme.colorScheme.primary
    val guide = MaterialTheme.colorScheme.outline
    val ring = if (statLook() == StatLook.DAYLIGHT) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainer
    Canvas(modifier.fillMaxWidth().fillMaxHeight().clearAndSetSemantics { }) {
        val all = if (baseline != null) values + baseline else values
        val lo = all.min()
        val range = (all.max() - lo).coerceAtLeast(0.01f)
        val pad = 6.dp.toPx()
        fun x(i: Int) = pad + (size.width - 2 * pad) * i / (values.size - 1)
        fun y(v: Float) = pad + (size.height - 2 * pad) * (1f - (v - lo) / range)
        if (baseline != null) {
            drawLine(
                guide, Offset(0f, y(baseline)), Offset(size.width, y(baseline)), strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())),
            )
        }
        val path = Path().apply {
            moveTo(x(0), y(values[0]))
            for (i in 1 until values.size) lineTo(x(i), y(values[i]))
        }
        drawPath(path, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val end = Offset(x(values.size - 1), y(values.last()))
        drawCircle(ring, radius = 6.dp.toPx(), center = end)
        drawCircle(line, radius = 4.dp.toPx(), center = end)
    }
}

// ── BentoGrid ───────────────────────────────────────────────────────────────

/** Items of a [BentoGrid], in order. */
class BentoGridScope internal constructor() {
    internal val spans = mutableListOf<Int>()
    internal val contents = mutableListOf<@Composable () -> Unit>()

    /** A tile one column wide, or the full width with [span] = 2. */
    fun item(span: Int = 1, content: @Composable () -> Unit) {
        require(span in 1..2) { "BentoGrid has two columns; span must be 1 or 2, was $span" }
        spans += span
        contents += content
    }
}

/**
 * Packs items into rows of a two-column grid, keeping their order: two half tiles share a row,
 * a wide tile takes its own, and a half tile left alone (before a wide one, or last) keeps half
 * the width. Returns item indices per row.
 */
internal fun packBentoRows(spans: List<Int>): List<List<Int>> {
    val rows = mutableListOf<List<Int>>()
    var pending: Int? = null
    spans.forEachIndexed { i, span ->
        if (span >= 2) {
            pending?.let { rows += listOf(it); pending = null }
            rows += listOf(i)
        } else {
            val first = pending
            if (first == null) pending = i else { rows += listOf(first, i); pending = null }
        }
    }
    pending?.let { rows += listOf(it) }
    return rows
}

/**
 * A two-column tile grid with 8 dp gaps. Tiles sharing a row stretch to the taller one's height,
 * so a row never looks ragged; each item's content should fill the space it is given (the grid
 * hands it a fixed width and a minimum height).
 *
 * Rows are measured with IntrinsicSize.Min to find that height, so an item must not contain
 * SubcomposeLayout (BoxWithConstraints, LazyRow, Scorecard): it can't answer intrinsic
 * measurements and throws at runtime.
 */
@Composable
fun BentoGrid(modifier: Modifier = Modifier, content: BentoGridScope.() -> Unit) {
    val scope = BentoGridScope().apply(content)
    val rows = packBentoRows(scope.spans)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                row.forEach { index ->
                    key(index) {
                        Box(
                            modifier = Modifier.weight(scope.spans[index].toFloat()).fillMaxHeight(),
                            propagateMinConstraints = true,
                        ) { scope.contents[index]() }
                    }
                }
                if (row.size == 1 && scope.spans[row[0]] == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ── Previews ────────────────────────────────────────────────────────────────

@StatPreviews
@Composable
private fun BentoPreview() = StatShowcase {
    BentoGrid {
        item(span = 2) {
            HeroTile(
                label = "DGR",
                detail = statSample("season avg", "povprečje sezone"),
                value = ScoreStrings.ratingText(1.14f),
                badge = { RatingPill(1.14f) },
                sub = statSample("+0.06 form", "+0,06 forma"),
                subIcon = AppIcons.TrendUp,
                sparkline = { TileSparkline(listOf(1.02f, 1.07f, 0.98f, 1.10f, 1.05f, 1.16f, 1.09f, 1.21f), baseline = 1.0f) },
                sparklineCaption = statSample("Last 8 rounds", "Zadnjih 8 krogov"),
                onClick = {},
                contentDescription = statSample(
                    "DGR 1.14, season average, Great, plus 0.06 form. Open profile",
                    "DGR 1,14, povprečje sezone, Odlično, forma plus 0,06. Odpri profil",
                ),
            )
        }
        item {
            BentoTile(
                statSample("Win streak", "Zmage zapored"), "3", sub = statSample("wins in a row", "zmage zapored"),
                icon = AppIcons.Flame, iconKind = StickerKind.STREAK, onClick = {},
            )
        }
        item {
            BentoTile(
                "vs Bodo", "4–1", sub = statSample("Belt holder", "Imetnik pasu"),
                icon = AppIcons.Belt, iconKind = StickerKind.BELT, onClick = {},
            )
        }
        item {
            BentoTile(
                statSample("Course record", "Rekord igrišča"), "61", sub = "(+3) · 18 Apr",
                icon = AppIcons.Trophy, iconKind = StickerKind.GOLD,
            )
        }
        item {
            BentoTile(
                statSample("Beers owed", "Dolžna piva"), "3", sub = statSample("Jesse owes you", "Jesse ti dolguje"),
                icon = AppIcons.Beer, iconKind = StickerKind.BEER,
            )
        }
        item { BentoTile(statSample("Rounds", "Krogi"), "12", sub = statSample("this season", "to sezono")) }
    }
}
