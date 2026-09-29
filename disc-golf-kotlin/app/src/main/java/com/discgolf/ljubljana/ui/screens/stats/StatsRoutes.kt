package com.discgolf.ljubljana.ui.screens.stats

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import com.discgolf.ljubljana.data.DEFAULT_COURSE
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.GameRecord
import com.discgolf.ljubljana.data.LeaderboardMetric
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.defaultCourse
import com.discgolf.ljubljana.data.isCounted
import com.discgolf.ljubljana.data.stats.FunText
import com.discgolf.ljubljana.data.stats.Season
import com.discgolf.ljubljana.data.stats.SeasonStrings
import com.discgolf.ljubljana.data.stats.text
import com.discgolf.ljubljana.ui.components.DestructiveConfirmDialog
import com.discgolf.ljubljana.ui.components.ScorePickerDialog
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.Scorecard
import com.discgolf.ljubljana.ui.components.ds.ScorecardCell
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.screens.summary.MatchReportFor
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.StatsTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StatsRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val now = remember { System.currentTimeMillis() }
    val current = Season.of(now).year
    val seasons = remember(state.gameHistory) { (vm.getSeasons().map { it.year } + current).distinct().sortedDescending() }
    val year = state.statsSeason ?: current
    val season = Season(year)
    var metric by rememberSaveable { mutableStateOf(LeaderboardMetric.POINTS) }
    var sort by rememberSaveable { mutableStateOf(HoleSort.NUMBER) }
    var hole by rememberSaveable { mutableStateOf<Int?>(null) }

    val seasonRounds = remember(state.gameHistory, year) {
        state.gameHistory.filter { season.contains(it.id) }.sortedByDescending { it.id }
    }
    val course = state.courses.find { it.id == state.statsCourseId } ?: defaultCourse(state.gameHistory, state.courses)
    val seasonLine = S.statsLine(season.label, seasonRounds.size, course?.name)

    val table = remember(state.gameHistory, year, metric, state.primaryPlayer, state.lang) { buildTable(vm, season, metric, state.primaryPlayer, now) }
    val headlines by produceState(emptyMap<Long, String>(), seasonRounds, state.lang) {
        value = withContext(Dispatchers.Default) {
            seasonRounds.take(30).mapNotNull { g -> vm.roundHeadline(g)?.let { g.id to it.text() } }.toMap()
        }
    }
    val months = remember(seasonRounds, headlines, state.seenKeys, state.lang) { buildMonths(vm, seasonRounds, headlines) }
    val courseUi = remember(course, state.gameHistory, state.lang) { course?.let { buildCourse(vm, it.id, state.courses.map { c -> c.id to c.name }) } }
    val intel = remember(course, hole, state.gameHistory) { if (course != null && hole != null) vm.holeIntelFor(course.id, hole!!) else null }

    StatsHub(
        seasonLine = seasonLine,
        seasons = seasons,
        season = year,
        onSeason = { vm.setStatsSeason(if (it == current) null else it) },
        tab = state.statsTab,
        onTab = vm::setStatsTab,
    ) {
        when (state.statsTab) {
            StatsTab.TABLE -> tableTab(
                ui = table,
                onMetric = { metric = it },
                onPlayer = vm::selectPlayer,
                onBanter = vm::openBanter,
                onChampions = vm::openHallOfChampions,
                onWrapped = vm::openWrapped,
            )
            StatsTab.ROUNDS -> roundsTab(
                months = months,
                newCount = vm.unseenRounds(),
                onMarkSeen = vm::markFeedSeen,
                onRound = { id -> state.gameHistory.find { it.id == id }?.let(vm::selectGame) },
            )
            StatsTab.COURSES -> coursesTab(
                ui = courseUi,
                sort = sort,
                selectedHole = hole,
                intel = intel,
                onCourse = { vm.setStatsCourse(it); hole = null },
                onSort = { sort = it },
                onHole = { hole = if (hole == it) null else it },
            )
        }
    }
}

private fun buildTable(vm: GameViewModel, season: Season, metric: LeaderboardMetric, primary: String?, now: Long): TableUi {
    val t = vm.getSeasonTable(season)
    val rows = t.rowsBy(metric)
    fun row(r: com.discgolf.ljubljana.data.stats.SeasonTableRow, rank: Int?) = TableRowUi(
        rank = rank,
        name = r.name,
        you = r.name == primary,
        best = S.bestRel(Fmt.relPar(r.bestRelPar)),
        points = SeasonStrings.pointsValue(r.halfPoints),
        rounds = r.rounds,
        wins = r.wins,
        dgr = r.avgDgr,
        move = r.movement,
        needs = if (r.qualified) null else S.roundsOfMin(r.rounds, t.minRounds),
    )
    val qualified = rows.filter { it.qualified }.mapIndexed { i, r -> row(r, i + 1) }
    val unqualified = rows.filterNot { it.qualified }.map { row(it, null) }
    val latest = vm.state.value.gameHistory.filter { season.contains(it.id) && it.isCounted }.maxByOrNull { it.id }
    val pot = vm.currentAcePot()
    val nextYear = Season(season.year + 1)
    return TableUi(
        metric = metric,
        arrowsLine = latest?.let { S.arrowsAfter(Fmt.shortDate(it.id)) },
        qualified = qualified,
        unqualified = unqualified,
        minRounds = t.minRounds,
        acePot = pot.potUnits,
        championLine = if (t.complete) (t.leader?.name ?: "–") else "${season.year} · ${S.inProgress}",
        championSub = if (t.complete) SeasonStrings.points(t.leader?.halfPoints ?: 0) else S.crownedOn(Fmt.date(nextYear.startMs())),
        wrappedLine = S.yourSeason(season.year),
    )
}

private fun buildMonths(vm: GameViewModel, rounds: List<GameRecord>, headlines: Map<Long, String>): List<MonthUi> {
    val history = vm.state.value.gameHistory
    return rounds.groupBy { Fmt.monthName(it.id) + " " + java.util.Calendar.getInstance().apply { timeInMillis = it.id }.get(java.util.Calendar.YEAR) }
        .map { (month, games) ->
            MonthUi("$month · ${S.rounds(games.size)}", games.map { g ->
                val ranked = g.players.sortedBy { it.total }
                val w = ranked.firstOrNull()
                val holes = g.courseHoles ?: vm.holesForGame(g).orEmpty()
                val record = g.isCounted && w != null && history.none { o ->
                    o.id < g.id && o.isCounted && o.courseId == g.courseId && o.players.any { it.total <= w.total }
                } && history.any { o -> o.id < g.id && o.isCounted && o.courseId == g.courseId }
                RoundRowUi(
                    gameId = g.id,
                    day = java.util.Calendar.getInstance().apply { timeInMillis = g.id }.get(java.util.Calendar.DAY_OF_MONTH).toString(),
                    weekday = Fmt.weekday(g.id).take(3).uppercase(),
                    winner = w?.name ?: "–",
                    total = w?.total ?: 0,
                    relPar = w?.relPar ?: 0,
                    players = g.players.size,
                    isNew = vm.isUnseen(g),
                    record = record,
                    headline = headlines[g.id],
                    winnerDiffs = if (w != null && holes.size == w.scores.size) w.scores.indices.map { w.scores[it] - holes[it].par } else emptyList(),
                )
            })
        }
}

private fun buildCourse(vm: GameViewModel, courseId: String, courses: List<Pair<String, String>>): CourseUi? {
    val stats = vm.getCourseStats(courseId) ?: return null
    val kings = vm.holeKingsOf(courseId)
    val c = stats.course
    val meters = c.holes.sumOf { it.distance }
    val cards = stats.playerRounds
    val totals = vm.state.value.gameHistory.filter { it.isCounted && it.courseId == courseId }.flatMap { g -> g.players.filter { it.scores.size == c.totalHoles } }
    val avg = if (totals.isEmpty()) null else totals.map { it.total }.average().toFloat()
    return CourseUi(
        courses = courses,
        selectedId = courseId,
        name = c.name,
        line = listOfNotNull(S.holes(c.totalHoles), S.parShort(c.totalPar), if (meters > 0) "${Fmt.decimal(meters.toFloat(), 0)} m" else null).joinToString(" · "),
        home = courseId == DEFAULT_COURSE.id,
        rounds = stats.games,
        cards = cards,
        avgCard = avg,
        avgVsPar = avg?.let { it - c.totalPar },
        aces = stats.holes.sumOf { it.aces },
        records = vm.getCourseRecords(courseId).map { RecordUi(it.label, it.value, it.holder, it.date) },
        holes = stats.holes.map { h -> HoleRowUi(h.hole.number, h.hole.par, h.hole.distance, h.avgScore, h.avgVsPar, h.birdieRate, kings[h.hole.number]) },
    )
}

// ── Banter & Hall ───────────────────────────────────────────────────────────

@Composable
fun BanterRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val now = remember { System.currentTimeMillis() }
    val ui = remember(state.gameHistory, state.lang) {
        val c = vm.currentChallenge()
        val pot = vm.currentAcePot()
        val next = vm.nextChallengeKind()
        val nextMonth = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, 1) }.timeInMillis
        BanterUi(
            subtitle = "${Season.of(now).label} · ${S.banterSub}",
            challenge = if (state.gameHistory.isEmpty()) null else ChallengeCardUi(
                label = S.monthChallenge(Fmt.monthName(now)),
                daysLeft = S.daysLeft(c.daysLeft),
                title = FunText.challengeTitle(c.kind),
                goal = FunText.challengeGoal(c.kind),
                progress = c.progress,
                target = c.target,
                next = S.nextMonthChallenge(Fmt.monthName(nextMonth), FunText.challengeTitle(next)),
            ),
            acePot = AcePotUi(pot.potUnits, FunText.aceDrought(pot), FunText.lastPayoutLine(pot), pot.contributors.entries.map { it.key to it.value }),
            belts = vm.getBelts().sortedByDescending { it.defenses }.take(6).map { BeltUi(it.holder, it.opponent, it.defenses) },
            debts = vm.getBeerLedger().sortedByDescending { it.beers }.take(6).map { DebtUi(it.debtor, it.creditor, it.beers) },
            oracle = vm.getOracleStandings().filter { it.calls > 0 }.map { OracleUi(it.name, it.correct, it.calls) },
            mvp = vm.getMvpTally().filter { it.votes > 0 }.map { it.name to it.votes },
        )
    }
    BanterScreen(ui, onBack = vm::back, onPlayer = vm::selectPlayer)
}

@Composable
fun HallOfChampionsRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val now = remember { System.currentTimeMillis() }
    val ui = remember(state.gameHistory, state.lang, state.primaryPlayer) {
        val season = Season.of(now)
        val t = vm.getSeasonTable(season)
        val leader = t.leader
        val second = t.rows.drop(1).firstOrNull()
        val end = season.endMs()
        val daysLeft = ((end - now) / 86_400_000L).toInt()
        HallUi(
            seasonLabel = season.label,
            leader = leader?.name,
            you = leader?.name == state.primaryPlayer,
            leaderLine = leader?.let { "${S.wins(it.wins)} · ${S.rounds(it.rounds)}" } ?: S.noTableYet,
            leaderDgr = leader?.let { Fmt.dgr(it.avgDgr) },
            leaderPoints = leader?.let { SeasonStrings.pointsValue(it.halfPoints) },
            leadLine = if (leader != null && second != null) {
                val gap = leader.halfPoints - second.halfPoints
                val chasers = t.rows.drop(1).filter { it.halfPoints == second.halfPoints }.joinToString(" & ") { it.name }
                S.leadBy(SeasonStrings.pointsValue(gap), chasers)
            } else null,
            daysLeft = S.daysLeftSeason(daysLeft),
            ends = S.endsOn(Fmt.date(end - 1)),
            shelf = vm.getHallOfChampions().map { c -> ChampionUi(c.season.year, c.name, SeasonStrings.pointsAndWins(c.halfPoints, c.wins), c.runnerUp) },
            firstCrowned = S.firstChampionOn(Fmt.date(end)),
            minRounds = t.minRounds,
        )
    }
    HallOfChampionsScreen(ui, onBack = vm::back)
}

// ── A saved round (from Rounds, Home, a profile) ────────────────────────────

/**
 * An old round: the same match report, plus fixing a score (the edit sheet) and moving the
 * round to the trash.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val game = state.selectedGame?.let { sel -> state.gameHistory.find { it.id == sel.id } ?: sel } ?: return
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var cell by remember { mutableStateOf<ScorecardCell?>(null) }

    MatchReportFor(vm, game, showRematch = false, onEdit = { editing = true }, onDelete = { deleting = true })

    if (editing) {
        val holes = game.courseHoles ?: vm.holesForGame(game).orEmpty()
        val rows = game.players.map { ScorecardRow(it.name, it.scores) }
        val look = dsLook()
        ModalBottomSheet(
            onDismissRequest = { editing = false; cell = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (look == DsLook.DAYLIGHT) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            androidx.compose.foundation.layout.Column(Modifier.padding(start = Space.l, end = Space.l, bottom = Space.l)) {
                com.discgolf.ljubljana.ui.components.ds.CardTitle(S.editScores)
                com.discgolf.ljubljana.ui.components.ds.CardCaption(S.tapToFix)
                Scorecard(holes = holes, rows = rows, onCellClick = { r, h -> cell = ScorecardCell(r, h) }, selectedCell = cell)
            }
        }
        cell?.let { c ->
            val p = game.players.getOrNull(c.row)
            val h = holes.getOrNull(c.hole)
            if (p != null && h != null) {
                ScorePickerDialog(
                    par = h.par,
                    current = p.scores.getOrElse(c.hole) { h.par },
                    onPick = { v -> vm.editRoundScore(game.id, p.name, c.hole, v); cell = null },
                    onDismiss = { cell = null },
                )
            }
        }
    }
    if (deleting) {
        DestructiveConfirmDialog(
            title = S.deleteRoundTitle,
            body = S.deleteRoundBody,
            confirmLabel = S.delete,
            onConfirm = { deleting = false; vm.deleteGame(game.id); vm.back() },
            onDismiss = { deleting = false },
        )
    }
}
