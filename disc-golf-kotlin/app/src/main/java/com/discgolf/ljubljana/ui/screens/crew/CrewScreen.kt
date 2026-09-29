package com.discgolf.ljubljana.ui.screens.crew

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.PlayerStats
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.data.isCounted
import com.discgolf.ljubljana.ui.components.ds.DgIconButton
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.EmptyState
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.RatingPill
import com.discgolf.ljubljana.ui.components.ds.SecondaryButton
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.components.ds.hairline
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.ui.theme.formColor
import com.discgolf.ljubljana.ui.theme.formatForm
import com.discgolf.ljubljana.viewmodel.GameViewModel

// The Crew tab's first screen (canvas: Crew-List): everyone you play with, you first, sorted by
// rating, form or rounds; a tap opens the player's profile on top of this tab.

// ── Model (JVM-tested) ──────────────────────────────────────────────────────

/** One line of the Crew list. [dgr] and [form] are null until there are rounds to rate. */
data class CrewMember(
    val name: String,
    val rounds: Int,
    val dgr: Float?,
    val form: Float?,
    val handicap: Int?,
    val isMe: Boolean,
)

enum class CrewSort { DGR, FORM, ROUNDS }

/**
 * Everyone in the crew — saved players and anyone who played a counted round — with you ([me])
 * pinned first, then best first by [sort]. Players without a rated round sit at the end in
 * name order; ties go by name.
 */
fun crewMembers(
    saved: List<String>,
    stats: List<PlayerStats>,
    me: String?,
    sort: CrewSort,
    handicap: (String) -> Int? = { null },
): List<CrewMember> {
    val byName = stats.associateBy { it.name }
    val members = (saved + stats.map { it.name }).distinct().map { name ->
        val s = byName[name]?.takeIf { it.games > 0 }
        CrewMember(
            name = name,
            rounds = s?.games ?: 0,
            dgr = s?.avgRating,
            form = s?.latestForm,
            handicap = handicap(name),
            isMe = name == me,
        )
    }
    val byNameOrder = compareBy<CrewMember> { it.name.lowercase() }
    val order = when (sort) {
        CrewSort.DGR -> compareByDescending<CrewMember> { it.dgr }
        CrewSort.FORM -> compareByDescending<CrewMember> { it.form ?: Float.NEGATIVE_INFINITY }
        CrewSort.ROUNDS -> compareByDescending<CrewMember> { it.rounds }
    }.then(byNameOrder)
    val ordered = members.filter { it.dgr != null }.sortedWith(order) +
        members.filter { it.dgr == null }.sortedWith(byNameOrder)
    val mine = ordered.firstOrNull { it.isMe } ?: return ordered
    return listOf(mine) + ordered.filter { it !== mine }
}

// ── Screen ──────────────────────────────────────────────────────────────────

/** What the Crew screen shows. */
data class CrewUi(val members: List<CrewMember>, val summary: String)

@Composable
fun CrewScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var sort by rememberSaveable { mutableStateOf(CrewSort.DGR) }
    val homeCourse = state.courses.firstOrNull()?.id
    val ui = remember(state.gameHistory, state.savedPlayers, state.primaryPlayer, state.handicapEnabled, homeCourse, sort, S.lang) {
        val members = crewMembers(
            saved = state.savedPlayers,
            stats = vm.getPlayerStats(),
            me = state.primaryPlayer,
            sort = sort,
            handicap = { name ->
                if (state.handicapEnabled && homeCourse != null) vm.getHandicap(name, homeCourse)?.strokes else null
            },
        )
        CrewUi(members, S.crewSummary(members.size, state.gameHistory.count { it.isCounted }))
    }
    CrewContent(
        ui = ui,
        sort = sort,
        onSort = { sort = it },
        onOpenPlayer = vm::selectPlayer,
        onManagePlayers = { vm.navigateTo(Screen.MANAGE_PLAYERS) },
    )
}

/** The Crew list itself, without the ViewModel (previews and screenshot tests use this). */
@Composable
fun CrewContent(
    ui: CrewUi,
    sort: CrewSort,
    onSort: (CrewSort) -> Unit,
    onOpenPlayer: (String) -> Unit,
    onManagePlayers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.l, bottom = Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                    Text(S.crew, style = MaterialTheme.typography.headlineMedium, color = scheme.onSurface)
                    if (ui.members.isNotEmpty()) {
                        Text(ui.summary, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                }
                DgIconButton(AppIcons.PersonAdd, contentDescription = S.addPlayer, onClick = onManagePlayers)
            }
        }
        if (ui.members.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = AppIcons.Crew,
                    title = S.crewEmptyTitle,
                    body = S.crewEmptyBody,
                    action = { SecondaryButton(text = S.addPlayer, onClick = onManagePlayers, icon = AppIcons.PersonAdd) },
                )
            }
            return@LazyColumn
        }
        item(key = "sort") {
            val options = listOf(CrewSort.DGR to S.sortDgr, CrewSort.FORM to S.sortForm, CrewSort.ROUNDS to S.sortRounds)
            SingleChoiceSegmentedButtonRow(
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = S.sortBy },
            ) {
                options.forEachIndexed { i, (option, label) ->
                    SegmentedButton(
                        selected = sort == option,
                        onClick = { onSort(option) },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    ) { SegmentLabel(label) }
                }
            }
        }
        item(key = "list") {
            val shape = MaterialTheme.shapes.medium
            Column(
                Modifier
                    .clip(shape)
                    .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
                    .border(look.hairline, scheme.outlineVariant, shape),
            ) {
                ui.members.forEachIndexed { i, member ->
                    if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
                    CrewRow(member, onClick = { onOpenPlayer(member.name) })
                }
            }
        }
    }
}

/**
 * One player: avatar, name (with "You"), rounds and handicap, form (arrow and signed value, so
 * never colour alone) and the season DGR pill. One TalkBack stop that opens the profile.
 *
 * At large text the form and the pill move under the name: side by side they would leave the
 * name no room at all.
 */
@Composable
private fun CrewRow(member: CrewMember, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val stacked = LocalDensity.current.fontScale > 1.3f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        PlayerAvatar(member.name, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (member.isMe) YouChip()
            }
            val detail = buildList {
                add(if (member.rounds > 0) S.rounds(member.rounds) else S.notRatedYet)
                member.handicap?.let { add(S.handicapShort(it)) }
            }.joinToString(" · ")
            Text(detail, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 2)
            if (stacked) {
                Row(
                    modifier = Modifier.padding(top = Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    RatingPill(member.dgr ?: Float.NaN)
                    member.form?.let { FormMark(it) }
                }
            }
        }
        if (!stacked) {
            member.form?.let { FormMark(it) }
            RatingPill(member.dgr ?: Float.NaN)
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun YouChip() {
    val scheme = MaterialTheme.colorScheme
    Text(
        S.you,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = scheme.onPrimaryContainer,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(scheme.primaryContainer)
            .padding(horizontal = Space.s, vertical = 1.dp),
    )
}

/**
 * A sort option's label on one line: at large text a third of the width can't hold "Rounds",
 * so it steps down toward — never below — its size at 100 % text instead of being clipped.
 */
@Composable
private fun SegmentLabel(text: String) {
    val style = LocalTextStyle.current
    val fontScale = LocalDensity.current.fontScale
    val base = style.fontSize
    BasicText(
        text = text,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = if (fontScale > 1f && base.isSp) {
            TextAutoSize.StepBased(minFontSize = (base.value / fontScale).sp, maxFontSize = base, stepSize = 0.5.sp)
        } else null,
    )
}

/** Form since the last round: an arrow that points the way it went, then the signed value. */
@Composable
private fun FormMark(form: Float) {
    val shown = formatForm(form)
    val steady = shown.none { it == '+' || it == '-' }
    val (icon, label) = when {
        steady -> AppIcons.TrendFlat to S.formSteady
        form > 0f -> AppIcons.TrendUp to S.formUp
        else -> AppIcons.TrendDown to S.formDown
    }
    val color = formColor(form)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(16.dp))
        Text(shown, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1)
    }
}
