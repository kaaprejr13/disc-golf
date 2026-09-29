package com.discgolf.ljubljana.ui.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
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
import com.discgolf.ljubljana.data.LeaderboardMetric
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.RatingPill
import com.discgolf.ljubljana.ui.components.ds.ScoreStrings
import com.discgolf.ljubljana.ui.components.ds.Segment
import com.discgolf.ljubljana.ui.components.ds.SegmentedChoice
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.screens.setup.ScreenTitle
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.StatsTab

// Stats (canvas: Stats-Table, Stats-Rounds, Stats-Courses): the season picker and three views
// in one scrolling page. Stateless pieces; StatsRoute feeds them from the stats engines.

/** One line of the season table. */
data class TableRowUi(
    val rank: Int?,
    val name: String,
    val you: Boolean,
    val best: String,
    val points: String,
    val rounds: Int,
    val wins: Int,
    val dgr: Float,
    val move: Int?,
    val needs: String?,
)

data class TableUi(
    val metric: LeaderboardMetric,
    val arrowsLine: String?,
    val qualified: List<TableRowUi>,
    val unqualified: List<TableRowUi>,
    val minRounds: Int,
    val acePot: Int,
    val championLine: String,
    val championSub: String,
    val wrappedLine: String,
)

/** The page: title, season picker, the three tabs and the chosen tab's content. */
@Composable
fun StatsHub(
    seasonLine: String,
    seasons: List<Int>,
    season: Int,
    onSeason: (Int) -> Unit,
    tab: StatsTab,
    onTab: (StatsTab) -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.xl, bottom = Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        item(key = "head") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScreenTitle(S.stats, dsLook(), Modifier.weight(1f))
                    SeasonPicker(seasons, season, onSeason)
                }
                CardCaption(seasonLine)
            }
        }
        item(key = "tabs") {
            SegmentedChoice(
                options = listOf(Segment(S.tabTable), Segment(S.tabRounds), Segment(S.tabCourses)),
                selected = tab.ordinal,
                onSelect = { onTab(StatsTab.entries[it]) },
            )
        }
        content()
    }
}

@Composable
private fun SeasonPicker(seasons: List<Int>, season: Int, onSeason: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Box {
        Row(
            modifier = Modifier
                .heightIn(min = Space.touch)
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.surfaceContainerHigh)
                .clickable(role = Role.Button, enabled = seasons.size > 1) { open = true }
                .padding(horizontal = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(season.toString(), style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp), color = scheme.onSurface)
            if (seasons.size > 1) Icon(AppIcons.ExpandMore, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            seasons.forEach { y ->
                DropdownMenuItem(text = { Text(y.toString()) }, onClick = { open = false; onSeason(y) })
            }
        }
    }
}

// ── Table ───────────────────────────────────────────────────────────────────

fun LazyListScope.tableTab(
    ui: TableUi,
    onMetric: (LeaderboardMetric) -> Unit,
    onPlayer: (String) -> Unit,
    onBanter: () -> Unit,
    onChampions: () -> Unit,
    onWrapped: () -> Unit,
) {
    item(key = "metric") {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            val metrics = listOf(LeaderboardMetric.POINTS, LeaderboardMetric.AVG_DGR, LeaderboardMetric.WINS)
            SegmentedChoice(
                options = listOf(Segment(S.metricPoints), Segment(S.metricDgr), Segment(S.metricWins)),
                selected = metrics.indexOf(ui.metric),
                onSelect = { onMetric(metrics[it]) },
            )
            ui.arrowsLine?.let { CardCaption(it) }
        }
    }
    item(key = "table") {
        if (ui.qualified.isEmpty() && ui.unqualified.isEmpty()) {
            DsCard { CardCaption(S.noTableYet) }
        } else {
            DsCard(contentPadding = PaddingValues(vertical = Space.s), verticalArrangement = Arrangement.Top) {
                TableHeader()
                ui.qualified.forEach { r ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TableRow(r, onPlayer)
                }
                if (ui.unqualified.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CardCaption(S.needsRounds(ui.minRounds), Modifier.padding(horizontal = Space.l, vertical = Space.s))
                    ui.unqualified.forEach { r ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TableRow(r, onPlayer)
                    }
                }
            }
        }
    }
    item(key = "rules") { CardCaption(S.tableRules) }
    item(key = "banter") {
        LinkCard(S.banterTitle, S.acePotAt(ui.acePot), AppIcons.Beer, StickerKind.BEER, onBanter)
    }
    item(key = "champions") {
        LinkCard(S.championsTitle, "${ui.championLine} · ${ui.championSub}", AppIcons.Trophy, StickerKind.GOLD, onChampions)
    }
    item(key = "wrapped") {
        LinkCard(S.wrappedSoFar, ui.wrappedLine, AppIcons.Sparkle, StickerKind.STREAK, onWrapped)
    }
}

/** Large text drops the rounds and wins columns (the row still reads them). */
@Composable
private fun compactTable(): Boolean = LocalDensity.current.fontScale > 1.3f

@Composable
private fun TableHeader() {
    val compact = compactTable()
    val style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.06.sp)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s).clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Text("#", style = style, color = color, modifier = Modifier.width(24.dp))
        Text(S.colPlayer, style = style, color = color, modifier = Modifier.weight(1f))
        Text(S.colPts, style = style, color = color, modifier = Modifier.widthIn(min = 36.dp))
        if (!compact) {
            Text(S.colRds, style = style, color = color, modifier = Modifier.width(28.dp))
            Text(S.colW, style = style, color = color, modifier = Modifier.width(22.dp))
        }
        Text("DGR", style = style, color = color, modifier = Modifier.widthIn(min = 52.dp))
        Box(Modifier.width(24.dp))
    }
}

@Composable
private fun TableRow(r: TableRowUi, onPlayer: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val compact = compactTable()
    val num = NumberStyles.inline.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold)
    val moveText = when {
        r.move == null || r.move == 0 -> S.noMove
        r.move > 0 -> S.movedUp(r.move)
        else -> S.movedDown(-r.move)
    }
    val spoken = listOfNotNull(
        r.rank?.let { ScoreStrings.rankDescription(it, it == 1) }, r.name, if (r.you) S.youChip else null,
        "${S.metricPoints} ${r.points}", S.rounds(r.rounds), S.wins(r.wins),
        if (r.dgr.isNaN()) null else "DGR ${Fmt.dgr(r.dgr)}", r.needs ?: moveText,
    ).joinToString(", ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button) { onPlayer(r.name) }
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Box(
            Modifier.width(24.dp).heightIn(min = 24.dp).clip(RoundedCornerShape(6.dp))
                .background(if (r.rank == 1) DgTheme.accents.gold else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(r.rank?.toString() ?: "–", style = num.copy(fontSize = 15.sp), color = if (r.rank == 1) DgTheme.accents.onGold else scheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(r.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp), color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (r.you) Text(S.youChip, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = scheme.onPrimaryContainer, modifier = Modifier.background(scheme.primaryContainer, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
            }
            Text(r.needs ?: r.best, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
        }
        Text(r.points, style = num, color = scheme.onSurface, modifier = Modifier.widthIn(min = 36.dp))
        if (!compact) {
            Text(r.rounds.toString(), style = num.copy(fontWeight = FontWeight.Medium), color = scheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
            Text(r.wins.toString(), style = num.copy(fontWeight = FontWeight.Medium), color = scheme.onSurfaceVariant, modifier = Modifier.width(22.dp))
        }
        Box(Modifier.widthIn(min = 52.dp)) { RatingPill(r.dgr) }
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            when {
                r.move == null || r.move == 0 -> Text("–", color = scheme.onSurfaceVariant)
                r.move > 0 -> Icon(AppIcons.TrendUp, contentDescription = null, tint = DgTheme.scores.birdie, modifier = Modifier.size(20.dp))
                else -> Icon(AppIcons.TrendDown, contentDescription = null, tint = DgTheme.scores.double, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** A card that opens another page: sticker, title, one line, chevron. */
@Composable
internal fun LinkCard(title: String, line: String, icon: androidx.compose.ui.graphics.vector.ImageVector, kind: StickerKind, onClick: () -> Unit) {
    DsCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            StickerBadge(icon, kind)
            Column(Modifier.weight(1f)) {
                CardTitle(title, Modifier.semantics { heading() })
                CardCaption(line)
            }
            Icon(AppIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
