package com.discgolf.ljubljana.ui.screens.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.isCounted
import com.discgolf.ljubljana.data.stats.Season
import com.discgolf.ljubljana.data.stats.SeasonStrings
import com.discgolf.ljubljana.ui.components.ds.ShareCaptureHost
import com.discgolf.ljubljana.ui.components.ds.ShareFormat
import com.discgolf.ljubljana.ui.components.ds.rememberShareCapture
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.util.shareBitmap
import com.discgolf.ljubljana.viewmodel.GameViewModel
import kotlinx.coroutines.launch

// Season Wrapped (canvas: Wrapped-1 Intro, 2 Record, 3 Champion): full-bleed poster stories,
// tap right for next, left for back; each one shares as a 9:16 story.

sealed interface WrapSlide {
    data class Intro(val year: Int, val course: String, val span: String, val rounds: Int, val players: Int, val cards: Int, val throws: Int, val perCard: Int) : WrapSlide
    data class You(val name: String, val rounds: Int, val dgr: String?, val best: String?, val wins: Int) : WrapSlide
    data class Record(val name: String, val date: String, val total: Int, val relPar: Int, val par: Int, val scores: List<Int>, val pars: List<Int>) : WrapSlide
    data class Birdies(val name: String, val count: Int, val runnerUp: String?) : WrapSlide
    data class Champion(val complete: Boolean, val name: String, val points: String, val line: String, val pack: List<Triple<Int, String, Pair<String, Int?>>>, val back: String?, val year: Int) : WrapSlide
    data class Outro(val year: Int) : WrapSlide
}

@Composable
fun WrappedRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val slides = remember(state.gameHistory, state.primaryPlayer, state.lang, state.statsSeason) { buildSlides(vm, state.statsSeason) }
    val capture = rememberShareCapture()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    val current = slides.getOrNull(index.coerceIn(0, (slides.size - 1).coerceAtLeast(0)))
    WrappedScreen(
        slides = slides,
        index = index,
        onIndex = { index = it },
        onClose = vm::back,
        onShare = { scope.launch { shareBitmap(context, capture.capture(), S.importFailed) } },
    )
    val year = (slides.firstOrNull() as? WrapSlide.Intro)?.year ?: 0
    if (current != null) ShareCaptureHost(capture, ShareFormat.STORY) {
        Column(Modifier.fillMaxSize().background(Poster.ground)) {
            Box(Modifier.weight(1f)) { SlideBody(current, forShare = true) }
            Text("${S.seasonWrappedKicker(year)} · Disc Golf Ljubljana".uppercase(), style = kicker(11.sp), color = Poster.soft, modifier = Modifier.padding(start = 28.dp, bottom = 24.dp))
        }
    }
}

@Composable
fun WrappedScreen(slides: List<WrapSlide>, index: Int, onIndex: (Int) -> Unit, onClose: () -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier) {
    val n = slides.size
    val i = index.coerceIn(0, (n - 1).coerceAtLeast(0))
    Box(modifier.fillMaxSize().background(Poster.ground)) {
        if (n == 0) {
            Text(S.noSeasonYet, style = condensed(24.sp), color = Poster.ink, modifier = Modifier.align(Alignment.Center).padding(32.dp))
        } else {
            // Tap zones: left third back, the rest forward. Buttons for TalkBack.
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Button, onClickLabel = S.previousStory) { if (i > 0) onIndex(i - 1) }
                    .semantics { contentDescription = S.previousStory })
                Box(Modifier.weight(2f).fillMaxHeight().clickable(role = Role.Button, onClickLabel = S.nextStory) { if (i < n - 1) onIndex(i + 1) }
                    .semantics { contentDescription = S.nextStory })
            }
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = S.storyOf(i + 1, n) }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(n) { k -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(if (k <= i) Poster.ink else Poster.track)) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val year = (slides.first() as? WrapSlide.Intro)?.year ?: 0
                    Text(S.seasonWrappedKicker(year).uppercase(), style = kicker(13.sp), color = Poster.soft, modifier = Modifier.weight(1f))
                    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { onClose() }.semantics { contentDescription = S.closeWrapped }, contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Close, contentDescription = null, tint = Poster.ink)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { SlideBody(slides[i], forShare = false) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Disc Golf Ljubljana", style = kicker(12.sp), color = Poster.soft, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(Poster.gold).clickable(role = Role.Button) { onShare() }.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(AppIcons.Share, contentDescription = null, tint = androidx.compose.ui.graphics.Color.Black, modifier = Modifier.size(20.dp))
                        Text(S.share.uppercase(), style = condensed(18.sp), color = androidx.compose.ui.graphics.Color.Black)
                    }
                }
            }
        }
    }
}

/** One story's poster. On a share image it fills the 9:16 card with its own padding. */
@Composable
fun SlideBody(slide: WrapSlide, forShare: Boolean) {
    Column(
        Modifier.fillMaxSize().background(if (forShare) Poster.ground else androidx.compose.ui.graphics.Color.Transparent)
            .padding(if (forShare) 28.dp else 0.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (slide) {
            is WrapSlide.Intro -> {
                Text(slide.course + " · " + slide.span, style = kicker(14.sp), color = Poster.soft)
                Text(S.yourSeasonTitle(slide.year).uppercase(), style = giant(64.sp), color = Poster.ink, modifier = Modifier.semantics { heading() })
                Big(slide.rounds.toString(), S.roundsWord, Poster.volt)
                Text(S.playersCards(slide.players, slide.cards), style = kicker(14.sp), color = Poster.soft)
                Big(Fmt.decimal(slide.throws.toFloat(), 0), S.throwsFlung, Poster.volt)
                Text(S.aboutPerCard(slide.perCard), style = kicker(14.sp), color = Poster.soft)
            }
            is WrapSlide.You -> {
                Text(S.yourNumbers.uppercase(), style = giant(56.sp), color = Poster.ink, modifier = Modifier.semantics { heading() })
                Text(slide.name.uppercase(), style = condensed(32.sp), color = Poster.volt)
                Big(slide.rounds.toString(), S.roundsWord, Poster.volt)
                slide.dgr?.let { Text(S.avgDgrLine(it).uppercase(), style = condensed(26.sp), color = Poster.ink) }
                slide.best?.let { Text("${S.bestRound}: $it".uppercase(), style = condensed(26.sp), color = Poster.ink) }
                Text(S.wins(slide.wins).uppercase(), style = condensed(26.sp), color = Poster.ink)
            }
            is WrapSlide.Record -> {
                Text(S.lowestRound.uppercase(), style = giant(56.sp), color = Poster.ink, modifier = Modifier.semantics { heading() })
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(slide.total.toString(), style = giant(120.sp), color = Poster.orange)
                    Column(Modifier.padding(bottom = 16.dp)) {
                        Text(Fmt.relPar(slide.relPar), style = condensed(32.sp), color = Poster.ink)
                        Text("PAR ${slide.par}", style = kicker(14.sp), color = Poster.soft)
                    }
                }
                Text("${slide.name} · ${slide.date}".uppercase(), style = condensed(24.sp), color = Poster.ink)
                if (slide.scores.size == slide.pars.size && slide.scores.isNotEmpty()) {
                    slide.scores.indices.chunked(9).forEach { nine ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            nine.forEach { k ->
                                val d = slide.scores[k] - slide.pars[k]
                                Box(Modifier.weight(1f).heightIn(min = 30.dp).clip(RoundedCornerShape(6.dp)).background(Poster.track), contentAlignment = Alignment.Center) {
                                    Text(slide.scores[k].toString(), style = condensed(18.sp), color = if (d < 0) Poster.orange else Poster.ink)
                                }
                            }
                        }
                    }
                }
            }
            is WrapSlide.Birdies -> {
                Text(S.mostBirdies.uppercase(), style = giant(56.sp), color = Poster.ink, modifier = Modifier.semantics { heading() })
                Text(slide.name.uppercase(), style = giant(72.sp), color = Poster.volt)
                Text(S.birdiesThisSeason(slide.count).uppercase(), style = condensed(28.sp), color = Poster.ink)
                slide.runnerUp?.let { Text(it, style = kicker(14.sp), color = Poster.soft) }
            }
            is WrapSlide.Champion -> {
                Text((if (slide.complete) S.finalStandings else S.soFarRunning).uppercase(), style = kicker(12.sp), color = androidx.compose.ui.graphics.Color.Black,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Poster.gold).padding(horizontal = 8.dp, vertical = 3.dp))
                Text(S.topOfTable.uppercase(), style = giant(52.sp), color = Poster.ink, modifier = Modifier.semantics { heading() })
                Text(slide.name.uppercase(), style = giant(72.sp), color = Poster.ink)
                Big(slide.points, S.metricPoints, Poster.gold)
                Text(slide.line, style = kicker(14.sp), color = Poster.soft)
                if (slide.pack.isNotEmpty()) {
                    Row { Text(S.chasingPack.uppercase(), style = kicker(12.sp), color = Poster.dim, modifier = Modifier.weight(1f)); slide.back?.let { Text(it.uppercase(), style = kicker(12.sp), color = Poster.dim) } }
                    slide.pack.forEach { (rank, name, pm) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(rank.toString(), style = condensed(20.sp), color = Poster.dim, modifier = Modifier.width(28.dp))
                            Text(name.uppercase(), style = condensed(22.sp), color = Poster.ink, modifier = Modifier.weight(1f))
                            pm.second?.takeIf { it != 0 }?.let { m -> Text(if (m > 0) "▲$m" else "▼${-m}", style = condensed(16.sp), color = Poster.soft, modifier = Modifier.padding(end = 12.dp)) }
                            Text(pm.first, style = condensed(22.sp), color = Poster.ink)
                        }
                    }
                }
                if (!slide.complete) Text(S.firstChampionWhen(slide.year), style = kicker(13.sp), color = Poster.soft)
            }
            is WrapSlide.Outro -> {
                Text(S.seeYouNext.uppercase(), style = giant(72.sp), color = Poster.volt, modifier = Modifier.semantics { heading() })
                Text(S.seasonWrappedKicker(slide.year).uppercase(), style = kicker(14.sp), color = Poster.soft)
            }
        }
    }
}

@Composable
private fun Big(value: String, label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(value, style = giant(88.sp), color = color)
        Text(label.uppercase(), style = condensed(22.sp), color = Poster.ink, modifier = Modifier.padding(bottom = 12.dp))
    }
}

private fun buildSlides(vm: GameViewModel, seasonYear: Int?): List<WrapSlide> {
    val s = vm.state.value
    val now = System.currentTimeMillis()
    val season = seasonYear?.let { Season(it) } ?: Season.of(now)
    val rounds = s.gameHistory.filter { it.isCounted && season.contains(it.id) }.sortedBy { it.id }
    if (rounds.isEmpty()) return emptyList()
    val cards = rounds.flatMap { g -> g.players.map { g to it } }
    val throws = cards.sumOf { it.second.total }
    val courses = rounds.map { it.courseName }.distinct()
    val slides = mutableListOf<WrapSlide>()
    slides += WrapSlide.Intro(
        year = season.year,
        course = courses.singleOrNull() ?: "${courses.size} courses",
        span = "${Fmt.monthName(rounds.first().id).take(3)} – ${Fmt.monthName(rounds.last().id).take(3)}",
        rounds = rounds.size,
        players = cards.map { it.second.name }.distinct().size,
        cards = cards.size,
        throws = throws,
        perCard = if (cards.isEmpty()) 0 else throws / cards.size,
    )
    s.primaryPlayer?.let { me ->
        val mine = cards.filter { it.second.name == me }
        if (mine.isNotEmpty()) {
            val best = mine.minByOrNull { it.second.total }
            val wins = rounds.count { g -> g.players.minByOrNull { it.total }?.name == me && g.players.count { p -> p.total == g.players.minOf { it.total } } == 1 }
            slides += WrapSlide.You(me, mine.size, Fmt.dgr(mine.map { it.second.rating.overall }.average().toFloat()), best?.let { "${it.second.total} ${Fmt.relPar(it.second.relPar)}" }, wins)
        }
    }
    cards.minWithOrNull(compareBy({ it.second.total }, { it.first.id }))?.let { (g, p) ->
        val holes = g.courseHoles ?: vm.holesForGame(g).orEmpty()
        slides += WrapSlide.Record(p.name, Fmt.shortDate(g.id), p.total, p.relPar, holes.sumOf { it.par }, p.scores, holes.map { it.par })
    }
    val birdies = cards.groupBy { it.second.name }.mapValues { (_, list) ->
        list.sumOf { (g, p) -> val holes = g.courseHoles ?: vm.holesForGame(g).orEmpty(); p.scores.indices.count { i -> i < holes.size && p.scores[i] < holes[i].par } }
    }.entries.sortedByDescending { it.value }
    birdies.firstOrNull()?.takeIf { it.value > 0 }?.let { top ->
        slides += WrapSlide.Birdies(top.key, top.value, birdies.getOrNull(1)?.let { "${it.key} · ${it.value}" })
    }
    val t = vm.getSeasonTable(season)
    t.leader?.let { l ->
        val next = t.rows.getOrNull(1)
        slides += WrapSlide.Champion(
            complete = t.complete,
            name = l.name,
            points = SeasonStrings.pointsValue(l.halfPoints),
            line = S.winsFromRounds(l.wins, l.rounds),
            pack = t.rows.drop(1).take(3).map { Triple(it.rank, it.name, SeasonStrings.pointsValue(it.halfPoints) to it.movement) },
            back = next?.let { S.pointsBack(SeasonStrings.pointsValue(l.halfPoints - it.halfPoints)) },
            year = season.year,
        )
    }
    slides += WrapSlide.Outro(season.year)
    return slides
}

