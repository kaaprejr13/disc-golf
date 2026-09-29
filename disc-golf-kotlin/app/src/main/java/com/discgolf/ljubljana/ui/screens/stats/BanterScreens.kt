package com.discgolf.ljubljana.ui.screens.stats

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// Stats › Banter (canvas: Stats-Banter) and the Hall of Champions (Stats-HallOfChampions).

data class ChallengeCardUi(val label: String, val daysLeft: String, val title: String, val goal: String, val progress: Int, val target: Int, val next: String?)
data class AcePotUi(val pot: Int, val drought: String, val lastLine: String?, val contributors: List<Pair<String, Int>>)
data class BeltUi(val holder: String, val opponent: String, val defenses: Int)
data class DebtUi(val debtor: String, val creditor: String, val beers: Int)
data class OracleUi(val name: String, val correct: Int, val calls: Int)

data class BanterUi(
    val subtitle: String,
    val challenge: ChallengeCardUi?,
    val acePot: AcePotUi,
    val belts: List<BeltUi>,
    val debts: List<DebtUi>,
    val oracle: List<OracleUi>,
    val mvp: List<Pair<String, Int>>,
)

@Composable
fun BanterScreen(ui: BanterUi, onBack: () -> Unit, onPlayer: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = S.banterTitle, subtitle = ui.subtitle, onBack = onBack)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            ui.challenge?.let { c -> item(key = "challenge") { Challenge(c) } }
            item(key = "pot") { AcePotCard(ui.acePot) }
            item(key = "belts") {
                Section(S.rivalryBelts, S.mostDefended) {
                    if (ui.belts.isEmpty()) CardCaption(S.noTableYet)
                    ui.belts.forEachIndexed { i, b ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Line(
                            lead = { StickerBadge(AppIcons.Belt, StickerKind.BELT, size = 32.dp) },
                            title = b.holder,
                            sub = S.beltVs(b.opponent),
                            value = b.defenses.toString(),
                            valueSub = S.straight,
                        )
                    }
                }
            }
            item(key = "beers") {
                Section(S.beerLedger, S.biggestTabs) {
                    if (ui.debts.isEmpty()) CardCaption(S.allSquare)
                    ui.debts.forEachIndexed { i, d ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Line(
                            lead = { StickerBadge(AppIcons.Beer, StickerKind.BEER, size = 32.dp) },
                            title = "${d.debtor} ${S.owes} ${d.creditor}",
                            sub = null,
                            value = d.beers.toString(),
                            valueSub = S.beers(d.beers).substringAfter(' '),
                        )
                    }
                }
            }
            item(key = "oracle") {
                Section(S.oracle, null) {
                    if (ui.oracle.isEmpty()) CardCaption(S.noPredictionsYet)
                    ui.oracle.forEach { o -> Line(lead = { PlayerAvatar(o.name, size = 32.dp) }, title = o.name, sub = S.callsRight(o.correct, o.calls), value = "${(o.correct * 100 / o.calls.coerceAtLeast(1))}%", valueSub = null) }
                }
            }
            item(key = "mvp") {
                Section(S.mvpTally, null) {
                    if (ui.mvp.isEmpty()) CardCaption(S.noVotesYet)
                    ui.mvp.forEach { (name, votes) -> Line(lead = { PlayerAvatar(name, size = 32.dp) }, title = name, sub = null, value = votes.toString(), valueSub = S.votes(votes).substringAfter(' ')) }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, trailing: String?, content: @Composable () -> Unit) {
    DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardTitle(title, Modifier.weight(1f).semantics { heading() })
            trailing?.let { CardCaption(it) }
        }
        content()
    }
}

@Composable
private fun Line(lead: @Composable () -> Unit, title: String, sub: String?, value: String, valueSub: String?) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        lead()
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = scheme.onSurface)
            sub?.let { CardCaption(it) }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(value, style = NumberStyles.tile.copy(fontSize = 22.sp, lineHeight = 24.sp), color = scheme.onSurface)
            valueSub?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Challenge(c: ChallengeCardUi) {
    DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardCaption(c.label, Modifier.weight(1f))
            CardCaption(c.daysLeft)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                CardTitle(c.title, Modifier.semantics { heading() })
                CardCaption(c.goal)
            }
            Text("${c.progress}/${c.target}", style = NumberStyles.tile.copy(fontSize = 30.sp, lineHeight = 32.sp), color = MaterialTheme.colorScheme.primary)
        }
        LinearProgressIndicator(
            progress = { (c.progress.toFloat() / c.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().clip(CircleShape).clearAndSetSemantics { },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        c.next?.let { CardCaption(it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcePotCard(p: AcePotUi) {
    val scheme = MaterialTheme.colorScheme
    DsCard(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(DgTheme.accents.gold), contentAlignment = Alignment.Center) {
                Text(p.pot.toString(), style = NumberStyles.tile.copy(fontSize = 34.sp, lineHeight = 36.sp), color = DgTheme.accents.onGold)
            }
            Column(Modifier.weight(1f)) {
                CardTitle(S.acePot, Modifier.semantics { heading() })
                CardCaption(p.drought)
                p.lastLine?.let { CardCaption(it) }
            }
        }
        CardCaption(S.acePotRules)
        if (p.contributors.isNotEmpty()) {
            CardCaption(S.whosIn(p.contributors.size))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                p.contributors.forEach { (name, n) ->
                    Row(
                        Modifier.clip(CircleShape).background(scheme.surfaceContainerHigh).padding(horizontal = Space.m, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = scheme.onSurface)
                        Text(n.toString(), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ── Hall of Champions ───────────────────────────────────────────────────────

data class ChampionUi(val year: Int, val name: String, val line: String, val runnerUp: String?)

data class HallUi(
    val seasonLabel: String,
    val leader: String?,
    val you: Boolean,
    val leaderLine: String,
    val leaderDgr: String?,
    val leaderPoints: String?,
    val leadLine: String?,
    val daysLeft: String,
    val ends: String,
    val shelf: List<ChampionUi>,
    val firstCrowned: String,
    val minRounds: Int,
)

@Composable
fun HallOfChampionsScreen(ui: HallUi, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().background(scheme.background)) {
        DgTopBar(title = S.hallOfChampions, onBack = onBack)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            item(key = "leader") {
                DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CardCaption(S.seasonLeader(ui.seasonLabel), Modifier.weight(1f))
                        CardCaption(S.inProgress)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        StickerBadge(AppIcons.Crown, StickerKind.GOLD, size = 48.dp)
                        Column(Modifier.weight(1f)) {
                            Text(ui.leader ?: "–", style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp), color = scheme.onSurface, modifier = Modifier.semantics { heading() })
                            CardCaption(ui.leaderLine)
                        }
                        ui.leaderPoints?.let {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(it, style = NumberStyles.tile.copy(fontSize = 28.sp, lineHeight = 30.sp), color = scheme.onSurface)
                                Text(S.colPts, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                    ui.leadLine?.let { CardCaption(it) }
                    HorizontalDivider(color = scheme.outlineVariant)
                    Row {
                        CardCaption(ui.daysLeft, Modifier.weight(1f))
                        CardCaption(ui.ends)
                    }
                }
            }
            item(key = "shelf") {
                DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CardTitle(S.theShelf, Modifier.weight(1f).semantics { heading() })
                        CardCaption(S.titles(ui.shelf.size))
                    }
                    if (ui.shelf.isEmpty()) CardCaption(ui.firstCrowned)
                    ui.shelf.forEach { c ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                            Text(c.year.toString(), style = NumberStyles.tile.copy(fontSize = 22.sp), color = scheme.onSurface, modifier = Modifier.width(56.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = scheme.onSurface)
                                CardCaption(c.line)
                            }
                            c.runnerUp?.let { CardCaption(S.runnerUp(it)) }
                        }
                    }
                }
            }
            item(key = "rules") {
                DsCard(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                    CardTitle(S.howDecided, Modifier.semantics { heading() })
                    listOf(S.rule1Title to S.rule1Body, S.rule2Title to S.rule2Body(ui.minRounds), S.rule3Title to S.rule3Body).forEachIndexed { i, (t, b) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                            Box(Modifier.size(28.dp).clip(CircleShape).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = scheme.onPrimaryContainer)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(t, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = scheme.onSurface)
                                CardCaption(b)
                            }
                        }
                    }
                }
            }
        }
    }
}
