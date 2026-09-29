package com.discgolf.ljubljana.ui.components.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.ui.theme.formatRelPar

// The broadcast scorecard (Hole-Scorecard): an ink header band with the course's hole numbers,
// a PAR row, zebra player rows where every score is a ScoreGlyph, and a TOT column with the
// total against par. Names and totals stay pinned while the holes scroll.

/** One player's line: [scores] by hole index, null = not played yet. */
@Immutable
data class ScorecardRow(val name: String, val scores: List<Int?>)

/** A cell by row index and hole index (into the holes list, not the hole number). */
@Immutable
data class ScorecardCell(val row: Int, val hole: Int)

// ── Logic (JVM-tested) ──────────────────────────────────────────────────────

/** A row's strokes and score against par over the holes it has played. */
internal data class ScorecardTotal(val strokes: Int, val vsPar: Int, val played: Int)

internal fun scorecardTotal(holes: List<HoleData>, scores: List<Int?>): ScorecardTotal {
    var strokes = 0
    var par = 0
    var played = 0
    holes.forEachIndexed { i, hole ->
        val s = scores.getOrNull(i) ?: return@forEachIndexed
        strokes += s
        par += hole.par
        played++
    }
    return ScorecardTotal(strokes, strokes - par, played)
}

/**
 * What a score cell says: player, the course's own hole number (never the index, so a back-nine
 * start reads "hole 10"), par, the score, and whether it is the hole being played.
 */
internal fun scorecardCellDescription(
    holes: List<HoleData>,
    rows: List<ScorecardRow>,
    rowIndex: Int,
    holeIndex: Int,
    currentHoleIndex: Int?,
): String {
    val hole = holes[holeIndex]
    return ScoreStrings.cellDescription(
        name = rows[rowIndex].name,
        holeNumber = hole.number,
        par = hole.par,
        score = rows[rowIndex].scores.getOrNull(holeIndex),
        current = holeIndex == currentHoleIndex,
    )
}

/**
 * Rows that lead: best against par among rows with a score. Against par, not strokes, so a
 * player a hole behind isn't "leading" on fewer throws. Nobody leads a one-player card, an
 * empty one, or one where everyone is level.
 */
internal fun scorecardLeaders(totals: List<ScorecardTotal>): Set<Int> {
    if (totals.size < 2) return emptySet()
    val scored = totals.withIndex().filter { it.value.played > 0 }
    if (scored.isEmpty()) return emptySet()
    val best = scored.minOf { it.value.vsPar }
    val leaders = scored.filter { it.value.vsPar == best }.map { it.index }.toSet()
    return if (leaders.size == totals.size) emptySet() else leaders
}

// ── Look ────────────────────────────────────────────────────────────────────

private data class CardColors(
    val headerBg: Color, val headerFg: Color,
    val parBg: Color, val parFg: Color,
    val rowA: Color, val rowB: Color,
    val ink: Color, val muted: Color,
    val glyphFill: Color,
)

/** Daylight: ink band, white/stone zebra (as drawn). Neon and Sun: raised surfaces, same order. */
@Composable
@ReadOnlyComposable
private fun cardColors(look: StatLook): CardColors {
    val s = MaterialTheme.colorScheme
    return if (look == StatLook.DAYLIGHT) CardColors(
        headerBg = DgTheme.accents.ink, headerFg = Color.White,
        parBg = s.surfaceContainerHigh, parFg = s.onSurfaceVariant,
        rowA = s.surfaceContainerLowest, rowB = s.surfaceContainer,
        ink = s.onSurface, muted = s.onSurfaceVariant,
        glyphFill = s.surfaceContainerLowest,
    ) else CardColors(
        headerBg = s.surfaceContainerHighest, headerFg = s.onSurface,
        parBg = s.surfaceContainerHigh, parFg = s.onSurfaceVariant,
        rowA = s.surfaceContainerLow, rowB = s.surfaceContainer,
        ink = s.onSurface, muted = s.onSurfaceVariant,
        glyphFill = Color.Unspecified,
    )
}

/**
 * Sizes, scaled with the font (capped at 1.5×) so large text still fits its cells. Editable
 * cells are full 48 dp touch targets; read-only ones may be as narrow as 28 dp.
 */
private class CardDims(fontScale: Float, editable: Boolean, look: StatLook) {
    private val k = fontScale.coerceIn(1f, 1.5f)
    val nameW = 56.dp * k
    val totW = 44.dp * k
    val headerH = 36.dp * k
    val parH = 32.dp * k
    val rowH = maxOf(48.dp, 48.dp * k)
    val cellMin = if (editable) maxOf(48.dp, 30.dp * k) else 28.dp * k
    val glyph = look.up(24.dp) * k
}

// ── Scorecard ───────────────────────────────────────────────────────────────

/**
 * The broadcast scorecard. Hole labels are `holes[i].number`, never `i + 1` (courses can start
 * anywhere, and layouts change). [currentHoleIndex] gets the call-to-action colour in the
 * header and a frame down its column. When the holes don't fit the width (18 holes, or any
 * editable card on a phone) they scroll sideways with names and totals pinned, and the current
 * hole is scrolled into view.
 *
 * With [onCellClick] every cell is a 48 dp button (row index, hole index) and [selectedCell]
 * marks the one being edited. TalkBack reads a summary, then the standings (name, total, vs
 * par, leader), then each cell in full ("Aleks, hole 3, par 3: 4, bogey").
 */
@Composable
fun Scorecard(
    holes: List<HoleData>,
    rows: List<ScorecardRow>,
    modifier: Modifier = Modifier,
    currentHoleIndex: Int? = null,
    onCellClick: ((row: Int, hole: Int) -> Unit)? = null,
    selectedCell: ScorecardCell? = null,
) {
    val look = statLook()
    val scheme = MaterialTheme.colorScheme
    val colors = cardColors(look)
    val dims = CardDims(LocalDensity.current.fontScale, onCellClick != null, look)
    val totals = remember(holes, rows) { rows.map { scorecardTotal(holes, it.scores) } }
    val leaders = remember(totals) { scorecardLeaders(totals) }
    val parTotal = holes.sumOf { it.par }
    val shape = MaterialTheme.shapes.small
    val frame = if (look.frame > 0.dp) look.frame else 1.dp
    val scroll = rememberScrollState()

    BoxWithConstraints(modifier) {
        val bounded = constraints.hasBoundedWidth
        val viewport = if (bounded) maxWidth - dims.nameW - dims.totW - frame * 2 else Dp.Infinity
        val fits = holes.isNotEmpty() && bounded && viewport >= dims.cellMin * holes.size
        val cellW = if (fits) viewport / holes.size else dims.cellMin
        val holesWidth = if (bounded) viewport.coerceAtLeast(0.dp) else cellW * holes.size

        if (!fits && currentHoleIndex != null && currentHoleIndex in holes.indices) {
            val density = LocalDensity.current
            LaunchedEffect(currentHoleIndex, cellW, holesWidth) {
                val cell = with(density) { cellW.toPx() }
                val view = with(density) { holesWidth.toPx() }
                val target = (cell * currentHoleIndex - (view - cell) / 2f).toInt()
                scroll.animateScrollTo(target.coerceIn(0, scroll.maxValue.coerceAtLeast(0)))
            }
        }

        Row(
            modifier = Modifier
                .clip(shape)
                .border(frame, scheme.outlineVariant, shape)
                .padding(frame)
                .semantics { isTraversalGroup = true },
        ) {
            // Pinned names; they also carry each row's standing for TalkBack.
            Column(Modifier.width(dims.nameW).semantics { isTraversalGroup = true; traversalIndex = 0f }) {
                val summary = ScoreStrings.scorecardSummary(holes.size, parTotal)
                LabelCell(ScoreStrings.holeHeader, dims.headerH, colors.headerBg, colors.headerFg, look,
                    Modifier.clearAndSetSemantics { contentDescription = summary })
                LabelCell(ScoreStrings.parHeader, dims.parH, colors.parBg, colors.parFg, look, Modifier.clearAndSetSemantics { })
                rows.forEachIndexed { r, row ->
                    val t = totals[r]
                    val standing = ScoreStrings.totalDescription(row.name, t.strokes, t.vsPar, t.played, r in leaders)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dims.rowH)
                            .background(if (r % 2 == 0) colors.rowA else colors.rowB)
                            .clearAndSetSemantics { contentDescription = standing }
                            .padding(start = 10.dp, end = Space.xs),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            row.name,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = look.up(14.sp)),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Holes: scroll when they don't fit.
            Row(
                Modifier
                    .width(holesWidth)
                    .horizontalScroll(scroll, enabled = !fits)
                    .semantics { isTraversalGroup = true; traversalIndex = 1f },
            ) {
                holes.forEachIndexed { h, _ ->
                    HoleColumn(
                        holeIndex = h,
                        holes = holes,
                        rows = rows,
                        current = h == currentHoleIndex,
                        width = cellW,
                        dims = dims,
                        colors = colors,
                        look = look,
                        onCellClick = onCellClick,
                        selectedCell = selectedCell,
                    )
                }
            }

            // Pinned totals (TalkBack already heard them with the names).
            Column(Modifier.width(dims.totW).clearAndSetSemantics { }) {
                LabelCell(ScoreStrings.totalHeader, dims.headerH, colors.headerBg, colors.headerFg, look, Modifier, center = true)
                Box(Modifier.fillMaxWidth().height(dims.parH).background(colors.parBg), contentAlignment = Alignment.Center) {
                    Text(parTotal.toString(), style = cellNumberStyle(look, FontWeight.SemiBold), color = colors.parFg, maxLines = 1)
                }
                rows.indices.forEach { r -> TotalCell(totals[r], r in leaders, if (r % 2 == 0) colors.rowA else colors.rowB, dims, colors, look) }
            }
        }
    }
}

/** Numbers in header, par and cells: Barlow 15 sp (condensed at night, 10 % up in Sun). */
private fun cellNumberStyle(look: StatLook, weight: FontWeight): TextStyle =
    look.numbers(NumberStyles.inline.copy(fontSize = look.up(15.sp), lineHeight = look.up(18.sp), fontWeight = weight))

/** HOLE / PAR / TOT: Manrope 800 caps, shrinking to fit the column (Slovene labels run long). */
@Composable
private fun LabelCell(
    text: String,
    height: Dp,
    background: Color,
    color: Color,
    look: StatLook,
    modifier: Modifier,
    center: Boolean = false,
) {
    val style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = look.up(13.sp), color = color)
    else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.06.em, color = color)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(background)
            .padding(start = if (center) 2.dp else 10.dp, end = 2.dp),
        contentAlignment = if (center) Alignment.Center else Alignment.CenterStart,
    ) {
        // Never wrap: at 200 % text a long label would otherwise break mid-word ("SKUPA" + "J")
        // and maxLines would hide the rest. It shrinks first, then ends in "…" if it must.
        BasicText(
            text = text.uppercase(),
            style = style,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        )
    }
}

@Composable
private fun HoleColumn(
    holeIndex: Int,
    holes: List<HoleData>,
    rows: List<ScorecardRow>,
    current: Boolean,
    width: Dp,
    dims: CardDims,
    colors: CardColors,
    look: StatLook,
    onCellClick: ((row: Int, hole: Int) -> Unit)?,
    selectedCell: ScorecardCell?,
) {
    val hole = holes[holeIndex]
    val accents = DgTheme.accents
    val frameColor = accents.cta
    Column(
        Modifier
            .width(width)
            .drawWithContent {
                drawContent()
                if (current) {
                    // Frame the column under the header: both sides and the bottom.
                    val w = 2.dp.toPx()
                    val top = dims.headerH.toPx()
                    val h = size.height - top
                    drawRect(frameColor, Offset(0f, top), Size(w, h))
                    drawRect(frameColor, Offset(size.width - w, top), Size(w, h))
                    drawRect(frameColor, Offset(0f, size.height - w), Size(size.width, w))
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(dims.headerH)
                .background(if (current) accents.cta else colors.headerBg)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(hole.number.toString(), style = cellNumberStyle(look, FontWeight.Bold), color = if (current) accents.onCta else colors.headerFg, maxLines = 1)
        }
        Box(
            Modifier.fillMaxWidth().height(dims.parH).background(colors.parBg).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(hole.par.toString(), style = cellNumberStyle(look, FontWeight.SemiBold), color = colors.parFg, maxLines = 1)
        }
        rows.forEachIndexed { r, row ->
            ScoreCell(
                row = r,
                holeIndex = holeIndex,
                description = scorecardCellDescription(holes, rows, r, holeIndex, if (current) holeIndex else null),
                hole = hole,
                score = row.scores.getOrNull(holeIndex),
                background = if (r % 2 == 0) colors.rowA else colors.rowB,
                selected = selectedCell == ScorecardCell(r, holeIndex),
                dims = dims,
                colors = colors,
                look = look,
                onCellClick = onCellClick,
            )
        }
    }
}

@Composable
private fun ScoreCell(
    row: Int,
    holeIndex: Int,
    description: String,
    hole: HoleData,
    score: Int?,
    background: Color,
    selected: Boolean,
    dims: CardDims,
    colors: CardColors,
    look: StatLook,
    onCellClick: ((row: Int, hole: Int) -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val editLabel = ScoreStrings.editScore
    val selectedShape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(dims.rowH)
            .background(background)
            // Our own words replace the glyph's and the click's; so this sits left of clickable.
            .clearAndSetSemantics {
                contentDescription = description
                if (onCellClick != null) {
                    role = Role.Button
                    this.selected = selected
                    onClick(label = editLabel) { onCellClick(row, holeIndex); true }
                }
            }
            .then(if (onCellClick != null) Modifier.clickable { onCellClick(row, holeIndex) } else Modifier)
            .then(
                if (selected) Modifier
                    .padding(2.dp)
                    .clip(selectedShape)
                    .background(scheme.primaryContainer)
                    .border(2.dp, scheme.primary, selectedShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (score == null) {
            Text("–", style = cellNumberStyle(look, FontWeight.Bold), color = colors.muted, maxLines = 1)
        } else {
            ScoreGlyphVisual(
                score = score,
                par = hole.par,
                size = dims.glyph,
                style = cellNumberStyle(look, FontWeight.Bold),
                fill = colors.glyphFill,
            )
        }
    }
}

/** Strokes over vs par; the leader's cell is gold (and TalkBack says "leader"). */
@Composable
private fun TotalCell(total: ScorecardTotal, leader: Boolean, background: Color, dims: CardDims, colors: CardColors, look: StatLook) {
    val accents = DgTheme.accents
    val ink = if (leader) accents.onGold else colors.ink
    val sub = if (leader) accents.onGold else colors.muted
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(dims.rowH)
            .background(if (leader) accents.gold else background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        if (total.played == 0) {
            Text("–", style = cellNumberStyle(look, FontWeight.Bold), color = colors.muted, maxLines = 1)
        } else {
            Text(
                total.strokes.toString(),
                style = look.numbers(NumberStyles.inline.copy(fontSize = look.up(18.sp), lineHeight = look.up(18.sp), fontWeight = FontWeight.Bold)),
                color = ink,
                maxLines = 1,
            )
            Text(
                formatRelPar(total.vsPar),
                style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = look.up(12.sp), lineHeight = look.up(12.sp)),
                color = sub,
                maxLines = 1,
            )
        }
    }
}

// ── Legend ──────────────────────────────────────────────────────────────────

/** The notation key under a scorecard: Eagle+, Birdie, Bogey, Double+ (par has no shape). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreLegend(modifier: Modifier = Modifier) {
    val scores = DgTheme.scores
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        LegendItem(ScoreNotation.DOUBLE_CIRCLE, scores.eagle, ScoreStrings.legendEagle)
        LegendItem(ScoreNotation.CIRCLE, scores.birdie, ScoreStrings.legendBirdie)
        LegendItem(ScoreNotation.SQUARE, scores.bogey, ScoreStrings.legendBogey)
        LegendItem(ScoreNotation.DOUBLE_SQUARE, scores.double, ScoreStrings.legendDouble)
    }
}

@Composable
private fun LegendItem(notation: ScoreNotation, color: Color, label: String) {
    val look = statLook()
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Box(
            Modifier
                .size(look.up(18.dp))
                .drawBehind { drawScoreNotation(notation, color, Color.Transparent, look.stroke.toPx(), ringGap(18.dp).toPx()) }
        )
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = look.up(12.sp)), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ── Previews ────────────────────────────────────────────────────────────────

private val PreviewHoles = listOf(
    3 to 64, 3 to 68, 3 to 73, 3 to 89, 3 to 99, 3 to 49, 3 to 75, 3 to 81, 4 to 148,
    3 to 105, 3 to 68, 3 to 102, 3 to 110, 4 to 195, 3 to 84, 3 to 90, 4 to 149, 4 to 146,
).mapIndexed { i, (par, m) -> HoleData(number = i + 1, par = par, distance = m) }

private val PreviewRows = listOf(
    ScorecardRow("Aleks", listOf(3, 3, 4, 3, 3, 2, 3, 4, null)),
    ScorecardRow("Bodo", listOf(3, 4, 2, 3, 5, 3, 3, 4, null)),
    ScorecardRow("Bert", listOf(4, 3, 3, 4, 3, 3, 3, 4, null)),
    ScorecardRow("Jesse", listOf(4, 6, 4, 5, 4, 3, 4, 4, null)),
)

@StatPreviews
@Composable
private fun ScorecardEditablePreview() = StatShowcase {
    Scorecard(
        holes = PreviewHoles.take(9),
        rows = PreviewRows,
        currentHoleIndex = 8,
        onCellClick = { _, _ -> },
        selectedCell = ScorecardCell(row = 3, hole = 1),
    )
    ScoreLegend(Modifier.fillMaxWidth())
}

@StatPreviews
@Composable
private fun ScorecardFullRoundPreview() = StatShowcase {
    // A back-nine start: hole numbers come from the course, not the index.
    val backNine = PreviewHoles.drop(9) + PreviewHoles.take(9)
    Scorecard(
        holes = backNine,
        rows = PreviewRows.map { r -> r.copy(scores = r.scores.filterNotNull() + r.scores.filterNotNull().reversed() + listOf(3, 4)) },
    )
}

@Preview(name = "Narrow read-only", widthDp = 360, showBackground = true)
@Composable
private fun ScorecardNarrowPreview() = StatShowcase {
    Scorecard(holes = PreviewHoles.take(9), rows = PreviewRows, currentHoleIndex = 8)
}
