package com.discgolf.ljubljana.ui.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.BentoGrid
import com.discgolf.ljubljana.ui.components.ds.BentoTile
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.Segment
import com.discgolf.ljubljana.ui.components.ds.SegmentedChoice
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// ── Rounds ──────────────────────────────────────────────────────────────────

/** One round in the list: the day, the winner and score, the news it made, the winner's card. */
data class RoundRowUi(
    val gameId: Long,
    val day: String,
    val weekday: String,
    val winner: String,
    val total: Int,
    val relPar: Int,
    val players: Int,
    val isNew: Boolean,
    val record: Boolean,
    val headline: String?,
    val winnerDiffs: List<Int>,
)

data class MonthUi(val title: String, val rounds: List<RoundRowUi>)

fun LazyListScope.roundsTab(
    months: List<MonthUi>,
    newCount: Int,
    onMarkSeen: () -> Unit,
    onRound: (Long) -> Unit,
) {
    if (newCount > 0) item(key = "new") {
        val scheme = MaterialTheme.colorScheme
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(scheme.primaryContainer).padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Text(S.newSince(newCount), style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = scheme.onPrimaryContainer, modifier = Modifier.weight(1f))
            TonalButton(S.markSeen, icon = AppIcons.Check, onClick = onMarkSeen)
        }
    }
    item(key = "legend") { DotLegend() }
    if (months.isEmpty()) item(key = "none") { DsCard { CardCaption(S.noRoundsSeason) } }
    months.forEach { m ->
        item(key = "m:" + m.title) {
            CardCaption(m.title, Modifier.semantics { heading() })
        }
        item(key = "c:" + m.title) {
            DsCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
                m.rounds.forEachIndexed { i, r ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    RoundRow(r, onRound)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoundRow(r: RoundRowUi, onRound: (Long) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onRound(r.gameId) }
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(r.day, style = NumberStyles.tile.copy(fontSize = 24.sp, lineHeight = 26.sp), color = scheme.onSurface)
            Text(r.weekday, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = scheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(r.winner, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = scheme.onSurface)
                Text("${r.total} ${Fmt.relPar(r.relPar)}", style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp), color = scheme.onSurface)
                if (r.isNew) Chip(S.newChip, scheme.primaryContainer, scheme.onPrimaryContainer)
                if (r.record) Chip(S.recordChip, DgTheme.accents.gold, DgTheme.accents.onGold)
            }
            CardCaption(S.playersCount(r.players))
            r.headline?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), color = scheme.onSurface) }
            if (r.winnerDiffs.isNotEmpty()) WinnerDots(r.winnerDiffs)
        }
    }
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color) {
    Text(text, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg,
        modifier = Modifier.background(bg, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
}

/** The winner's card as small marks: circle birdie, dot par, square bogey, filled square double+. */
@Composable
private fun WinnerDots(diffs: List<Int>) {
    Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        diffs.forEach { d -> ScoreDot(d) }
    }
}

@Composable
private fun ScoreDot(diff: Int, size: androidx.compose.ui.unit.Dp = 10.dp) {
    val scores = DgTheme.scores
    val scheme = MaterialTheme.colorScheme
    when {
        diff < 0 -> Box(Modifier.size(size).clip(CircleShape).background(scores.birdie))
        diff == 0 -> Box(Modifier.size(size).clip(CircleShape).background(scheme.outlineVariant))
        diff == 1 -> Box(Modifier.size(size).clip(RoundedCornerShape(2.dp)).background(scores.bogey))
        else -> Box(Modifier.size(size).clip(RoundedCornerShape(2.dp)).background(scores.double))
    }
}

@Composable
private fun DotLegend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        CardCaption(S.winnersCard)
        listOf(-1 to S.birdie, 0 to S.par, 1 to S.bogey, 2 to com.discgolf.ljubljana.ui.components.ds.ScoreStrings.legendDouble).forEach { (d, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ScoreDot(d)
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ── Courses ─────────────────────────────────────────────────────────────────

data class RecordUi(val label: String, val value: String, val holder: String, val date: String)

data class HoleRowUi(val number: Int, val par: Int, val meters: Int, val avg: Float, val vsPar: Float, val birdieRate: Float, val king: String?)

enum class HoleSort { NUMBER, HARDEST, EASIEST }

data class CourseUi(
    val courses: List<Pair<String, String>>,
    val selectedId: String,
    val name: String,
    val line: String,
    val home: Boolean,
    val rounds: Int,
    val cards: Int,
    val avgCard: Float?,
    val avgVsPar: Float?,
    val aces: Int,
    val records: List<RecordUi>,
    val holes: List<HoleRowUi>,
)

fun LazyListScope.coursesTab(
    ui: CourseUi?,
    sort: HoleSort,
    selectedHole: Int?,
    intel: String?,
    onCourse: (String) -> Unit,
    onSort: (HoleSort) -> Unit,
    onHole: (Int) -> Unit,
) {
    if (ui == null) { item(key = "none") { DsCard { CardCaption(S.noCourseStats) } }; return }
    if (ui.courses.size > 1) item(key = "pick") {
        SegmentedChoice(
            options = ui.courses.map { Segment(it.second) },
            selected = ui.courses.indexOfFirst { it.first == ui.selectedId }.coerceAtLeast(0),
            onSelect = { onCourse(ui.courses[it].first) },
        )
    }
    item(key = "course") {
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                CardTitle(ui.name, Modifier.weight(1f).semantics { heading() })
                if (ui.home) Chip(S.homeCourse, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
            CardCaption(ui.line)
        }
    }
    item(key = "tiles") {
        BentoGrid(Modifier.fillMaxWidth()) {
            item { BentoTile(S.tabRounds, ui.rounds.toString()) }
            item { BentoTile(S.cards, ui.cards.toString()) }
            item { BentoTile(S.averageCard, ui.avgCard?.let { Fmt.decimal(it, 1) } ?: "–", sub = ui.avgVsPar?.let { Fmt.signed(it, 1) }) }
            item { BentoTile(S.acesLabel2, ui.aces.toString(), icon = AppIcons.Star, iconKind = StickerKind.GOLD) }
        }
    }
    if (ui.records.isNotEmpty()) item(key = "records") {
        DsCard(contentPadding = PaddingValues(vertical = Space.m), verticalArrangement = Arrangement.Top) {
            CardTitle(S.courseRecords, Modifier.padding(horizontal = Space.l).semantics { heading() })
            ui.records.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = Space.l))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) {}.padding(horizontal = Space.l, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    CardCaption(r.label, Modifier.weight(1f))
                    Text(r.value, style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp), color = MaterialTheme.colorScheme.onSurface)
                    Column(Modifier.width(96.dp), horizontalAlignment = Alignment.End) {
                        Text(r.holder, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (r.date.isNotBlank()) Text(r.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    item(key = "holesHead") {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            CardTitle(S.holeByHole, Modifier.semantics { heading() })
            SegmentedChoice(
                options = listOf(Segment(S.byNumber), Segment(S.hardest), Segment(S.easiest)),
                selected = sort.ordinal,
                onSelect = { onSort(HoleSort.entries[it]) },
            )
        }
    }
    item(key = "holes") {
        val rows = when (sort) {
            HoleSort.NUMBER -> ui.holes
            HoleSort.HARDEST -> ui.holes.sortedByDescending { it.vsPar }
            HoleSort.EASIEST -> ui.holes.sortedBy { it.vsPar }
        }
        DsCard(contentPadding = PaddingValues(vertical = Space.s), verticalArrangement = Arrangement.Top) {
            HoleHeader()
            rows.forEach { h ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                HoleLine(h, selected = h.number == selectedHole, onClick = { onHole(h.number) })
                if (h.number == selectedHole && intel != null) {
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = Space.l, vertical = Space.s)) {
                        CardCaption(S.holeIntelOnTee)
                        Text(intel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun HoleHeader() {
    val style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
    val c = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.xs).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Text("#", style = style, color = c, modifier = Modifier.width(24.dp))
        Text("PAR", style = style, color = c, modifier = Modifier.width(32.dp))
        Text("M", style = style, color = c, modifier = Modifier.width(36.dp))
        Text(S.colAvg, style = style, color = c, modifier = Modifier.width(40.dp))
        Text("±PAR", style = style, color = c, modifier = Modifier.width(48.dp))
        Text(S.colBirdie, style = style, color = c, modifier = Modifier.width(48.dp))
        Text(S.colKing, style = style, color = c, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun HoleLine(h: HoleRowUi, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val scores = DgTheme.scores
    val num = NumberStyles.inline.copy(fontSize = 15.sp)
    val vsColor = when {
        h.vsPar < 0f -> scores.birdie
        h.vsPar < 0.5f -> scheme.onSurface
        h.vsPar < 1f -> scores.bogey
        else -> scores.double
    }
    val pct = "${(h.birdieRate * 100).toInt()}%"
    val spoken = S.holeSpoken(h.number, h.par, Fmt.decimal(h.avg, 2), Fmt.signed(h.vsPar, 2), pct, h.king)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (selected) scheme.surfaceContainerHigh else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = Space.l, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Text(h.number.toString(), style = num.copy(fontWeight = FontWeight.Bold), color = scheme.onSurface, modifier = Modifier.width(24.dp))
        Text(h.par.toString(), style = num, color = scheme.onSurfaceVariant, modifier = Modifier.width(32.dp))
        Text(if (h.meters > 0) h.meters.toString() else "–", style = num, color = scheme.onSurfaceVariant, modifier = Modifier.width(36.dp))
        Text(Fmt.decimal(h.avg, 2), style = num.copy(fontWeight = FontWeight.Bold), color = scheme.onSurface, modifier = Modifier.width(40.dp))
        Text(Fmt.signed(h.vsPar, 2), style = num.copy(fontWeight = FontWeight.Bold), color = vsColor, modifier = Modifier.width(48.dp))
        Text(pct, style = num, color = scheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
        Text(h.king ?: "–", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

