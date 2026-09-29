package com.discgolf.ljubljana.ui.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.ChallengerMode
import com.discgolf.ljubljana.data.RoundFormat
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.ActionChip
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DsLabel
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.EmptyState
import com.discgolf.ljubljana.ui.components.ds.LinkButton
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.Segment
import com.discgolf.ljubljana.ui.components.ds.SegmentedChoice
import com.discgolf.ljubljana.ui.components.ds.ToggleChip
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.components.ds.caps
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.components.ds.hairline
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.ui.theme.icon

// Play setup, step 1 (canvas: Play-Setup-1): the course, "same as last time", the format, an
// optional challenger rule and who's playing, then on to the tee order. Stateless: the route
// maps the ViewModel's draft round to NewRoundUi.

/** One format the course offers: "Front 9" over "par 28". */
data class FormatOption(val format: RoundFormat, val title: String, val par: Int)

/** A player chip: in the round or not. */
data class PlayerChoice(val name: String, val selected: Boolean)

data class NewRoundUi(
    val courseName: String,
    val holes: Int,
    val par: Int,
    val rematch: List<String>?,
    val formats: List<FormatOption>,
    val format: RoundFormat,
    val challenger: ChallengerMode?,
    val players: List<PlayerChoice>,
    val minPlayers: Int,
) {
    val playing: Int get() = players.count { it.selected }
    val canContinue: Boolean get() = playing >= minPlayers
}

sealed interface NewRoundAction {
    data object ChangeCourse : NewRoundAction
    data object Rematch : NewRoundAction
    data class SetFormat(val format: RoundFormat) : NewRoundAction
    data class SetChallenger(val on: Boolean) : NewRoundAction
    data object Reroll : NewRoundAction
    data class TogglePlayer(val name: String) : NewRoundAction
    data object AddPlayer : NewRoundAction
    data object Next : NewRoundAction
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewRoundScreen(ui: NewRoundUi, onAction: (NewRoundAction) -> Unit, modifier: Modifier = Modifier) {
    val look = dsLook()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = Space.l, end = Space.l, top = Space.xl, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            // Header: title, the course, and the way to change it.
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScreenTitle(S.newRound, look, Modifier.weight(1f))
                    LinkButton(S.changeCourse, onClick = { onAction(NewRoundAction.ChangeCourse) })
                }
                CardCaption(S.courseLine(ui.courseName, ui.holes, ui.par))
            }

            ui.rematch?.let { names -> RematchCard(names, onRematch = { onAction(NewRoundAction.Rematch) }) }

            // Format
            if (ui.formats.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    CardTitle(S.format, Modifier.semantics { heading() })
                    SegmentedChoice(
                        options = ui.formats.map { Segment(it.title, S.parShort(it.par)) },
                        selected = ui.formats.indexOfFirst { it.format == ui.format }.coerceAtLeast(0),
                        onSelect = { onAction(NewRoundAction.SetFormat(ui.formats[it].format)) },
                    )
                    if (ui.format != RoundFormat.FULL) CardCaption(S.notCountedNote)
                }
            }

            // Challenger
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                ChallengerSwitch(on = ui.challenger != null, onChange = { onAction(NewRoundAction.SetChallenger(it)) })
                ui.challenger?.let { mode ->
                    ChallengerCard(mode, onReroll = { onAction(NewRoundAction.Reroll) })
                    CardCaption(S.challengerNote)
                }
            }

            // Players
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardTitle(S.playersTitle, Modifier.weight(1f).semantics { heading() })
                    CardCaption(S.playingCount(ui.playing))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    ui.players.forEach { p ->
                        ToggleChip(p.name, p.selected, onToggle = { onAction(NewRoundAction.TogglePlayer(p.name)) })
                    }
                    ActionChip(S.addPlayer, AppIcons.PersonAdd, onClick = { onAction(NewRoundAction.AddPlayer) })
                }
                if (!ui.canContinue) CardCaption(S.needPlayers(ui.minPlayers))
            }
        }
        PrimaryCta(
            text = S.nextTeeOrder,
            onClick = { onAction(NewRoundAction.Next) },
            icon = AppIcons.Forward,
            enabled = ui.canContinue,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s),
        )
    }
}

/** The page title: Manrope 800 26 sp by day, condensed caps at night. A heading. */
@Composable
internal fun ScreenTitle(text: String, look: DsLook, modifier: Modifier = Modifier) {
    DsLabel(
        text = text,
        style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
        else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.01).sp),
        caps = look.caps,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.semantics { heading() },
    )
}

/** "Same as last time" with the names and a Rematch button that skips straight to the tee order. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RematchCard(names: List<String>, onRematch: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val accents = DgTheme.accents
    val look = dsLook()
    // Large text: the button goes under the names instead of squeezing them.
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.primaryContainer)
            .then(if (look == DsLook.SUN) Modifier.border(look.hairline, scheme.outlineVariant, RoundedCornerShape(20.dp)) else Modifier)
            .padding(Space.l),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Column(Modifier.weight(1f).widthIn(min = 180.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                S.rematchTitle,
                style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, lineHeight = 22.sp),
                color = scheme.onPrimaryContainer,
            )
            Text(
                names.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = scheme.onPrimaryContainer,
            )
        }
        Button(
            onClick = onRematch,
            modifier = Modifier.heightIn(min = Space.touch),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accents.cta, contentColor = accents.onCta),
            contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
        ) {
            Icon(AppIcons.Reroll, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(Space.s))
            Text(S.rematch, style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 20.sp))
        }
    }
}

/** "Challenger · Optional" with the switch; the whole row toggles and is one switch for TalkBack. */
@Composable
private fun ChallengerSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Space.touch)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        CardTitle(S.challenger)
        Text(
            S.optional,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.background(scheme.surfaceContainerHigh, RoundedCornerShape(8.dp)).padding(horizontal = Space.s, vertical = 2.dp),
        )
        Spacer(Modifier.weight(1f))
        Switch(
            checked = on,
            onCheckedChange = null,
            thumbContent = if (on) {
                { Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
            } else null,
        )
    }
}

/** The rolled rule: its icon, name and what it asks, with a reroll button. */
@Composable
private fun ChallengerCard(mode: ChallengerMode, onReroll: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
            .border(2.dp, scheme.primary, shape)
            .padding(start = Space.l, end = Space.m, top = Space.m, bottom = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Icon(mode.icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                S.challengerName(mode.id),
                style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, lineHeight = 22.sp),
                color = scheme.onSurface,
            )
            CardCaption(S.challengerDesc(mode.id))
        }
        TonalButton(text = null, icon = AppIcons.Reroll, onClick = onReroll, contentDescription = S.rerollChallenger)
    }
}

/** No course yet: nothing to set up until one is added. */
@Composable
fun NoCoursesScreen(onAddCourse: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(start = Space.l, end = Space.l, top = Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        ScreenTitle(S.newRound, dsLook())
        EmptyState(
            icon = AppIcons.Course,
            title = S.noCourses,
            body = S.noCoursesBody,
            action = { PrimaryCta(text = S.addCourse, onClick = onAddCourse, icon = AppIcons.Add) },
        )
    }
}
