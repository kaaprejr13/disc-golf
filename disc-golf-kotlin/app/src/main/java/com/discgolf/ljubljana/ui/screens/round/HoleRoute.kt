package com.discgolf.ljubljana.ui.screens.round

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.discgolf.ljubljana.data.ChallengerMode
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.RoundProgress
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.data.relPar
import com.discgolf.ljubljana.data.stats.FunText
import com.discgolf.ljubljana.data.stats.Moment
import com.discgolf.ljubljana.ui.components.DestructiveConfirmDialog
import com.discgolf.ljubljana.ui.components.ScorePickerDialog
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.viewmodel.GameViewModel
import kotlinx.coroutines.launch

/** Which sheet is up over the hole screen. */
private enum class RoundSheet { EXIT, SCORECARD }

/** How long taps on the player rows are ignored after they re-sort, so a thumb can't hit the wrong player. */
private const val REORDER_GUARD_MS = 300L

/** A score this far over par is asked about once before it's kept (a slip of the thumb). */
private const val BLOW_UP_OVER_PAR = 5

/**
 * The hole screen wired to the round: entries, save with undo, the ace and blow-up checks, the
 * exit and scorecard sheets, and the finish review on the last hole. Keeps the screen on while
 * it's showing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoleRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val holes = state.playingHoles
    val course = state.activeCourse
    if (course == null || holes.isEmpty() || state.throwOrder.isEmpty()) return
    val position = state.currentHole.coerceIn(1, holes.size)
    val hole = holes[position - 1]
    val progress = RoundProgress(state.throwOrder, state.scores, state.holeScores, position, state.throwOrderHistory)
    val relPar = remember(state.scores, holes, state.throwOrder, position) { progress.relPar(holes) }

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var sheet by rememberSaveable { mutableStateOf<RoundSheet?>(null) }
    var reviewing by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    var acePending by rememberSaveable { mutableStateOf<String?>(null) }
    var blowUp by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    // Blow-ups already confirmed on this hole ("Bodo:9"), so "Keep it" isn't asked twice.
    var keptBlowUps by remember(position) { mutableStateOf(emptySet<String>()) }
    var fix by remember { mutableStateOf<ScoreFix?>(null) }
    var rowsLockedUntil by remember { mutableLongStateOf(0L) }

    // The phone stays awake while a hole is on screen: scores go in between throws.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // After hole 1 back asks first (the exit sheet); on the review it returns to the last hole.
    BackHandler(enabled = reviewing || position > 1) {
        if (reviewing) reviewing = false else sheet = RoundSheet.EXIT
    }

    val intel = remember(position, state.gameHistory, course.id, state.primaryPlayer) { vm.holeIntelLine() }
    val banter = remember(position, state.scores, state.gameHistory) { vm.liveBanter()?.let(::banterUi) }
    val ui = HoleUi(
        courseName = course.name,
        holeNumber = hole.number,
        position = position,
        holesTotal = holes.size,
        par = hole.par,
        distance = hole.distance,
        difficulty = hole.difficulty,
        intel = intel,
        standings = if (position > 1) standingsOf(state.throwOrder, relPar) else emptyList(),
        rows = state.throwOrder.map { p ->
            HoleRowUi(
                name = p,
                entry = state.holeScores[p] ?: hole.par,
                total = state.scores[p]?.sum() ?: 0,
                relPar = relPar[p] ?: 0,
            )
        },
        banter = banter,
        challenger = state.challengerMode?.let { S.challengerName(it.id) },
        jokerHole = state.challengerMode == ChallengerMode.JOKER_HOLES && position in state.jokerHoles,
        sunOn = state.themePref == ThemePref.HIGH_CONTRAST,
    )

    fun entryOf(player: String) = state.holeScores[player] ?: hole.par
    fun rowsLocked() = SystemClock.uptimeMillis() < rowsLockedUntil
    fun lockRows() { rowsLockedUntil = SystemClock.uptimeMillis() + REORDER_GUARD_MS }

    fun save() {
        val tooMany = state.throwOrder.firstOrNull { p ->
            val v = entryOf(p)
            v >= hole.par + BLOW_UP_OVER_PAR && "$p:$v" !in keptBlowUps
        }
        if (tooMany != null) {
            blowUp = tooMany
            return
        }
        if (ui.isLastHole) {
            reviewing = true
            return
        }
        val afterHole = position + 1
        val saved = vm.saveHole() ?: return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        lockRows()
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(S.holeSaved(saved), actionLabel = S.undo, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                vm.undoLastHole(afterHole)
                lockRows()
            }
        }
    }

    fun onAction(action: HoleAction) {
        when (action) {
            is HoleAction.Decrease -> if (!rowsLocked()) {
                if (entryOf(action.player) == 2) {
                    acePending = action.player
                } else {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    vm.updateHoleScore(action.player, -1)
                }
            }
            is HoleAction.Increase -> if (!rowsLocked()) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                vm.updateHoleScore(action.player, +1)
            }
            is HoleAction.PickScore -> if (!rowsLocked()) picking = action.player
            HoleAction.Save -> save()
            HoleAction.Exit -> sheet = RoundSheet.EXIT
            HoleAction.ToggleSun -> vm.toggleSun()
            HoleAction.OpenScorecard -> { fix = null; sheet = RoundSheet.SCORECARD }
        }
    }

    if (reviewing) {
        val best = remember(course.id, state.gameHistory) { vm.getCourseBestTotal(course.id) }
        val counts = state.challengerMode == null && state.halfRound == null
        FinishReview(
            courseName = course.name,
            dateLabel = remember { Fmt.shortDate(System.currentTimeMillis()) },
            holesTotal = holes.size,
            rows = vm.finishLines().map {
                FinishRowUi(it.rank, it.name, it.strokes, it.relPar, it.rating, record = counts && best != null && it.strokes < best)
            },
            lastHole = hole,
            lastEntries = state.throwOrder.map { LastHoleEntry(it, entryOf(it)) },
            onBack = { reviewing = false },
            onFullScorecard = { fix = null; sheet = RoundSheet.SCORECARD },
            onSave = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                vm.finishRound()
            },
        )
    } else {
        HoleScreen(ui = ui, onAction = ::onAction, snackbar = snackbar)
    }

    // ── Sheets ──────────────────────────────────────────────────────────────
    val look = dsLook()
    val sheetColor = if (look == DsLook.DAYLIGHT) MaterialTheme.colorScheme.surfaceContainerLowest
    else MaterialTheme.colorScheme.surfaceContainerHigh
    when (sheet) {
        RoundSheet.EXIT -> {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            fun close() = scope.launch { sheetState.hide() }.invokeOnCompletion { sheet = null }
            ModalBottomSheet(onDismissRequest = { sheet = null }, sheetState = sheetState, containerColor = sheetColor) {
                ExitSheetContent(
                    ui = ui,
                    onKeepPlaying = { close() },
                    onLeave = { sheet = null; vm.leaveRound() },
                    onDiscard = { confirmDiscard = true },
                )
            }
        }
        RoundSheet.SCORECARD -> {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            // On the review the last hole's entries are part of the card and can be fixed too.
            val editable = if (reviewing) position else position - 1
            val order = state.throwOrderHistory.firstOrNull()?.filter { it in state.throwOrder } ?: state.throwOrder
            val rows = order.map { p ->
                val saved = state.scores[p].orEmpty()
                ScorecardRow(p, List(holes.size) { i ->
                    when {
                        i < saved.size -> saved[i]
                        reviewing && i == position - 1 -> entryOf(p)
                        else -> null
                    }
                })
            }
            ModalBottomSheet(onDismissRequest = { sheet = null; fix = null }, sheetState = sheetState, containerColor = sheetColor) {
                ScorecardSheetContent(
                    saved = editable,
                    holes = holes,
                    rows = rows,
                    currentIndex = position - 1,
                    fix = fix,
                    onCellClick = { r, h ->
                        if (h < editable) fix = ScoreFix(r, h, rows[r].scores[h] ?: holes[h].par)
                    },
                    onFixChange = { v -> fix = fix?.copy(value = v.coerceIn(1, 99)) },
                    onSaveFix = {
                        fix?.let { f ->
                            val player = rows[f.row].name
                            if (f.hole < position - 1) vm.fixScore(player, f.hole, f.value)
                            else vm.setHoleScore(player, f.value)
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        fix = null
                    },
                    onClose = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { sheet = null; fix = null }
                    },
                )
            }
        }
        null -> Unit
    }

    // ── Dialogs ─────────────────────────────────────────────────────────────
    picking?.let { player ->
        ScorePickerDialog(
            par = hole.par,
            current = entryOf(player),
            onPick = { v ->
                picking = null
                if (v == 1 && entryOf(player) != 1) acePending = player
                else vm.setHoleScore(player, v)
            },
            onDismiss = { picking = null },
        )
    }

    acePending?.let { player ->
        val pot = remember { vm.currentAcePot() }
        BasicAlertDialog(onDismissRequest = { acePending = null }) {
            AceCard(
                name = player,
                holeNumber = hole.number,
                distance = hole.distance,
                potLine = FunText.acePotHeadline(pot),
                onConfirm = {
                    acePending = null
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.setHoleScore(player, 1)
                },
                onDismiss = { acePending = null },
            )
        }
    }

    blowUp?.let { player ->
        val value = entryOf(player)
        BasicAlertDialog(onDismissRequest = { blowUp = null }) {
            BlowUpCard(
                title = S.unusualScoreTitle(value),
                body = S.unusualScoreBody(player, hole.number, hole.par),
                onKeep = {
                    keptBlowUps = keptBlowUps + "$player:$value"
                    blowUp = null
                    save()
                },
                onFix = {
                    blowUp = null
                    picking = player
                },
            )
        }
    }

    if (confirmDiscard) {
        DestructiveConfirmDialog(
            title = S.discardTitle,
            body = S.discardBody,
            confirmLabel = S.discardRoundAction,
            onConfirm = {
                confirmDiscard = false
                sheet = null
                vm.discardRound()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

/** Best against par first; ties keep the tee order. Leaders only once a hole is saved. */
internal fun standingsOf(order: List<String>, relPar: Map<String, Int>): List<StandingUi> {
    val best = order.minOfOrNull { relPar[it] ?: 0 } ?: return emptyList()
    return order.sortedBy { relPar[it] ?: 0 }.map { StandingUi(it, relPar[it] ?: 0, leader = (relPar[it] ?: 0) == best) }
}

/** The sticker for a banter line: belts are purple, pressure and records gold, streaks orange. */
internal fun banterUi(m: Moment): BanterUi = when (m) {
    is Moment.BeltOnTheLine -> BanterUi(FunText.moment(m), StickerKind.BELT, BanterIcon.BELT)
    is Moment.LeaderUnderPressure -> BanterUi(FunText.moment(m), StickerKind.GOLD, BanterIcon.PRESSURE)
    is Moment.HotStreak -> BanterUi(FunText.moment(m), StickerKind.STREAK, BanterIcon.STREAK)
    is Moment.RecordPace -> BanterUi(FunText.moment(m), StickerKind.GOLD, BanterIcon.RECORD)
    is Moment.Comeback -> BanterUi(FunText.moment(m), StickerKind.NEUTRAL, BanterIcon.COMEBACK)
}
