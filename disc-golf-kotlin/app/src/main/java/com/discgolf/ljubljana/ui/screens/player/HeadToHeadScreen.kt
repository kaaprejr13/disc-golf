package com.discgolf.ljubljana.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.Tape
import com.discgolf.ljubljana.data.rivalryTape
import com.discgolf.ljubljana.data.stats.Season
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.Sticker
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel
import kotlin.math.abs

// Head-to-head (canvas: Crew-H2H): the record, streak, belt and beers, the tale of the tape,
// every meeting and the closest one.

data class H2HSide(val name: String, val you: Boolean, val table: String?, val dgr: Float?)

@Composable
fun HeadToHeadRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val a = state.selectedPlayer ?: return
    val b = state.h2hOpponent ?: return
    val tape = remember(state.gameHistory, a, b) { rivalryTape(state.gameHistory, a, b) { vm.holesForGame(it) } }
    val sides = remember(state.gameHistory, a, b, state.primaryPlayer) {
        val t = vm.getSeasonTable(Season.of(System.currentTimeMillis()))
        fun side(n: String) = t.rows.find { it.name == n }.let { r -> H2HSide(n, n == state.primaryPlayer, r?.let { "#${it.rank}" }, r?.avgDgr) }
        side(a) to side(b)
    }
    val belt = remember(state.gameHistory, a, b) { vm.getBelt(a, b) }
    val beers = remember(state.gameHistory, a, b) { vm.getBeerLedger().find { (it.debtor == a && it.creditor == b) || (it.debtor == b && it.creditor == a) } }
    val dates = remember(tape) { tape.meetings.associate { m -> m.gameId to Fmt.shortDate(m.gameId) } }

    HeadToHeadScreen(
        tape = tape, sides = sides, dates = dates,
        beltLine = belt?.let { S.beltOf(it.holder) to S.defenses(it.defenses) },
        beerLine = beers?.let { "${S.owesName(it.debtor)} ${it.creditor}" to it.beers },
        onBack = vm::back,
        onPlayer = vm::selectPlayer,
        onRound = { id -> state.gameHistory.find { it.id == id }?.let(vm::selectGame) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeadToHeadScreen(
    tape: Tape,
    sides: Pair<H2HSide, H2HSide>,
    dates: Map<Long, String>,
    beltLine: Pair<String, String>?,
    beerLine: Pair<String, Int>?,
    onBack: () -> Unit,
    onPlayer: (String) -> Unit,
    onRound: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (sa, sb) = sides
    Column(modifier.fillMaxSize().background(scheme.background)) {
        DgTopBar(title = S.headToHead, subtitle = S.crewKicker, onBack = onBack)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            item(key = "score") {
                DsCard(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Side(sa, Modifier.weight(1f), onPlayer)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clearAndSetSemantics {
                            contentDescription = "${sa.name} ${tape.wins}, ${sb.name} ${tape.losses}, ${S.meetingsCount(tape.meetings.size)}"
                        }) {
                            Text("${tape.wins} – ${tape.losses}", style = NumberStyles.hero.copy(fontSize = 40.sp, lineHeight = 44.sp), color = scheme.onSurface)
                            CardCaption(S.meetingsCount(tape.meetings.size))
                        }
                        Side(sb, Modifier.weight(1f), onPlayer)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        tape.streak?.let { (who, n) -> Sticker(text = "$who ${n}W", caption = S.streakWord, kind = StickerKind.STREAK, icon = AppIcons.Flame) }
                        beltLine?.let { (t, d) -> Sticker(text = d, caption = t, kind = StickerKind.BELT, icon = AppIcons.Belt) }
                        beerLine?.let { (t, n) -> Sticker(text = S.beers(n), caption = t, kind = StickerKind.BEER, icon = AppIcons.Beer) }
                    }
                }
            }
            if (tape.meetings.isNotEmpty()) item(key = "tape") {
                DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    CardTitle(S.taleOfTape, Modifier.semantics { heading() })
                    TapeRow(Fmt.decimal(tape.aAvg, 1), S.avgInMeetings, Fmt.decimal(tape.bAvg, 1), lowerWins = true)
                    TapeRow(tape.aHoles.toString(), S.holesWonHalved(tape.halved), tape.bHoles.toString(), lowerWins = false)
                    TapeRow(tape.aBirdies.toString(), S.birdiesLabel, tape.bBirdies.toString(), lowerWins = false)
                    TapeRow(tape.aDoubles.toString(), S.doublesOrWorse, tape.bDoubles.toString(), lowerWins = true)
                    if (sa.dgr != null && sb.dgr != null && !sa.dgr.isNaN() && !sb.dgr.isNaN())
                        TapeRow(Fmt.dgr(sa.dgr), S.seasonDgr, Fmt.dgr(sb.dgr), lowerWins = false)
                }
            }
            if (tape.meetings.isNotEmpty()) item(key = "meetings") {
                val closestId = tape.closest?.gameId
                DsCard(contentPadding = PaddingValues(vertical = Space.m), verticalArrangement = Arrangement.Top) {
                    Row(Modifier.padding(horizontal = Space.l), verticalAlignment = Alignment.CenterVertically) {
                        CardTitle(S.meetingsTitle, Modifier.weight(1f).semantics { heading() })
                        CardCaption(S.avgMargin(Fmt.decimal(tape.avgMargin, 1)))
                    }
                    val hs = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Text(S.colDate, style = hs, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(sa.name.uppercase(), style = hs, color = scheme.onSurfaceVariant, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
                        Text(sb.name.uppercase(), style = hs, color = scheme.onSurfaceVariant, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
                        Text(S.colHoles, style = hs, color = scheme.onSurfaceVariant, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                        Text(S.colBy, style = hs, color = scheme.onSurfaceVariant, modifier = Modifier.width(32.dp), textAlign = TextAlign.End)
                    }
                    tape.meetings.forEach { m ->
                        HorizontalDivider(color = scheme.outlineVariant)
                        val aWon = m.aTotal < m.bTotal
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { onRound(m.gameId) }
                                .semantics(mergeDescendants = true) {}.padding(horizontal = Space.l, vertical = Space.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.s),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(dates[m.gameId] ?: "", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                                if (m.gameId == closestId) Text(S.closestTag, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = scheme.primary)
                            }
                            Score(m.aTotal, m.aRelPar, bold = aWon, Modifier.width(64.dp))
                            Score(m.bTotal, m.bRelPar, bold = m.bTotal < m.aTotal, Modifier.width(64.dp))
                            Text("${m.aHoles}–${m.bHoles}", style = NumberStyles.inline, color = scheme.onSurface, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                            Text(abs(m.margin).toString(), style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold), color = scheme.onSurface, modifier = Modifier.width(32.dp), textAlign = TextAlign.End)
                        }
                    }
                }
            }
            tape.closest?.let { c ->
                item(key = "closest") {
                    DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CardTitle(S.closestMatch(dates[c.gameId] ?: ""), Modifier.weight(1f).semantics { heading() })
                            CardCaption(S.byN(abs(c.margin)))
                        }
                        val turn = c.bFront - c.aFront
                        CardCaption(when {
                            turn > 0 -> S.ledAtTurn(sa.name, turn)
                            turn < 0 -> S.ledAtTurn(sb.name, -turn)
                            else -> S.levelAtTurn
                        })
                        TapeRow(c.aFront.toString(), S.outLabel, c.bFront.toString(), lowerWins = true)
                        TapeRow(c.aBack.toString(), S.inLabel, c.bBack.toString(), lowerWins = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun Side(s: H2HSide, modifier: Modifier, onPlayer: (String) -> Unit) {
    Column(
        modifier.clickable(role = Role.Button) { onPlayer(s.name) }.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        PlayerAvatar(s.name, size = 48.dp)
        Text(s.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = MaterialTheme.colorScheme.onSurface)
        CardCaption(listOfNotNull(if (s.you) S.youChip else null, s.table?.let { "${S.tabTable} $it" }).joinToString(" · "))
    }
}

@Composable
private fun Score(total: Int, rel: Int, bold: Boolean, modifier: Modifier) {
    Text(
        "$total ${Fmt.relPar(rel)}",
        style = NumberStyles.inline.copy(fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal),
        color = if (bold) DgTheme.scores.birdie else MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
        textAlign = TextAlign.End,
        maxLines = 1,
    )
}

/** "63.4 · Avg in meetings · 68.8", the better side in bold green. */
@Composable
private fun TapeRow(a: String, label: String, b: String, lowerWins: Boolean) {
    val av = a.replace(',', '.').toFloatOrNull(); val bv = b.replace(',', '.').toFloatOrNull()
    val aBetter = av != null && bv != null && (if (lowerWins) av < bv else av > bv)
    val bBetter = av != null && bv != null && (if (lowerWins) bv < av else bv > av)
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(a, style = NumberStyles.inline.copy(fontWeight = if (aBetter) FontWeight.ExtraBold else FontWeight.Medium, fontSize = 18.sp), color = if (aBetter) DgTheme.scores.birdie else scheme.onSurface, modifier = Modifier.width(64.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(b, style = NumberStyles.inline.copy(fontWeight = if (bBetter) FontWeight.ExtraBold else FontWeight.Medium, fontSize = 18.sp), color = if (bBetter) DgTheme.scores.birdie else scheme.onSurface, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
    }
}

