package com.discgolf.ljubljana.ui.screens.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.discgolf.ljubljana.data.RoundFormat
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.formatsFor
import com.discgolf.ljubljana.data.holesOf
import com.discgolf.ljubljana.data.minPlayers
import com.discgolf.ljubljana.ui.components.DestructiveConfirmDialog
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.SettingsRow
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel

/** The label a format has on this course ("Front 9"). */
internal fun RoundFormat.title(holes: Int): String = when (this) {
    RoundFormat.FULL -> S.formatFull(holes)
    RoundFormat.FRONT -> S.formatFront(holes / 2)
    RoundFormat.BACK -> S.formatBack(holes - holes / 2)
    RoundFormat.REVERSE -> S.formatReverse
}

/** What "Next" and "Rematch" wait on while an unfinished round is saved. */
private enum class Pending { NEXT, REMATCH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewRoundRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    LaunchedEffect(state.courses, state.activeCourse) { vm.prepareNewRound() }
    val course = state.activeCourse?.takeIf { c -> state.courses.any { it.id == c.id } }
    if (course == null) {
        if (state.courses.isEmpty()) NoCoursesScreen(onAddCourse = vm::startNewCourse)
        return
    }

    var choosingCourse by rememberSaveable { mutableStateOf(false) }
    var addingPlayer by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<Pending?>(null) }

    val shown = (state.savedPlayers + state.players.filterNot { it in state.savedPlayers })
    val ui = NewRoundUi(
        courseName = course.name,
        holes = course.totalHoles,
        par = course.totalPar,
        rematch = vm.rematchLineup()?.players,
        formats = formatsFor(course).map { FormatOption(it, it.title(course.totalHoles), it.holesOf(course).sumOf { h -> h.par }) },
        format = state.setupFormat,
        challenger = state.challengerMode,
        players = shown.map { PlayerChoice(it, it in state.players) },
        minPlayers = minPlayers(state.challengerMode),
    )

    fun go(what: Pending) {
        if (state.resumable != null) { pending = what; return }
        when (what) {
            Pending.NEXT -> vm.randomizeOrder()
            Pending.REMATCH -> vm.rematch()
        }
    }

    NewRoundScreen(ui = ui, onAction = { action ->
        when (action) {
            NewRoundAction.ChangeCourse -> choosingCourse = true
            NewRoundAction.Rematch -> go(Pending.REMATCH)
            is NewRoundAction.SetFormat -> vm.setFormat(action.format)
            is NewRoundAction.SetChallenger -> vm.setChallenger(action.on)
            NewRoundAction.Reroll -> vm.rerollChallenger()
            is NewRoundAction.TogglePlayer -> vm.togglePlayer(action.name)
            NewRoundAction.AddPlayer -> addingPlayer = true
            NewRoundAction.Next -> go(Pending.NEXT)
        }
    })

    if (choosingCourse) {
        val look = dsLook()
        ModalBottomSheet(
            onDismissRequest = { choosingCourse = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (look == DsLook.DAYLIGHT) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(bottom = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                CardTitle(S.chooseCourse, Modifier.padding(horizontal = Space.l).semantics { heading() })
                state.courses.forEach { c ->
                    SettingsRow(
                        icon = if (c.id == course.id) AppIcons.Check else AppIcons.Course,
                        title = c.name,
                        subtitle = "${S.holes(c.totalHoles)} · ${S.parShort(c.totalPar)}",
                        onClick = { vm.setSetupCourse(c); choosingCourse = false },
                    )
                }
                SettingsRow(icon = AppIcons.Add, title = S.addCourse, onClick = { choosingCourse = false; vm.startNewCourse() })
            }
        }
    }

    if (addingPlayer) {
        var name by rememberSaveable { mutableStateOf("") }
        fun add() { if (name.isNotBlank()) { vm.addPlayer(name); addingPlayer = false } }
        AlertDialog(
            onDismissRequest = { addingPlayer = false },
            title = { Text(S.newPlayerTitle) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text(S.playerName) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = { TextButton(onClick = { add() }, enabled = name.isNotBlank()) { Text(S.add) } },
            dismissButton = { TextButton(onClick = { addingPlayer = false }) { Text(S.cancel) } },
        )
    }

    // An unfinished round is saved: a new one asks first, so it never silently replaces it.
    val unfinished = state.resumable
    val waiting = pending
    if (waiting != null && unfinished != null) {
        DestructiveConfirmDialog(
            title = S.unfinishedTitle,
            body = S.unfinishedBody(unfinished.activeCourse.name, unfinished.currentHole, unfinished.playingHoles.size),
            confirmLabel = S.discardAndStart,
            onConfirm = {
                pending = null
                vm.discardResumable()
                if (waiting == Pending.NEXT) vm.randomizeOrder() else vm.rematch()
            },
            onDismiss = { pending = null },
            safeLabel = S.resumeInstead,
            onSafe = { pending = null; vm.resumeGame() },
        )
    }
}

@Composable
fun TeeOrderRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val players = state.players
    val predictionsOn = state.challengerMode == null && state.halfRound == null && players.size >= 3
    var chosen by rememberSaveable { mutableStateOf("") }
    val picking = chosen.takeIf { it in players } ?: players.firstOrNull() ?: ""
    val pick = state.predictions[picking]
    val done = state.predictions.filterValues { it.winner.isNotBlank() && it.loser.isNotBlank() }.keys

    val format = if (state.challengerMode != null) S.challengerName(state.challengerMode!!.id)
    else state.setupFormat.title(course.totalHoles)
    val ui = TeeOrderUi(
        subtitle = "${course.name} · $format · ${S.playersCount(players.size)}",
        order = state.throwOrder,
        predictions = if (predictionsOn) PredictionsUi(players, picking, pick?.winner?.ifBlank { null }, pick?.loser?.ifBlank { null }, done) else null,
    )

    // Once a predictor has both picks, hand the phone to the next one still to pick.
    fun advanceIfDone(winner: String, loser: String) {
        if (winner.isBlank() || loser.isBlank()) return
        val next = players.firstOrNull { it != picking && it !in done }
        if (next != null) chosen = next
    }

    TeeOrderScreen(ui = ui, onAction = { action ->
        when (action) {
            TeeOrderAction.Back -> vm.back()
            TeeOrderAction.Shuffle -> vm.reshuffle()
            is TeeOrderAction.Picking -> chosen = action.predictor
            is TeeOrderAction.Winner -> {
                val w = if (pick?.winner == action.name) "" else action.name
                val l = pick?.loser.orEmpty().takeIf { it != w }.orEmpty()
                vm.setPrediction(picking, w, l)
                advanceIfDone(w, l)
            }
            is TeeOrderAction.Loser -> {
                val l = if (pick?.loser == action.name) "" else action.name
                val w = pick?.winner.orEmpty().takeIf { it != l }.orEmpty()
                vm.setPrediction(picking, w, l)
                advanceIfDone(w, l)
            }
            TeeOrderAction.TeeOff -> vm.startGame()
        }
    })
}
