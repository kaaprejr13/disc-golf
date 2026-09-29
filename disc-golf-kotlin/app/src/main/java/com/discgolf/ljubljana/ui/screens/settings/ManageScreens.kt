package com.discgolf.ljubljana.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.DEFAULT_COURSE
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.DestructiveConfirmDialog
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgIconButton
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.EmptyState
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.RatingPill
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel

// Settings › Courses, Edit course and Players, in the Daylight/Neon card style.

@Composable
fun ManageCoursesScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var deleting by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = S.coursesTitle, onBack = vm::back)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            items(state.courses, key = { it.id }) { course ->
                DsCard(onClick = { vm.editCourse(course) }, contentPadding = PaddingValues(start = Space.l, end = Space.s, top = Space.s, bottom = Space.s)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        StickerBadge(AppIcons.Course, StickerKind.NEUTRAL)
                        Column(Modifier.weight(1f)) {
                            CardTitle(course.name)
                            CardCaption("${S.holes(course.totalHoles)} · ${S.parShort(course.totalPar)}")
                        }
                        if (course.id != DEFAULT_COURSE.id) {
                            IconButton(onClick = { deleting = course.id }) { Icon(AppIcons.Delete, S.delete, tint = MaterialTheme.colorScheme.error) }
                        } else Icon(AppIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = Space.m))
                    }
                }
            }
        }
        PrimaryCta(S.createNewCourse, onClick = vm::startNewCourse, icon = AppIcons.Add, modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s))
    }
    deleting?.let { id ->
        DestructiveConfirmDialog(
            title = S.deleteCourseTitle, body = S.deleteRoundBody, confirmLabel = S.delete,
            onConfirm = { deleting = null; vm.deleteCourse(id) }, onDismiss = { deleting = null },
        )
    }
}

@Composable
fun EditCourseScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.editingCourse ?: return
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = if (course.name.isBlank()) S.newCourse else course.name, subtitle = "${S.holes(course.totalHoles)} · ${S.parShort(course.totalPar)}", onBack = vm::back)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            item(key = "name") {
                OutlinedTextField(
                    value = course.name, onValueChange = vm::updateEditingCourseName,
                    label = { Text(S.courseName) }, placeholder = { Text(S.courseNameHint) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "count") {
                DsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            CardTitle(S.numberOfHoles)
                            CardCaption("${S.holes(course.totalHoles)} · ${S.parShort(course.totalPar)}")
                        }
                        Stepper(course.totalHoles, onMinus = { vm.updateEditingHoleCount(course.totalHoles - 1) }, onPlus = { vm.updateEditingHoleCount(course.totalHoles + 1) }, what = S.numberOfHoles)
                    }
                }
            }
            itemsIndexed(course.holes, key = { i, _ -> "h$i" }) { i, hole ->
                DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    CardTitle("${S.hole} ${hole.number}")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        Column(Modifier.weight(1f)) {
                            CardCaption(S.par)
                            Stepper(hole.par, onMinus = { vm.updateEditingHole(i, par = (hole.par - 1).coerceAtLeast(1)) }, onPlus = { vm.updateEditingHole(i, par = hole.par + 1) }, what = "${S.hole} ${hole.number} ${S.par}")
                        }
                        Column(Modifier.width(96.dp)) {
                            CardCaption(S.distanceM)
                            var dist by remember(hole.distance) { mutableStateOf(if (hole.distance > 0) "${hole.distance}" else "") }
                            OutlinedTextField(
                                value = dist,
                                onValueChange = { v -> dist = v.filter { it.isDigit() }.take(4); vm.updateEditingHole(i, distance = dist.toIntOrNull() ?: 0) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            )
                        }
                    }
                    CardCaption(S.difficulty)
                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        (1..5).forEach { d ->
                            val on = d <= hole.difficulty
                            Box(
                                Modifier.size(Space.touch).clip(CircleShape)
                                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .selectable(selected = d == hole.difficulty, role = Role.RadioButton) { vm.updateEditingHole(i, difficulty = d) }
                                    .semantics { contentDescription = "${S.difficulty} $d ${S.ofN(5)}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$d", style = NumberStyles.inline.copy(fontWeight = FontWeight.Bold), color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        PrimaryCta(S.saveCourse, onClick = vm::saveCourse, icon = AppIcons.Check, enabled = course.name.isNotBlank(), modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s))
    }
}

@Composable
private fun Stepper(value: Int, onMinus: () -> Unit, onPlus: () -> Unit, what: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DgIconButton(AppIcons.Remove, contentDescription = "${S.oneLess} · $what", onClick = onMinus)
        Text("$value", style = NumberStyles.inline.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        DgIconButton(AppIcons.Add, contentDescription = "${S.oneMore} · $what", onClick = onPlus)
    }
}

@Composable
fun ManagePlayersScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var nameInput by remember { mutableStateOf("") }
    var editingPlayer by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val stats = remember(state.gameHistory) { vm.getPlayerStats() }
    fun add() { if (nameInput.isNotBlank()) { vm.addSavedPlayer(nameInput); nameInput = ""; focusManager.clearFocus() } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = S.playersTitle, subtitle = S.playersCount(state.savedPlayers.size), onBack = vm::back)
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.l), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            OutlinedTextField(
                value = nameInput, onValueChange = { if (it.length <= 20) nameInput = it },
                label = { Text(S.newPlayerName) }, singleLine = true, modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            TonalButton(text = null, icon = AppIcons.Add, onClick = { add() }, contentDescription = S.add)
        }
        if (state.savedPlayers.isEmpty()) {
            EmptyState(AppIcons.PersonAdd, S.noPlayersYet, S.yourCrewBody, modifier = Modifier.padding(Space.l))
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.m, bottom = Space.l),
            ) {
                item(key = "list") {
                    DsCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
                        state.savedPlayers.forEachIndexed { idx, player ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val st = stats.find { it.name == player }
                            if (editingPlayer == player) {
                                Row(Modifier.padding(Space.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                                    OutlinedTextField(
                                        value = editText, onValueChange = { editText = it }, singleLine = true, modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { vm.renameSavedPlayer(player, editText); editingPlayer = null; focusManager.clearFocus() }),
                                    )
                                    IconButton(onClick = { vm.renameSavedPlayer(player, editText); editingPlayer = null }) { Icon(AppIcons.Check, S.save, tint = MaterialTheme.colorScheme.primary) }
                                    IconButton(onClick = { editingPlayer = null }) { Icon(AppIcons.Close, S.cancel) }
                                }
                            } else {
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = Space.l, end = Space.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                                ) {
                                    PlayerAvatar(player, size = 40.dp)
                                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                                        CardTitle(player)
                                        st?.let { CardCaption("${S.games(it.games)} · ${Fmt.signed(it.avgRelPar, 1)}") }
                                    }
                                    st?.let { RatingPill(it.avgRating) }
                                    IconButton(onClick = { editingPlayer = player; editText = player }) { Icon(AppIcons.Edit, "${S.edit} $player") }
                                    IconButton(onClick = { deleting = player }) { Icon(AppIcons.Delete, "${S.delete} $player", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    deleting?.let { p ->
        DestructiveConfirmDialog(
            title = S.deletePlayerTitle(p), body = S.deleteRoundBody, confirmLabel = S.delete,
            onConfirm = { deleting = null; vm.removeSavedPlayer(p) }, onDismiss = { deleting = null },
        )
    }
}
