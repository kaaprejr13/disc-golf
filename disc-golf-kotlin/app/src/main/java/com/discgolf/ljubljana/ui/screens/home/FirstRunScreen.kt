package com.discgolf.ljubljana.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.ActionChip
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.ToggleChip
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.components.ds.hairline
import com.discgolf.ljubljana.ui.screens.setup.ScreenTitle
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.SyncSetup

// First run (canvas: FirstRun-1 Who are you, FirstRun-2 Your crew, FirstRun-3 Join your group):
// three short steps, each skippable, then Home. Shown once per phone, before the app shell.

private const val STEPS = 3

@Composable
fun FirstRunRoute(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var step by rememberSaveable { mutableIntStateOf(1) }
    var me by rememberSaveable { mutableStateOf(state.primaryPlayer ?: "") }
    var code by rememberSaveable { mutableStateOf("") }
    var codeError by rememberSaveable { mutableStateOf(false) }

    when (step) {
        1 -> FirstRunStep(
            step = 1,
            title = S.whoAreYou,
            body = S.whoAreYouBody,
            cta = S.continueText,
            ctaEnabled = me.isNotBlank(),
            onCta = { vm.addSavedPlayer(me); vm.setPrimaryPlayer(me.trim()); step = 2 },
            secondary = S.skip,
            onSecondary = { step = 2 },
        ) {
            WhoAreYou(players = state.savedPlayers, me = me, onPick = { me = it })
        }
        2 -> FirstRunStep(
            step = 2,
            title = S.yourCrew,
            body = S.yourCrewBody,
            cta = S.continueText,
            onCta = { step = 3 },
            secondary = S.skip,
            onSecondary = { step = 3 },
        ) {
            YourCrew(
                crew = state.savedPlayers.filterNot { it == state.primaryPlayer },
                onAdd = vm::addSavedPlayer,
            )
        }
        else -> FirstRunStep(
            step = 3,
            title = S.joinGroup,
            body = S.joinGroupBody,
            cta = S.connectFinish,
            ctaEnabled = code.isNotBlank() && !state.syncConfigured,
            onCta = {
                when (vm.configureSync(code.trim())) {
                    SyncSetup.STARTED -> vm.finishOnboarding()
                    else -> codeError = true
                }
            },
            secondary = S.playSolo,
            onSecondary = { vm.finishOnboarding() },
        ) {
            GroupCode(code = code, error = codeError, onCode = { code = it; codeError = false })
        }
    }
}

/** One step: progress, "1 of 3", the title and why, the content, then Continue and Skip. */
@Composable
internal fun FirstRunStep(
    step: Int,
    title: String,
    body: String,
    cta: String,
    onCta: () -> Unit,
    secondary: String,
    onSecondary: () -> Unit,
    ctaEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(scheme.background).imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = Space.l, end = Space.l, top = Space.xl, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                repeat(STEPS) { i ->
                    Box(
                        Modifier.weight(1f).height(6.dp).clip(CircleShape)
                            .background(if (i < step) scheme.primary else scheme.outlineVariant)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                CardCaption(S.stepOf(step, STEPS))
                ScreenTitle(title, dsLook())
                Text(body, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp), color = scheme.onSurfaceVariant)
            }
            content()
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            PrimaryCta(cta, onClick = onCta, enabled = ctaEnabled, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth().heightIn(min = Space.touch)) {
                Text(secondary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp))
            }
        }
    }
}

/** The group's players as radio rows, and a name field for someone new. */
@Composable
internal fun WhoAreYou(players: List<String>, me: String, onPick: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    var adding by rememberSaveable { mutableStateOf(players.isEmpty()) }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        players.forEach { name ->
            val on = name == me
            val shape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(shape)
                    .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
                    .border(if (on) 2.dp else look.hairline, if (on) scheme.primary else scheme.outlineVariant, shape)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(name) })
                    .padding(horizontal = Space.l, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                PlayerAvatar(name, size = 40.dp, modifier = Modifier.clearAndSetSemantics { })
                Text(name, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.sp), color = scheme.onSurface, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(24.dp).clip(CircleShape)
                        .background(if (on) scheme.primary else scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) Icon(AppIcons.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (adding) {
            OutlinedTextField(
                value = if (me in players) "" else me,
                onValueChange = { onPick(it.take(24)) },
                label = { Text(S.playerName) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            ActionChip(S.imNew, AppIcons.PersonAdd, onClick = { adding = true; onPick("") })
        }
    }
}

/** Add the people you play with; they're saved players, shared with the group. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun YourCrew(crew: List<String>, onAdd: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    fun add() { if (name.isNotBlank()) { onAdd(name.trim()); name = "" } }
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                label = { Text(S.playerName) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                modifier = Modifier.weight(1f),
            )
            TonalButton(text = null, icon = AppIcons.Add, onClick = { add() }, contentDescription = S.add)
        }
        if (crew.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardTitle(S.inYourCrew, Modifier.weight(1f))
                CardCaption(crew.size.toString())
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                crew.forEach { ToggleChip(it, selected = true, onToggle = {}) }
            }
        }
        CardCaption(S.namesSync)
    }
}

/** The group code field with a Paste button. */
@Composable
internal fun GroupCode(code: String, error: Boolean, onCode: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            OutlinedTextField(
                value = code,
                onValueChange = onCode,
                label = { Text(S.groupCodeLabel) },
                singleLine = true,
                isError = error,
                supportingText = if (error) ({ Text(S.codeNotRecognised) }) else null,
                modifier = Modifier.weight(1f),
            )
            TonalButton(text = S.paste, icon = AppIcons.Paste, onClick = { clipboard.getText()?.text?.let(onCode) })
        }
        CardCaption(S.offlineLater)
    }
}
