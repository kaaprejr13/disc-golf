package com.discgolf.ljubljana.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.data.SeasonRange
import com.discgolf.ljubljana.data.countedRounds
import com.discgolf.ljubljana.data.defaultCourse
import com.discgolf.ljubljana.data.stats.gameKey
import com.discgolf.ljubljana.data.stats.FeedItem
import com.discgolf.ljubljana.data.stats.FunText
import com.discgolf.ljubljana.data.stats.text
import com.discgolf.ljubljana.ui.components.DataProblemCard
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.SettingsRow
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val primary = state.primaryPlayer?.takeIf { it in state.savedPlayers }
    var picking by rememberSaveable { mutableStateOf(false) }
    var goalEditing by rememberSaveable { mutableStateOf(false) }

    // Shown once, then it's not news: the feed is marked seen when Home goes away.
    val latestVm by rememberUpdatedState(vm)
    DisposableEffect(Unit) { onDispose { latestVm.markFeedSeen() } }

    val now = remember { System.currentTimeMillis() }
    val ui = remember(state.gameHistory, primary, state.savedPlayers, state.resumable, state.seenKeys, state.seasonGoals, state.courses, state.lang) {
        buildHomeUi(vm, primary, now)
    }

    HomeScreen(
        ui = ui,
        onAction = { a ->
            when (a) {
                HomeAction.Settings -> vm.navigateTo(Screen.SETTINGS)
                HomeAction.StartRound -> vm.navigateTo(Screen.NEW_ROUND)
                HomeAction.Resume -> vm.resumeGame()
                HomeAction.DiscardResume -> vm.discardResumable()
                HomeAction.OpenProfile -> primary?.let { vm.selectPlayer(it) }
                is HomeAction.OpenRival -> primary?.let { vm.openRival(it, a.name) }
                HomeAction.OpenCourse -> state.courses.firstOrNull()?.let { vm.openCourseStats(defaultCourse(state.gameHistory, state.courses)?.id ?: it.id) }
                HomeAction.OpenBanter -> vm.openLeaderboard()
                is HomeAction.OpenRound -> state.gameHistory.find { it.id == a.gameId }?.let { vm.selectGame(it) }
                HomeAction.PickMe -> picking = true
                HomeAction.SetGoal -> goalEditing = true
            }
        },
        top = {
            if (state.dataProblem) {
                val files = remember(state.dataProblem) { vm.quarantinedFiles() }
                DataProblemCard(files) { vm.acknowledgeDataProblem() }
            }
        },
    )

    if (picking) {
        val look = dsLook()
        ModalBottomSheet(
            onDismissRequest = { picking = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (look == DsLook.DAYLIGHT) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(bottom = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                CardTitle(S.whichIsYou, Modifier.padding(horizontal = Space.l).semantics { heading() })
                state.savedPlayers.forEach { name ->
                    SettingsRow(icon = AppIcons.Person, title = name, onClick = { vm.setPrimaryPlayer(name); picking = false })
                }
            }
        }
    }

    if (goalEditing && primary != null) {
        GoalSettingDialog(
            initial = state.seasonGoals[primary]?.target ?: 20,
            onConfirm = { vm.setGoal(primary, it); goalEditing = false },
            onDismiss = { goalEditing = false },
        )
    }
}

/** Everything Home shows, from the stats engines. Pure reads; memoised by the caller. */
private fun buildHomeUi(vm: GameViewModel, primary: String?, now: Long): HomeUi {
    val s = vm.state.value
    val course = defaultCourse(s.gameHistory, s.courses)
    val resume = s.resumable?.let { ResumeUi(it.activeCourse.name, it.currentHole, it.playingHoles.size) }
    val feed = vm.homeFeed().map { f -> f.row(s.gameHistory.find { gameKey(it) == f.gameKey }?.id) }
    val newCount = vm.unseenRounds()
    val challenge = vm.currentChallenge().let { c ->
        ChallengeUi(
            label = S.monthChallenge(Fmt.monthName(now)),
            title = FunText.challengeTitle(c.kind),
            goal = FunText.challengeGoal(c.kind),
            progress = c.progress,
            target = c.target,
            line = FunText.challengeProgress(c),
        )
    }
    val onThisDay = vm.getOnThisDay()?.let { g ->
        val winner = g.players.minByOrNull { it.total }
        FeedRowUi("otd", "${S.onThisDay} · ${Fmt.roundDate(g)}", "${g.courseName} · ${winner?.name ?: ""} ${winner?.total ?: ""}", HomeTileIcon.RECORD, g.id)
    }

    if (primary == null) {
        return HomeUi(
            dayLine = dayLine(now, course?.name),
            greeting = if (s.gameHistory.isEmpty()) S.hello else S.welcomeCrew,
            resume = resume, hero = null, tiles = emptyList(),
            feed = feed, feedNew = newCount, goal = null,
            challenge = challenge.takeIf { s.gameHistory.isNotEmpty() },
            onThisDay = null,
            pickMe = PickMeUi(s.savedPlayers, countedRounds(s.gameHistory).size),
            noRounds = s.gameHistory.isEmpty(),
            defaultCourse = course?.let { "${it.name} · ${S.parShort(it.totalPar)}" },
        )
    }

    val dash = vm.getDashboard()
    val season = vm.getLeaderboard(SeasonRange.THIS_YEAR).find { it.name == primary }
    val hero = season?.takeIf { it.rounds > 0 && !it.avgDgr.isNaN() }?.let { HeroUi(it.avgDgr, dash.primaryForm, dash.primaryTrend.takeLast(8)) }

    val tiles = buildList {
        add(HomeTileUi(S.winStreakLabel, dash.winStreak.toString(), S.winsInRow(dash.winStreak), HomeTileIcon.STREAK, HomeAction.OpenProfile))
        vm.getRivalries(primary).maxByOrNull { it.meetings }?.let { r ->
            val belt = vm.getBelt(primary, r.opponent)
            val sub = when (belt?.holder) {
                null -> S.rounds(r.meetings)
                primary -> S.beltHolder
                else -> S.beltWith(belt.holder)
            }
            add(HomeTileUi(S.versus(r.opponent), "${r.wins}–${r.losses}", sub, HomeTileIcon.BELT, HomeAction.OpenRival(r.opponent)))
        }
        course?.let { c ->
            countedRounds(s.gameHistory).filter { it.courseId == c.id }
                .flatMap { g -> g.players.map { g to it } }
                .minWithOrNull(compareBy({ it.second.total }, { it.first.id }))
                ?.let { (g, p) ->
                    add(HomeTileUi(S.courseRecordLabel, p.total.toString(), "(${Fmt.relPar(p.relPar)}) · ${p.name}", HomeTileIcon.RECORD, HomeAction.OpenCourse))
                }
        }
        val ledger = vm.getBeerLedger()
        val owedToMe = ledger.filter { it.creditor == primary }
        val iOwe = ledger.filter { it.debtor == primary }
        if (owedToMe.isNotEmpty() || iOwe.isNotEmpty()) {
            val inn = owedToMe.sumOf { it.beers }
            val out = iOwe.sumOf { it.beers }
            val (value, sub) = when {
                inn > out -> (inn - out).toString() to S.owesYou(owedToMe.maxBy { it.beers }.debtor)
                out > inn -> (out - inn).toString() to S.youOwe(iOwe.maxBy { it.beers }.creditor)
                else -> "0" to S.allSquare
            }
            add(HomeTileUi(S.beersOwedLabel, value, sub, HomeTileIcon.BEER, HomeAction.OpenBanter, valueIsBeer = true))
        }
    }

    return HomeUi(
        dayLine = dayLine(now, course?.name),
        greeting = S.hi(primary),
        resume = resume,
        hero = hero,
        tiles = if (dash.totalRounds == 0) emptyList() else tiles,
        feed = feed,
        feedNew = newCount,
        goal = vm.getGoalProgress(primary)?.let { it.current to it.target },
        challenge = challenge.takeIf { s.gameHistory.isNotEmpty() },
        onThisDay = onThisDay,
        pickMe = null,
        noRounds = s.gameHistory.isEmpty(),
        defaultCourse = course?.name,
    )
}

private fun dayLine(now: Long, place: String?): String =
    listOfNotNull(Fmt.weekday(now), place).joinToString(" · ")

private fun FeedItem.row(gameId: Long?): FeedRowUi {
    val headline = headline
    return FeedRowUi(
        key = gameKey,
        title = headline?.text() ?: text(),
        sub = if (headline != null) "${text()} · $courseName" else "$courseName · $date",
        icon = if (headline != null) HomeTileIcon.BELT else HomeTileIcon.RECORD,
        gameId = gameId,
    )
}

