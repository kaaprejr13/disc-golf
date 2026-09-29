package com.discgolf.ljubljana.ui.screens.summary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.discgolf.ljubljana.data.ChallengerMode
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.GameRecord
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.isCounted
import com.discgolf.ljubljana.data.stats.Consequence
import com.discgolf.ljubljana.data.stats.text
import com.discgolf.ljubljana.ui.components.ShareCard
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.components.ds.ShareCaptureHost
import com.discgolf.ljubljana.ui.components.ds.ShareFormat
import com.discgolf.ljubljana.ui.components.ds.rememberShareCapture
import com.discgolf.ljubljana.util.shareBitmap
import com.discgolf.ljubljana.viewmodel.GameViewModel
import kotlinx.coroutines.launch

/** The match report for the round just saved. */
@Composable
fun MatchReportRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val game = state.finishedGameId?.let { id -> state.gameHistory.find { it.id == id } } ?: return
    MatchReportFor(vm, game, showRematch = true)
}

/** The match report of any saved [game]: the round just played, or one reopened later. */
@Composable
fun MatchReportFor(
    vm: GameViewModel,
    game: GameRecord,
    showRematch: Boolean,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val capture = rememberShareCapture()
    val ui = remember(game, state.lang, state.primaryPlayer, state.handicapEnabled, state.gameHistory.size) {
        buildReport(vm, game, state.primaryPlayer, state.handicapEnabled)
    }
    val awards = remember(game) { vm.getMatchAwardsFor(game) }

    MatchReportScreen(
        ui = ui,
        showRematch = showRematch,
        editable = onEdit != null,
        onAction = { a ->
            when (a) {
                ReportAction.Back -> vm.back()
                ReportAction.Share -> scope.launch { shareBitmap(context, capture.capture(), S.importFailed) }
                ReportAction.Rematch -> vm.rematch()
                is ReportAction.OpenPlayer -> vm.selectPlayer(a.name)
                is ReportAction.Vote -> vm.voteMvp(game.id, a.name)
                ReportAction.Edit -> onEdit?.invoke()
                ReportAction.Delete -> onDelete?.invoke()
            }
        },
    )
    ShareCaptureHost(capture, ShareFormat.PORTRAIT) {
        val par = game.players.firstOrNull()?.let { it.total - it.relPar } ?: 0
        ShareCard(
            game.courseName,
            Fmt.roundDate(game),
            ChallengerMode.fromId(game.challengerMode),
            game.players.sortedBy { it.total }.map { Triple(it.name, it.total, it.total - par) },
            awards,
        )
    }
}

private fun buildReport(vm: GameViewModel, game: GameRecord, primary: String?, handicaps: Boolean): MatchReportUi {
    val ranked = game.players.sortedWith(compareBy({ it.total }, { it.name }))
    val holes = game.courseHoles ?: vm.holesForGame(game).orEmpty()
    val par = holes.sumOf { it.par }.takeIf { it > 0 } ?: ranked.firstOrNull()?.let { it.total - it.relPar } ?: 0
    fun rankOf(total: Int) = 1 + ranked.count { it.total < total }
    val consequences = vm.consequencesOf(game)
    val pbs = consequences.filterIsInstance<Consequence.PersonalBest>().map { it.name }.toSet()
    val winners = ranked.filter { it.total == ranked.first().total }
    val headline = when {
        ranked.size == 1 -> S.soloRound(ranked.first().name)
        winners.size > 1 -> S.sharedWin(winners.joinToString(", ") { it.name })
        else -> S.winsBy(ranked[0].name, ranked[1].total - ranked[0].total)
    }
    val winnerDgr = ranked.firstOrNull()?.rating?.overall ?: Float.NaN
    val streak = consequences.filterIsInstance<Consequence.Streak>().firstOrNull { it.name == ranked.firstOrNull()?.name }?.wins

    val awards = vm.getMatchAwardsFor(game)
    val awardLines = ranked.mapNotNull { p ->
        val list = awards[p.name].orEmpty()
        list.minByOrNull { it.priority }?.let { AwardLineUi(p.name, list.size, it.name, it.positive) }
    }

    val net = if (handicaps && game.isCounted) {
        val rows = ranked.map { p ->
            val hcp = vm.getHandicap(p.name, game.courseId)?.strokes ?: 0
            Triple(p, hcp, p.relPar - hcp)
        }.sortedBy { it.third }
        if (rows.any { it.second > 0 }) {
            val (w, whcp, _) = rows.first()
            NetUi(
                winnerLine = S.winsNet(w.name),
                calc = S.netCalc(w.total, whcp, w.total - whcp),
                rows = rows.drop(1).map { it.first.name to it.third },
                detail = rows.drop(1).map { "${it.first.total}−${it.second}" },
            )
        } else null
    } else null

    val picks = game.social?.predictions.orEmpty().filterValues { it.winner.isNotBlank() || it.loser.isNotBlank() }
    val actualWinners = winners.map { it.name }.toSet()
    val lastTotal = ranked.lastOrNull()?.total
    val actualLast = ranked.filter { it.total == lastTotal }.map { it.name }.toSet()
    val predictions = picks.map { (who, pick) ->
        val w = pick.winner.takeIf { it.isNotBlank() }?.let { it to (it in actualWinners) }
        val l = pick.loser.takeIf { it.isNotBlank() }?.let { it to (it in actualLast) }
        PredictionUi(who, listOfNotNull(w, l).count { it.second }, listOfNotNull(w, l).size, w, l)
    }.sortedByDescending { it.hits }

    val mvp = if (game.isCounted && ranked.size >= 2) MvpUi(ranked.map { it.name }, vm.myMvpVote(game.id), game.social?.mvpVotes?.size ?: 0) else null

    val badges = consequences.filterIsInstance<Consequence.AchievementUnlocked>().map { it.text() }
    val changes = consequences.filterNot { it is Consequence.AchievementUnlocked }.map { it.text() }

    return MatchReportUi(
        title = S.matchReport,
        subtitle = "${Fmt.roundDate(game)} · ${game.courseName}",
        headline = headline,
        line = S.reportSub(ranked.size, par, if (winnerDgr.isNaN()) "–" else Fmt.dgr(winnerDgr)),
        streak = streak,
        challenger = ChallengerMode.fromId(game.challengerMode)?.let { S.challengerName(it.id) },
        counted = game.isCounted,
        podium = ranked.take(3).map { PodiumUi(rankOf(it.total), it.name, it.total, it.relPar) },
        rows = ranked.map { ReportRowUi(rankOf(it.total), it.name, it.name == primary, it.total, it.relPar, it.rating.overall, it.name in pbs) },
        changes = changes,
        badges = badges,
        awards = awardLines,
        awardsTotal = awards.values.sumOf { it.size },
        net = net,
        predictions = predictions,
        predictionsNote = if (predictions.isNotEmpty() && ranked.size >= 2)
            S.actualPodium(winners.joinToString(", ") { it.name }, actualLast.joinToString(", ")) else null,
        mvp = mvp,
        holes = holes,
        cards = ranked.map { p -> ScorecardRow(p.name, p.scores.map { it }) },
    )
}
