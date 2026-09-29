package com.discgolf.ljubljana.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.HeroTile
import com.discgolf.ljubljana.ui.components.ds.PillTabs
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.RatingPill
import com.discgolf.ljubljana.ui.components.ds.Sticker
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.TileSparkline
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// A player's profile (canvas: Crew-Overview, Crew-Holes, Crew-Rivals, Crew-Trophies): who they
// are this season, then five tabs. Stateless; ProfileRoute builds each tab's data on demand.

enum class ProfileTab { OVERVIEW, HOLES, RIVALS, TROPHIES, ROUNDS }

data class ProfileHeaderUi(val name: String, val you: Boolean, val line: String, val table: String?, val streak: Int?, val canClaim: Boolean)

data class OverviewUi(
    val dgr: Float?, val form: Float?, val bestDgr: Float?, val trend: List<Float>, val trendCaption: String,
    val bestRound: String?, val bestRel: String?, val bestWhen: String?,
    val avg: String?, val avgRel: String?,
    val spread: String?, val range: String?,
    val front: Float?, val back: Float?,
    val coach: List<String>, val coachFrom: String,
    val sgTop: List<Triple<String, String, Float>>, val sgLeast: List<Pair<String, Float>>,
    val goalLine: String, val goal: Pair<Int, Int>?,
)

data class HoleCellUi(val number: Int, val par: Int, val vsPar: Float?)
data class HoleDetailUi(val number: Int, val parLine: String, val vsPar: Float, val yourAvg: String, val groupAvg: String, val yourBest: String, val king: String?)
data class DreamUi(val total: Int, val rel: Int, val perHole: List<Int>, val better: String?)
data class TargetUi(val number: Int, val par: Int, val target: Int, val attack: Boolean)
data class HolesUi(
    val cells: List<HoleCellUi>, val rounds: Int, val detail: HoleDetailUi?, val kingsOf: List<Int>,
    val dream: DreamUi?, val targets: List<TargetUi>, val kryptonite: HoleDetailUi?,
)

data class RivalRowUi(val name: String, val wl: String, val closest: String?, val belt: Int?, val beers: String?)
data class RivalsUi(val record: String, val belts: String, val owed: Int, val closest: String?, val closestLine: String?, val rows: List<RivalRowUi>)

data class TrophyUi(val name: String, val tier: String, val desc: String?, val progress: String?, val fraction: Float, val unlocked: Boolean)
data class TrophiesUi(val unlocked: Int, val total: Int, val tiers: List<String>, val have: List<TrophyUi>, val todo: List<TrophyUi>)

data class RoundLineUi(val gameId: Long, val date: String, val total: Int, val rel: Int, val place: String, val dgr: Float)

sealed interface ProfileAction {
    data object Back : ProfileAction
    data object ClaimMe : ProfileAction
    data class Tab(val tab: ProfileTab) : ProfileAction
    data class Hole(val number: Int) : ProfileAction
    data class Rival(val name: String) : ProfileAction
    data class Round(val gameId: Long) : ProfileAction
    data object SetGoal : ProfileAction
}

@Composable
fun ProfileScreen(
    header: ProfileHeaderUi,
    tab: ProfileTab,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = S.playerKicker, subtitle = S.crewKicker, onBack = { onAction(ProfileAction.Back) })
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            item(key = "header") { Header(header, onAction) }
            item(key = "tabs") {
                PillTabs(
                    labels = listOf(S.tabOverview, S.tabHoles, S.tabRivals, S.tabTrophies, S.playerRounds),
                    selected = tab.ordinal,
                    onSelect = { onAction(ProfileAction.Tab(ProfileTab.entries[it])) },
                )
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(h: ProfileHeaderUi, onAction: (ProfileAction) -> Unit) = Column {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        PlayerAvatar(h.name, size = 64.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(h.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp), color = scheme.onBackground, modifier = Modifier.semantics { heading() })
                if (h.you) Text(S.youChip, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = scheme.onPrimaryContainer, modifier = Modifier.background(scheme.primaryContainer, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
            }
            CardCaption(h.line)
            h.table?.let { CardCaption(it) }
        }
    }
    h.streak?.let { Sticker(text = "$it ${S.inARow}", kind = StickerKind.STREAK, icon = AppIcons.Flame, modifier = Modifier.padding(top = Space.s)) }
    if (h.canClaim) TonalButton(S.thisIsMeAction, icon = AppIcons.Person, onClick = { onAction(ProfileAction.ClaimMe) }, modifier = Modifier.padding(top = Space.s))
}

// ── Overview ────────────────────────────────────────────────────────────────

fun LazyListScope.overviewTab(ui: OverviewUi, onAction: (ProfileAction) -> Unit) {
    ui.dgr?.let { dgr ->
        item(key = "hero") {
            HeroTile(
                label = "DGR",
                detail = S.seasonAvg,
                value = Fmt.dgr(dgr),
                badge = { com.discgolf.ljubljana.ui.components.ds.BandChip(dgr) },
                sub = listOfNotNull(ui.form?.let { S.formLine(Fmt.signed(it, 2)) }, ui.bestDgr?.let { S.bestRoundDgr(Fmt.dgr(it)) }).joinToString(" · ").ifBlank { null },
                subIcon = ui.form?.let { if (it >= 0f) AppIcons.TrendUp else AppIcons.TrendDown },
                sparkline = if (ui.trend.size >= 2) ({ TileSparkline(ui.trend, baseline = 1f) }) else null,
                sparklineCaption = ui.trendCaption,
            )
        }
    }
    item(key = "tiles") {
        BentoGrid(Modifier.fillMaxWidth()) {
            ui.bestRound?.let { item { BentoTile(S.bestRound, "$it ${ui.bestRel ?: ""}".trim(), sub = ui.bestWhen, icon = AppIcons.Trophy, iconKind = StickerKind.GOLD) } }
            ui.avg?.let { item { BentoTile(S.average, it, sub = listOfNotNull(ui.avgRel, S.perRound).joinToString(" ")) } }
            ui.spread?.let { item { BentoTile(S.consistency, it, sub = ui.range) } }
            if (ui.front != null && ui.back != null) item {
                BentoTile(S.frontVsBack, "${Fmt.signed(ui.front, 1)} / ${Fmt.signed(ui.back, 1)}", sub = "${S.frontNine} / ${S.backNine}")
            }
        }
    }
    if (ui.coach.isNotEmpty()) item(key = "coach") {
        DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardTitle(S.coachReport, Modifier.weight(1f).semantics { heading() })
                CardCaption(ui.coachFrom)
            }
            ui.coach.forEach { line -> Bullet(line) }
        }
    }
    if (ui.sgTop.isNotEmpty()) item(key = "sg") {
        DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardTitle(S.strokesGained, Modifier.weight(1f).semantics { heading() })
                CardCaption(S.perRoundVsGroup)
            }
            ui.sgTop.forEach { (hole, line, g) ->
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(hole, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        CardCaption(line)
                    }
                    Text(Fmt.signed(g, 2), style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp), color = if (g >= 0) DgTheme.scores.birdie else DgTheme.scores.double)
                }
            }
            if (ui.sgLeast.isNotEmpty()) CardCaption("${S.leastGained}: " + ui.sgLeast.joinToString(" · ") { "${it.first} ${Fmt.signed(it.second, 2)}" })
        }
    }
    item(key = "goal") {
        DsCard(onClick = { onAction(ProfileAction.SetGoal) }, verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardTitle(S.seasonGoal, Modifier.weight(1f))
                ui.goal?.let { (c, t) -> CardCaption(S.roundsOfGoal(c, t)) }
            }
            ui.goal?.let { (c, t) -> Progress(c.toFloat() / t.coerceAtLeast(1)) } ?: CardCaption(ui.goalLine)
            if (ui.goal == null) TonalButton(S.setGoal, icon = AppIcons.Target, onClick = { onAction(ProfileAction.SetGoal) })
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Progress(f: Float) {
    LinearProgressIndicator(
        progress = { f.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().clip(CircleShape).clearAndSetSemantics { },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
    )
}

// ── Holes ───────────────────────────────────────────────────────────────────

@Composable
private fun vsParColor(v: Float?): Color {
    val s = DgTheme.scores
    return when {
        v == null -> MaterialTheme.colorScheme.surfaceContainerHigh
        v < -0.05f -> s.birdie
        v < 0.25f -> MaterialTheme.colorScheme.surfaceContainerHigh
        v < 0.75f -> s.bogey
        else -> s.double
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.holesTab(ui: HolesUi, onAction: (ProfileAction) -> Unit) {
    item(key = "map") {
        DsCard(verticalArrangement = Arrangement.spacedBy(Space.m)) {
            CardTitle(S.holeMap, Modifier.semantics { heading() })
            CardCaption(S.avgVsParAll(ui.rounds))
            ui.cells.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { c ->
                        val bg = vsParColor(c.vsPar)
                        val onBg = if (c.vsPar != null && (c.vsPar < -0.05f || c.vsPar >= 0.25f)) Color.White else MaterialTheme.colorScheme.onSurface
                        val selected = ui.detail?.number == c.number
                        Column(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(bg)
                                .then(if (selected) Modifier.padding(0.dp) else Modifier)
                                .clickable(role = Role.Button) { onAction(ProfileAction.Hole(c.number)) }
                                .semantics(mergeDescendants = true) { contentDescription = "${S.hole} ${c.number}, ${c.vsPar?.let { Fmt.signed(it, 1) } ?: "–"}" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(c.number.toString(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = onBg)
                            Text(c.vsPar?.let { Fmt.signed(it, 1) } ?: "–", style = MaterialTheme.typography.labelSmall, color = onBg)
                        }
                    }
                    repeat(6 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            ui.detail?.let { HoleDetail(it) }
        }
    }
    if (ui.kingsOf.isNotEmpty()) item(key = "kings") {
        DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardTitle(S.holeKings, Modifier.weight(1f).semantics { heading() })
                CardCaption(S.kingCount(ui.kingsOf.size))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ui.kingsOf.forEach { n ->
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(DgTheme.accents.gold), contentAlignment = Alignment.Center) {
                        Text(n.toString(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = DgTheme.accents.onGold)
                    }
                }
            }
        }
    }
    ui.dream?.let { d ->
        item(key = "dream") {
            DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        CardTitle(S.dreamRound, Modifier.semantics { heading() })
                        CardCaption(S.dreamRoundSub)
                    }
                    Text("${d.total} ${Fmt.relPar(d.rel)}", style = NumberStyles.tile.copy(fontSize = 26.sp), color = MaterialTheme.colorScheme.onSurface)
                }
                d.perHole.chunked(9).forEachIndexed { half, nine ->
                    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        nine.forEach { s ->
                            Box(Modifier.weight(1f).heightIn(min = 28.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                                Text(s.toString(), style = NumberStyles.inline.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                d.better?.let { CardCaption(it) }
            }
        }
    }
    if (ui.targets.isNotEmpty()) item(key = "targets") {
        DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            CardTitle(S.targetsNext, Modifier.semantics { heading() })
            ui.targets.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { t ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (t.attack) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(vertical = 6.dp)
                                .semantics(mergeDescendants = true) {},
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(t.number.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(t.target.toString(), style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp), color = MaterialTheme.colorScheme.onSurface)
                            if (t.attack) Text(S.attack, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    repeat(6 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
    ui.kryptonite?.let { k ->
        item(key = "krypto") {
            DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                CardTitle("${S.kryptonite}: ${S.hole} ${k.number}", Modifier.semantics { heading() })
                HoleDetail(k)
            }
        }
    }
}

@Composable
private fun HoleDetail(d: HoleDetailUi) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(scheme.surfaceContainerHigh).padding(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${S.hole} ${d.number}", style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = scheme.onSurface)
                CardCaption(d.parLine)
            }
            Text(S.aRound(Fmt.signed(d.vsPar, 1)), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = scheme.onSurface)
        }
        Row(Modifier.fillMaxWidth()) {
            Stat(S.yourAvg, d.yourAvg, Modifier.weight(1f))
            Stat(S.groupAvg, d.groupAvg, Modifier.weight(1f))
            Stat(S.yourBest, d.yourBest, Modifier.weight(1f))
        }
        d.king?.let { CardCaption(S.kingOf(it)) }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        CardCaption(label)
        Text(value, style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp), color = MaterialTheme.colorScheme.onSurface)
    }
}

// ── Rivals ──────────────────────────────────────────────────────────────────

fun LazyListScope.rivalsTab(ui: RivalsUi, onAction: (ProfileAction) -> Unit) {
    item(key = "rtiles") {
        BentoGrid(Modifier.fillMaxWidth()) {
            item { BentoTile(S.recordLabel, ui.record) }
            item { BentoTile(S.beltsHeld, ui.belts, icon = AppIcons.Belt, iconKind = StickerKind.BELT) }
            item { BentoTile(S.owedToYou, ui.owed.toString(), icon = AppIcons.Beer, iconKind = StickerKind.BEER) }
            ui.closest?.let { c -> item { BentoTile(c, ui.closestLine ?: "", icon = AppIcons.Bolt, iconKind = StickerKind.NEUTRAL) } }
        }
    }
    item(key = "rlist") {
        DsCard(contentPadding = PaddingValues(vertical = Space.m), verticalArrangement = Arrangement.Top) {
            Row(Modifier.padding(horizontal = Space.l), verticalAlignment = Alignment.CenterVertically) {
                CardTitle(S.headToHead, Modifier.weight(1f).semantics { heading() })
                CardCaption(S.mostPlayedFirst)
            }
            if (ui.rows.isEmpty()) CardCaption(S.noRivalsYet, Modifier.padding(Space.l))
            ui.rows.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button) { onAction(ProfileAction.Rival(r.name)) }
                        .semantics(mergeDescendants = true) {}.padding(horizontal = Space.l, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    PlayerAvatar(r.name, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp), color = MaterialTheme.colorScheme.onSurface)
                        CardCaption(listOfNotNull(r.closest, r.belt?.let { S.beltN(it) }, r.beers).joinToString(" · "), maxLines = 2)
                    }
                    Text(r.wl, style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp), color = MaterialTheme.colorScheme.onSurface)
                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
    item(key = "rfoot") { CardCaption(S.rivalsFootnote) }
}

// ── Trophies ────────────────────────────────────────────────────────────────

fun LazyListScope.trophiesTab(ui: TrophiesUi) {
    item(key = "tsum") {
        DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                CardTitle(S.achievements, Modifier.weight(1f).semantics { heading() })
                Text(ui.unlocked.toString(), style = NumberStyles.tile.copy(fontSize = 28.sp), color = MaterialTheme.colorScheme.onSurface)
                CardCaption(S.ofN(ui.total))
            }
            ui.tiers.forEach { CardCaption(it) }
        }
    }
    if (ui.have.isNotEmpty()) item(key = "have") {
        TrophyList(S.unlocked, S.rarestFirst(ui.have.size), ui.have)
    }
    if (ui.todo.isNotEmpty()) item(key = "todo") {
        TrophyList(S.stillToGet, S.closestFirst(ui.todo.size), ui.todo)
    }
}

@Composable
private fun TrophyList(title: String, sub: String, items: List<TrophyUi>) {
    DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardTitle(title, Modifier.weight(1f).semantics { heading() })
            CardCaption(sub)
        }
        items.forEach { t ->
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                StickerBadge(if (t.unlocked) AppIcons.Trophy else AppIcons.Lock, if (t.unlocked) StickerKind.GOLD else StickerKind.NEUTRAL, size = 36.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(t.name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = MaterialTheme.colorScheme.onSurface)
                    CardCaption(listOfNotNull(t.tier, t.desc).joinToString(" · "), maxLines = 2)
                    if (!t.unlocked) Progress(t.fraction)
                }
                t.progress?.let { Text(it, style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

// ── Rounds ──────────────────────────────────────────────────────────────────

fun LazyListScope.playerRoundsTab(rows: List<RoundLineUi>, onAction: (ProfileAction) -> Unit) {
    item(key = "prounds") {
        DsCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
            if (rows.isEmpty()) CardCaption(S.noRoundsSeason, Modifier.padding(Space.l))
            rows.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { onAction(ProfileAction.Round(r.gameId)) }
                        .semantics(mergeDescendants = true) {}.padding(horizontal = Space.l, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(r.date, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CardCaption(r.place)
                    }
                    Text("${r.total} ${Fmt.relPar(r.rel)}", style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp), color = MaterialTheme.colorScheme.onSurface)
                    Box(Modifier.width(56.dp)) { RatingPill(r.dgr) }
                }
            }
        }
    }
}
