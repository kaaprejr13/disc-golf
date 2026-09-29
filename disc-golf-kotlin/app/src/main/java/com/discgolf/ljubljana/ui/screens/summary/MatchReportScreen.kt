package com.discgolf.ljubljana.ui.screens.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.DgIconButton
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.RankedRow
import com.discgolf.ljubljana.ui.components.ds.RatingBand
import com.discgolf.ljubljana.ui.components.ds.RatingPill
import com.discgolf.ljubljana.ui.components.ds.ScoreLegend
import com.discgolf.ljubljana.ui.components.ds.ScoreStrings
import com.discgolf.ljubljana.ui.components.ds.Scorecard
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.components.ds.Segment
import com.discgolf.ljubljana.ui.components.ds.SegmentedChoice
import com.discgolf.ljubljana.ui.components.ds.SecondaryButton
import com.discgolf.ljubljana.ui.components.ds.Sticker
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.ToggleChip
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.PlaceMedal
import com.discgolf.ljubljana.ui.theme.Space

// The match report (canvas: MatchReport-Light, MatchReport-Dark): who won and by how much, the
// podium, the broadcast table with DGR, what the round changed, awards, net results,
// predictions, the MVP vote and the scorecard. Built from the saved round, so it reads the
// same for the round just played and any round reopened later.

data class PodiumUi(val place: Int, val name: String, val total: Int, val relPar: Int)

data class ReportRowUi(
    val rank: Int,
    val name: String,
    val you: Boolean,
    val total: Int,
    val relPar: Int,
    val dgr: Float,
    val pb: Boolean,
)

/** One player's awards: the count and the headline one. */
data class AwardLineUi(val name: String, val count: Int, val headline: String, val positive: Boolean)

data class NetUi(val winnerLine: String, val calc: String, val rows: List<Pair<String, Int>>, val detail: List<String>)

data class PredictionUi(val predictor: String, val hits: Int, val calls: Int, val winner: Pair<String, Boolean>?, val last: Pair<String, Boolean>?)

data class MvpUi(val names: List<String>, val mine: String?, val votes: Int)

data class MatchReportUi(
    val title: String,
    val subtitle: String,
    val headline: String,
    val line: String,
    val streak: Int?,
    val challenger: String?,
    val counted: Boolean,
    val podium: List<PodiumUi>,
    val rows: List<ReportRowUi>,
    val changes: List<String>,
    val badges: List<String>,
    val awards: List<AwardLineUi>,
    val awardsTotal: Int,
    val net: NetUi?,
    val predictions: List<PredictionUi>,
    val predictionsNote: String?,
    val mvp: MvpUi?,
    val holes: List<HoleData>,
    val cards: List<ScorecardRow>,
)

sealed interface ReportAction {
    data object Back : ReportAction
    data object Share : ReportAction
    data object Rematch : ReportAction
    data class OpenPlayer(val name: String) : ReportAction
    data class Vote(val name: String) : ReportAction
    data object Edit : ReportAction
    data object Delete : ReportAction
}

@Composable
fun MatchReportScreen(
    ui: MatchReportUi,
    onAction: (ReportAction) -> Unit,
    modifier: Modifier = Modifier,
    showRematch: Boolean = true,
    editable: Boolean = false,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(
            title = ui.title,
            subtitle = ui.subtitle,
            onBack = { onAction(ReportAction.Back) },
            actions = {
                if (editable) {
                    DgIconButton(AppIcons.Edit, contentDescription = S.editScores, onClick = { onAction(ReportAction.Edit) })
                    DgIconButton(AppIcons.Delete, contentDescription = S.delete, onClick = { onAction(ReportAction.Delete) })
                }
                DgIconButton(AppIcons.Share, contentDescription = S.shareCard, onClick = { onAction(ReportAction.Share) })
            },
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            item(key = "hero") { Hero(ui) }
            if (ui.podium.size >= 2) item(key = "podium") { Podium(ui.podium) }
            item(key = "table") { ResultsTable(ui.rows, onAction) }
            if (ui.changes.isNotEmpty()) item(key = "changes") { Changes(ui.changes) }
            if (ui.badges.isNotEmpty()) item(key = "badges") { Badges(ui.badges) }
            if (ui.awards.isNotEmpty()) item(key = "awards") { Awards(ui.awards, ui.awardsTotal) }
            ui.net?.let { n -> item(key = "net") { Net(n) } }
            if (ui.predictions.isNotEmpty()) item(key = "predictions") { Predictions(ui.predictions, ui.predictionsNote) }
            ui.mvp?.let { m -> item(key = "mvp") { Mvp(m, onVote = { onAction(ReportAction.Vote(it)) }) } }
            if (ui.holes.isNotEmpty()) item(key = "card") { Card(ui.holes, ui.cards) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            SecondaryButton(S.shareCard, onClick = { onAction(ReportAction.Share) }, modifier = Modifier.weight(1f))
            if (showRematch) PrimaryCta(S.rematch, onClick = { onAction(ReportAction.Rematch) }, icon = AppIcons.Reroll, modifier = Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(ui: MatchReportUi) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(
            ui.headline,
            style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp),
            color = scheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        CardCaption(ui.line)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            ui.streak?.let { Sticker(text = "$it ${S.inARow}", kind = StickerKind.STREAK, icon = AppIcons.Flame) }
            ui.challenger?.let { Sticker(text = it, kind = StickerKind.NEUTRAL, icon = AppIcons.Dice) }
        }
        if (!ui.counted) CardCaption(S.notCountedRound)
    }
}

/** Second, first, third: the winner in the middle on the tallest step. */
@Composable
private fun Podium(podium: List<PodiumUi>) {
    val scheme = MaterialTheme.colorScheme
    val order = listOfNotNull(podium.getOrNull(1), podium.getOrNull(0), podium.getOrNull(2))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.Bottom) {
        order.forEach { p ->
            val height = when (p.place) { 1 -> 112.dp; 2 -> 88.dp; else -> 72.dp }
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${S.place(p.place)}, ${p.name}, ${p.total}, ${ScoreStrings.relParSpoken(p.relPar)}" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Text(p.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp), color = scheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.total.toString(), style = NumberStyles.tile.copy(fontSize = 26.sp, lineHeight = 28.sp), color = scheme.onBackground)
                    Text(Fmt.relPar(p.relPar), style = NumberStyles.inline.copy(fontSize = 14.sp), color = scheme.onSurfaceVariant)
                }
                Box(
                    Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(if (p.place == 1) DgTheme.accents.gold else scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    PlaceMedal(p.place, size = 32.dp, modifier = Modifier.padding(top = Space.s))
                }
            }
        }
    }
}

@Composable
private fun ResultsTable(rows: List<ReportRowUi>, onAction: (ReportAction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    DsCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
        rows.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
            val band = if (r.dgr.isNaN()) null else ScoreStrings.bandName(RatingBand.of(r.dgr))
            val tags = listOfNotNull(S.youChip.takeIf { r.you }, S.pbChip.takeIf { r.pb }, band).joinToString(" · ")
            RankedRow(
                rank = r.rank,
                name = r.name,
                supporting = tags.ifBlank { null },
                supportingColor = if (band != null) DgTheme.scores.forRating(r.dgr) else scheme.onSurfaceVariant,
                leader = r.rank == 1,
                onClick = { onAction(ReportAction.OpenPlayer(r.name)) },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Text("${r.total} ${Fmt.relPar(r.relPar)}", style = NumberStyles.inline.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = scheme.onSurface, maxLines = 1, softWrap = false)
                        RatingPill(r.dgr)
                    }
                },
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, trailing: String?, content: @Composable () -> Unit) {
    DsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardTitle(title, Modifier.weight(1f).semantics { heading() })
            trailing?.let { CardCaption(it) }
        }
        content()
    }
}

@Composable
private fun Changes(lines: List<String>) = SectionCard(S.whatChanged, S.updates(lines.size)) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        lines.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 7.dp).size(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.primary))
                Text(line, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Badges(names: List<String>) = SectionCard(S.newBadges, null) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        names.forEach { Sticker(text = it, kind = StickerKind.GOLD, icon = AppIcons.Star) }
    }
}

@Composable
private fun Awards(lines: List<AwardLineUi>, total: Int) = SectionCard(S.awardsTitle, total.toString()) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        lines.forEach { a ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(S.awardsOf(a.name, a.count), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Sticker(text = a.headline, kind = if (a.positive) StickerKind.GOLD else StickerKind.NEUTRAL, icon = if (a.positive) AppIcons.Trophy else AppIcons.ThumbDown)
            }
        }
    }
}

@Composable
private fun Net(n: NetUi) = SectionCard(S.netResults, S.withHandicaps) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(n.winnerLine, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp), color = MaterialTheme.colorScheme.onSurface)
        CardCaption(n.calc)
        n.rows.forEachIndexed { i, (name, net) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                CardCaption(n.detail.getOrElse(i) { "" })
                Text(Fmt.relPar(net), style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = Space.m))
            }
        }
    }
}

@Composable
private fun Predictions(list: List<PredictionUi>, note: String?) = SectionCard(S.predictions, S.calledBeforeTeeOff) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        list.forEach { p ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.predictor, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    CardCaption(S.hitsOf(p.hits, p.calls))
                }
                p.winner?.let { (name, ok) -> PickLine(S.toWin, name, ok) }
                p.last?.let { (name, ok) -> PickLine(S.lastPlace, name, ok) }
            }
        }
        note?.let { CardCaption(it) }
    }
}

@Composable
private fun PickLine(what: String, name: String, ok: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        CardCaption(what, Modifier.weight(1f))
        Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
        Row(
            Modifier.background(if (ok) scheme.primaryContainer else scheme.surfaceContainerHigh, RoundedCornerShape(8.dp)).padding(horizontal = Space.s, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(if (ok) AppIcons.Check else AppIcons.Close, contentDescription = null, tint = if (ok) scheme.onPrimaryContainer else scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text(if (ok) S.hit else S.miss, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (ok) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Mvp(m: MvpUi, onVote: (String) -> Unit) = SectionCard(S.crewMvp, if (m.mine != null) S.youVoted else null) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        if (m.mine == null) CardCaption(S.tapToVoteMvp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            m.names.forEach { n -> ToggleChip(n, selected = n == m.mine, onToggle = { onVote(n) }) }
        }
        CardCaption(S.votesIn(m.votes, m.names.size))
    }
}

/** The scorecard, one nine at a time on an 18-hole round (OUT and IN), with the legend. */
@Composable
private fun Card(holes: List<HoleData>, cards: List<ScorecardRow>) = SectionCard(S.scorecard, null) {
    var half by rememberSaveable { mutableIntStateOf(0) }
    val split = holes.size >= 18
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        if (split) {
            SegmentedChoice(options = listOf(Segment(S.front9), Segment(S.back9)), selected = half, onSelect = { half = it })
        }
        val mid = holes.size / 2
        val range = if (!split) holes.indices else if (half == 0) 0 until mid else mid until holes.size
        Scorecard(
            holes = holes.slice(range),
            rows = cards.map { r -> ScorecardRow(r.name, r.scores.slice(range.filter { it < r.scores.size })) },
        )
        ScoreLegend()
    }
}
