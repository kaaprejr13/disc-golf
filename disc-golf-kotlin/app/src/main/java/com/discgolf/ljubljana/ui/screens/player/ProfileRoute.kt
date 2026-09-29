package com.discgolf.ljubljana.ui.screens.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.discgolf.ljubljana.data.AchTier
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.defaultCourse
import com.discgolf.ljubljana.data.isCounted
import com.discgolf.ljubljana.data.rivalryTape
import com.discgolf.ljubljana.data.stats.Season
import com.discgolf.ljubljana.data.stats.SeasonStrings
import com.discgolf.ljubljana.ui.screens.home.GoalSettingDialog
import com.discgolf.ljubljana.viewmodel.GameViewModel
import kotlin.math.abs

fun tierName(t: AchTier): String = when (t) {
    AchTier.BRONZE -> S.tierBronze
    AchTier.SILVER -> S.tierSilver
    AchTier.GOLD -> S.tierGold
    AchTier.PLATINUM -> S.tierPlatinum
}

@Composable
fun ProfileRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val name = state.selectedPlayer ?: return
    var tab by rememberSaveable(name) { mutableStateOf(ProfileTab.OVERVIEW) }
    var hole by rememberSaveable(name) { mutableStateOf<Int?>(null) }
    var goalEditing by rememberSaveable { mutableStateOf(false) }
    val now = remember { System.currentTimeMillis() }
    val season = Season.of(now)
    val detail = remember(state.gameHistory, name) { vm.getPlayerDetail(name) }
    val courseId = detail.holeCourseId ?: defaultCourse(state.gameHistory, state.courses)?.id

    val header = remember(state.gameHistory, name, state.primaryPlayer, state.lang) {
        val t = vm.getSeasonTable(season)
        val row = t.rows.find { it.name == name }
        val hcp = courseId?.let { vm.getHandicap(name, it)?.strokes }
        ProfileHeaderUi(
            name = name,
            you = name == state.primaryPlayer,
            line = S.handicapRounds(hcp, detail.stats.games),
            table = row?.let { S.tablePos(it.rank, SeasonStrings.pointsValue(it.halfPoints)) },
            streak = vm.getWinStreak(name).takeIf { it >= 2 },
            canClaim = state.primaryPlayer != name,
        )
    }

    ProfileScreen(header, tab, onAction = { a ->
        when (a) {
            ProfileAction.Back -> vm.back()
            ProfileAction.ClaimMe -> vm.setPrimaryPlayer(name)
            is ProfileAction.Tab -> tab = a.tab
            is ProfileAction.Hole -> hole = if (hole == a.number) null else a.number
            is ProfileAction.Rival -> vm.openRival(name, a.name)
            is ProfileAction.Round -> state.gameHistory.find { it.id == a.gameId }?.let(vm::selectGame)
            ProfileAction.SetGoal -> goalEditing = true
        }
    }) {
        when (tab) {
            ProfileTab.OVERVIEW -> overviewTab(buildOverview(vm, name, courseId, season.year), onAction = { if (it == ProfileAction.SetGoal) goalEditing = true })
            ProfileTab.HOLES -> holesTab(buildHoles(vm, name, courseId, hole), onAction = { a -> if (a is ProfileAction.Hole) hole = if (hole == a.number) null else a.number })
            ProfileTab.RIVALS -> rivalsTab(buildRivals(vm, name), onAction = { a -> if (a is ProfileAction.Rival) vm.openRival(name, a.name) })
            ProfileTab.TROPHIES -> trophiesTab(buildTrophies(vm, name, courseId))
            ProfileTab.ROUNDS -> playerRoundsTab(detail.rounds.map { e ->
                val ranked = e.game.players.sortedBy { it.total }
                val place = 1 + ranked.count { it.total < e.result.total }
                RoundLineUi(e.game.id, "${Fmt.roundDate(e.game)} · ${e.game.courseName}", e.result.total, e.result.relPar, S.placeOf(place, ranked.size), e.result.rating.overall)
            }, onAction = { a -> if (a is ProfileAction.Round) state.gameHistory.find { it.id == a.gameId }?.let(vm::selectGame) })
        }
    }

    if (goalEditing) {
        GoalSettingDialog(
            initial = state.seasonGoals[name]?.target ?: 20,
            onConfirm = { vm.setGoal(name, it); goalEditing = false },
            onDismiss = { goalEditing = false },
        )
    }
}

private fun buildOverview(vm: GameViewModel, name: String, courseId: String?, year: Int): OverviewUi {
    val d = vm.getPlayerDetail(name)
    val counted = d.rounds.filter { it.game.isCounted }
    val seasonRounds = counted.filter { Season(year).contains(it.game.id) }
    val season = vm.getLeaderboard(com.discgolf.ljubljana.data.SeasonRange.THIS_YEAR).find { it.name == name }
    val cp = vm.getConsistencyProfile(name)
    val best = counted.minByOrNull { it.result.total }
    val bestDates = best?.let { b -> counted.filter { it.result.total == b.result.total }.sortedBy { it.game.id }.map { Fmt.shortDate(it.game.id) }.distinct().take(2).joinToString(" & ") }
    val avgTotal = if (counted.isEmpty()) null else counted.map { it.result.total }.average().toFloat()
    val avgRel = if (counted.isEmpty()) null else counted.map { it.result.relPar }.average().toFloat()
    val sg = courseId?.let { vm.getStrokesGained(name, it) }.orEmpty().sortedByDescending { it.gained }
    val goal = vm.getGoalProgress(name)
    return OverviewUi(
        dgr = season?.avgDgr?.takeIf { !it.isNaN() && season.rounds > 0 },
        form = d.stats.latestForm,
        bestDgr = counted.maxOfOrNull { it.result.rating.overall },
        trend = d.ratingTrend.takeLast(8),
        trendCaption = S.allRoundsOf(seasonRounds.size, year),
        bestRound = best?.result?.total?.toString(),
        bestRel = best?.result?.relPar?.let { Fmt.relPar(it) },
        bestWhen = bestDates,
        avg = avgTotal?.let { Fmt.decimal(it, 1) },
        avgRel = avgRel?.let { Fmt.signed(it, 1) },
        spread = cp?.let { "±${Fmt.decimal(it.stdDev, 1)}" },
        range = cp?.let { S.rangeOf(Fmt.relPar(it.bestRelPar), Fmt.relPar(it.worstRelPar)) },
        front = cp?.front9Avg,
        back = cp?.back9Avg,
        coach = courseId?.let { vm.getScoutingReport(name, it) }.orEmpty(),
        coachFrom = S.fromRounds(counted.size),
        sgTop = sg.take(3).map { Triple("${S.hole} ${it.number}", S.parMeters(it.par, vm.state.value.courses.find { c -> c.id == courseId }?.holes?.find { h -> h.number == it.number }?.distance ?: 0), it.gained) },
        sgLeast = sg.takeLast(3).reversed().filter { sg.size > 3 }.map { "${S.hole} ${it.number}" to it.gained },
        goalLine = "${S.roundsSoFar(seasonRounds.size, year)} ${S.noTarget}",
        goal = goal?.let { it.current to it.target },
    )
}

private fun buildHoles(vm: GameViewModel, name: String, courseId: String?, selected: Int?): HolesUi {
    val d = vm.getPlayerDetail(name)
    val course = vm.state.value.courses.find { it.id == courseId }
    val perf = d.holePerf
    val stats = courseId?.let { vm.getCourseStats(it) }
    val kings = courseId?.let { vm.holeKingsOf(it) }.orEmpty()
    fun detailOf(n: Int): HoleDetailUi? {
        val p = perf.find { it.number == n } ?: return null
        val h = course?.holes?.find { it.number == n }
        val g = stats?.holes?.find { it.hole.number == n }
        return HoleDetailUi(
            number = n,
            parLine = S.parMeters(p.par, h?.distance ?: 0),
            vsPar = p.avgVsPar,
            yourAvg = Fmt.decimal(p.avgScore, 1),
            groupAvg = g?.let { Fmt.decimal(it.avgScore, 1) } ?: "–",
            yourBest = p.bestScore.toString(),
            king = kings[n],
        )
    }
    val dream = courseId?.let { vm.getDreamRound(name, it) }
    val realBest = d.rounds.filter { it.game.isCounted && it.game.courseId == courseId }.minOfOrNull { it.result.total }
    val worst = perf.filter { it.played > 0 }.maxByOrNull { it.avgVsPar }
    return HolesUi(
        cells = perf.map { HoleCellUi(it.number, it.par, if (it.played > 0) it.avgVsPar else null) },
        rounds = d.rounds.count { it.game.isCounted && it.game.courseId == courseId },
        detail = selected?.let(::detailOf),
        kingsOf = kings.filterValues { it == name }.keys.sorted(),
        dream = dream?.let { DreamUi(it.dreamTotal, it.dreamTotal - it.par, it.perHoleBest, realBest?.let { r -> S.betterThanReal(r - it.dreamTotal, r) }) },
        targets = courseId?.let { vm.getHoleTargets(name, it) }.orEmpty().map { TargetUi(it.number, it.par, it.target, it.attack) },
        kryptonite = worst?.takeIf { it.avgVsPar > 0.5f }?.let { detailOf(it.number) },
    )
}

private fun buildRivals(vm: GameViewModel, name: String): RivalsUi {
    val history = vm.state.value.gameHistory
    val rivals = vm.getRivalries(name).sortedByDescending { it.meetings }
    val ledger = vm.getBeerLedger()
    val belts = vm.getBelts().filter { it.holder == name || it.opponent == name }
    val tapes = rivals.associate { it.opponent to rivalryTape(history, name, it.opponent) { g -> vm.holesForGame(g) } }
    val closest = tapes.values.mapNotNull { t -> t.closest?.let { t to it } }.minByOrNull { abs(it.second.margin) }
    val rows = rivals.map { r ->
        val t = tapes[r.opponent]
        val belt = belts.find { (it.holder == name && it.opponent == r.opponent) }
        val owes = ledger.find { it.debtor == r.opponent && it.creditor == name }?.beers
        val iOwe = ledger.find { it.debtor == name && it.creditor == r.opponent }?.beers
        RivalRowUi(
            name = r.opponent,
            wl = "${r.wins}–${r.losses}",
            closest = t?.closest?.let { S.closestBy(abs(it.margin)) },
            belt = belt?.defenses,
            beers = owes?.let { S.owesYouN(it) } ?: iOwe?.let { S.youOweN(it) },
        )
    }
    return RivalsUi(
        record = "${rivals.sumOf { it.wins }}–${rivals.sumOf { it.losses }}",
        belts = "${belts.count { it.holder == name }}/${belts.size}",
        owed = ledger.filter { it.creditor == name }.sumOf { it.beers },
        closest = closest?.let { S.closestCall(Fmt.shortDate(it.second.gameId)) },
        closestLine = closest?.let { (t, m) -> "${S.beltVs(t.b)} · " + if (m.margin > 0) S.wonBy(m.margin) else S.lostBy(-m.margin) },
        rows = rows,
    )
}

private fun buildTrophies(vm: GameViewModel, name: String, courseId: String?): TrophiesUi {
    val all = courseId?.let { vm.getAchievements(name, it) }.orEmpty()
    val have = all.filter { it.unlocked }.sortedByDescending { it.def.tier.ordinal }
    val todo = all.filterNot { it.unlocked }.sortedByDescending { it.fraction }
    return TrophiesUi(
        unlocked = have.size,
        total = all.size,
        tiers = AchTier.entries.reversed().map { t -> "${tierName(t)} ${have.count { it.def.tier == t }}/${all.count { it.def.tier == t }}" },
        have = have.map { TrophyUi(it.def.name, tierName(it.def.tier), null, null, 1f, true) },
        todo = todo.map { TrophyUi(it.def.name, tierName(it.def.tier), it.def.desc, "${it.current}/${it.def.target}", it.fraction, false) },
    )
}

