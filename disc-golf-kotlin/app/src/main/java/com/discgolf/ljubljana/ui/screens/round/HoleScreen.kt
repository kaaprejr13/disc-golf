package com.discgolf.ljubljana.ui.screens.round

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.DgIconButton
import com.discgolf.ljubljana.ui.components.ds.DsLabel
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.ScoreStepper
import com.discgolf.ljubljana.ui.components.ds.ScoreStrings
import com.discgolf.ljubljana.ui.components.ds.Sticker
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.caps
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.components.ds.hairline
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// The hole screen (canvas: Hole-Light, Hole-Dark, Hole-Sun): one tap per score, saved hole by
// hole on this screen. The tee order re-sorts in place after each hole, so there is no
// in-between page. Stateless: HoleRoute builds a HoleUi from the live round and handles actions.

/** One player in tee order: this hole's [entry], and their [total] and [relPar] over saved holes. */
data class HoleRowUi(val name: String, val entry: Int, val total: Int, val relPar: Int)

/** One pill of the running standings, best first. */
data class StandingUi(val name: String, val relPar: Int, val leader: Boolean)

/** The line of live banter under the players, as a sticker. */
data class BanterUi(val text: String, val kind: StickerKind, val icon: BanterIcon)

/** Which icon a banter line wears (a belt, a bolt for pressure, a flame for a hot streak …). */
enum class BanterIcon { BELT, PRESSURE, STREAK, RECORD, COMEBACK }

/**
 * Everything the hole screen shows. [holeNumber] is the course's number for the hole;
 * [position] is its place in this round (a back-nine start plays hole 10 at position 1).
 */
data class HoleUi(
    val courseName: String,
    val holeNumber: Int,
    val position: Int,
    val holesTotal: Int,
    val par: Int,
    val distance: Int,
    val difficulty: Int,
    val intel: String?,
    val standings: List<StandingUi>,
    val rows: List<HoleRowUi>,
    val banter: BanterUi? = null,
    val challenger: String? = null,
    val jokerHole: Boolean = false,
    val sunOn: Boolean = false,
) {
    val isLastHole: Boolean get() = position >= holesTotal

    /** Holes already saved (every hole before this one). */
    val saved: Int get() = position - 1
}

/** What the player did on the hole screen; HoleRoute decides what each one means. */
sealed interface HoleAction {
    data class Decrease(val player: String) : HoleAction
    data class Increase(val player: String) : HoleAction
    data class PickScore(val player: String) : HoleAction
    data object Save : HoleAction
    data object Exit : HoleAction
    data object ToggleSun : HoleAction
    data object OpenScorecard : HoleAction
}

/**
 * The hole screen. The header (exit, sun, scorecard) and the call to action stay put; the hole,
 * standings and players scroll between them when there are many players or the text is large.
 * Player rows are keyed by name, so after a save they slide into the new tee order instead of
 * jumping.
 */
@Composable
fun HoleScreen(
    ui: HoleUi,
    onAction: (HoleAction) -> Unit,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val look = dsLook()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        RoundHeader(
            title = S.roundHeader(ui.courseName),
            look = look,
            leading = { DgIconButton(AppIcons.Close, contentDescription = S.exitRound, onClick = { onAction(HoleAction.Exit) }) },
            trailing = {
                DgIconButton(
                    AppIcons.Sun,
                    contentDescription = S.sunMode,
                    onClick = { onAction(HoleAction.ToggleSun) },
                    modifier = Modifier.semantics { stateDescription = if (ui.sunOn) S.stateOn else S.stateOff },
                )
                DgIconButton(AppIcons.Scorecard, contentDescription = S.scorecard, onClick = { onAction(HoleAction.OpenScorecard) })
            },
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            item(key = "hole") { HoleHeading(ui, look) }
            item(key = "progress") { HoleProgress(position = ui.position, total = ui.holesTotal) }
            if (ui.standings.isNotEmpty()) item(key = "standings") { StandingsStrip(ui.standings) }
            itemsIndexed(ui.rows, key = { _, row -> "player:" + row.name }) { i, row ->
                PlayerHoleRow(
                    row = row,
                    hole = ui.position,
                    par = ui.par,
                    onTee = i == 0,
                    look = look,
                    onAction = onAction,
                    modifier = Modifier.animateItem(),
                )
            }
            ui.banter?.let { banter ->
                item(key = "banter") {
                    Sticker(text = banter.text, kind = banter.kind, icon = banter.icon.vector())
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            SnackbarHost(snackbar) { data -> RoundSnackbar(data) }
            PrimaryCta(
                text = if (ui.isLastHole) S.finishRoundCta else S.saveHoleNext(ui.holeNumber),
                onClick = { onAction(HoleAction.Save) },
                icon = if (ui.isLastHole) AppIcons.Par else AppIcons.Forward,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ── Header ──────────────────────────────────────────────────────────────────

/** The round's header row: round buttons on both sides of "Ljubljana · round". */
@Composable
internal fun RoundHeader(
    title: String,
    look: DsLook,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l - 2.dp, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        leading()
        DsLabel(
            text = title,
            style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 20.sp),
            caps = look.caps,
            maxLines = 2,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/**
 * The big hole number, par and distance, how hard the hole is and where it sits in the round,
 * then what the group knows about it. One heading for TalkBack ("Hole 9 of 18, par 4, 148 m,
 * difficulty: Hard, 4 of 5"); the challenger rule and a joker hole follow as stickers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HoleHeading(ui: HoleUi, look: DsLook) {
    val scheme = MaterialTheme.colorScheme
    val where = if (ui.holeNumber == ui.position) S.holeOf(ui.position, ui.holesTotal)
    else S.positionOf(ui.position, ui.holesTotal)
    val spoken = buildList {
        add(if (ui.holeNumber == ui.position) where else "${S.hole} ${ui.holeNumber}, $where")
        add(S.parDistance(ui.par, ui.distance))
        if (ui.difficulty > 0) add(S.difficultySpoken(ui.difficulty))
    }.joinToString(", ")
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(
            modifier = Modifier.clearAndSetSemantics { heading(); contentDescription = spoken },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Text(
                text = if (look.caps) ui.holeNumber.toString().padStart(2, '0') else ui.holeNumber.toString(),
                style = if (look.caps) NumberStyles.neonHero.copy(fontSize = 80.sp, lineHeight = 68.sp)
                else NumberStyles.hero.copy(fontSize = 72.sp, lineHeight = 64.sp, letterSpacing = (-0.02).em),
                color = if (look == DsLook.DAYLIGHT) scheme.onSurface else scheme.primary,
                maxLines = 1,
                softWrap = false,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                DsLabel(
                    text = S.parDistance(ui.par, ui.distance),
                    style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold)
                    else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp),
                    caps = look.caps,
                    color = scheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(Space.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (ui.difficulty > 0) DifficultyChip(ui.difficulty, look)
                    DsLabel(
                        text = where,
                        style = smallLabelStyle(look),
                        caps = look.caps,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
        ui.intel?.let { line ->
            Text(
                text = line,
                style = if (look.caps) NumberStyles.neonLabel else MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = scheme.onSurfaceVariant,
            )
        }
        if (ui.challenger != null || ui.jokerHole) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                ui.challenger?.let { Sticker(text = it, kind = StickerKind.NEUTRAL, icon = AppIcons.Dice) }
                if (ui.jokerHole) Sticker(text = S.jokerHole, kind = StickerKind.GOLD, icon = AppIcons.Joker)
            }
        }
    }
}

/** "Hard" and five bars, four of them filled. Part of the heading's spoken line, so silent here. */
@Composable
private fun DifficultyChip(difficulty: Int, look: DsLook) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .heightIn(min = 24.dp)
            .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh, shape)
            .then(if (look == DsLook.DAYLIGHT) Modifier.border(1.dp, scheme.outlineVariant, shape) else Modifier)
            .padding(horizontal = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        DsLabel(
            text = S.difficultyWord(difficulty),
            style = smallLabelStyle(look).copy(fontWeight = FontWeight.ExtraBold),
            caps = look.caps,
            color = scheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(5) { i ->
                Box(
                    Modifier
                        .size(width = 4.dp, height = 12.dp)
                        .background(if (i < difficulty) scheme.onSurfaceVariant else scheme.outlineVariant, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

private fun smallLabelStyle(look: DsLook): TextStyle =
    if (look.caps) NumberStyles.neonLabel
    else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp)

/**
 * One segment per hole: played, this one, still to play. Decorative — the heading already says
 * "hole 9 of 18".
 */
@Composable
internal fun HoleProgress(position: Int, total: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    val done = scheme.primary
    val here = if (look == DsLook.DAYLIGHT) DgTheme.accents.cta else scheme.onSurface
    // Hairline for the holes still to play: visible on the ground and on a raised sheet alike.
    val todo = scheme.outlineVariant
    Row(
        modifier = modifier.fillMaxWidth().height(6.dp).clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(if (total > 24) 2.dp else 4.dp),
    ) {
        repeat(total.coerceAtLeast(1)) { i ->
            val color = when {
                i < position - 1 -> done
                i == position - 1 -> here
                else -> todo
            }
            Box(Modifier.weight(1f).fillMaxSize().background(color, RoundedCornerShape(3.dp)))
        }
    }
}

// ── Standings ───────────────────────────────────────────────────────────────

/**
 * The running standings against par, best first; the leader (or leaders) wear a crown. When
 * every pill fits at its own width they share the row evenly; otherwise (many players, large
 * text) each keeps its width and the strip scrolls sideways, so no name is ever cut short.
 */
@Composable
internal fun StandingsStrip(standings: List<StandingUi>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val viewport = constraints.maxWidth
        Layout(
            content = { standings.forEach { StandingPill(it) } },
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) { pills, _ ->
            val gap = Space.s.roundToPx()
            val natural = pills.map { it.maxIntrinsicWidth(Constraints.Infinity) }
            val needed = natural.sum() + gap * (pills.size - 1).coerceAtLeast(0)
            val extra = if (pills.isNotEmpty() && needed < viewport) (viewport - needed) / pills.size else 0
            val widths = natural.map { it + extra }
            val height = pills.indices.maxOfOrNull { pills[it].maxIntrinsicHeight(widths[it]) } ?: 0
            val placed = pills.mapIndexed { i, m -> m.measure(Constraints.fixed(widths[i], height)) }
            layout(widths.sum() + gap * (pills.size - 1).coerceAtLeast(0), height) {
                var x = 0
                placed.forEach { it.placeRelative(x, 0); x += it.width + gap }
            }
        }
    }
}

@Composable
private fun StandingPill(s: StandingUi, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    val (bg, ink, border) = when {
        s.leader && look == DsLook.DAYLIGHT -> Triple(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primaryContainer)
        s.leader -> Triple(scheme.surfaceContainer, scheme.primary, scheme.primary)
        look == DsLook.DAYLIGHT -> Triple(scheme.surfaceContainerLowest, scheme.onSurface, scheme.outlineVariant)
        else -> Triple(scheme.surfaceContainer, scheme.onSurface, scheme.surfaceContainerHigh)
    }
    val spoken = buildString {
        append(s.name)
        if (s.leader) append(", ").append(S.leader)
        append(", ").append(ScoreStrings.relParSpoken(s.relPar))
    }
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .background(bg, CircleShape)
            .border(look.hairline, border, CircleShape)
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        if (s.leader) Icon(AppIcons.Crown, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
        Text(
            text = if (look.caps) s.name.uppercase() else s.name,
            style = if (look.caps) NumberStyles.neonLabel else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = Fmt.relPar(s.relPar),
            style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
            else NumberStyles.inline.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
            color = ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

// ── Players ─────────────────────────────────────────────────────────────────

/**
 * One player: name and running total on the left, the score stepper on the right. The player on
 * the tee has a heavier outline and an "On the tee" tab. The stepper's buttons stay their own
 * TalkBack stops; the name side reads as one ("Aleks, on the tee, total 25, 1 over par").
 */
@Composable
private fun PlayerHoleRow(
    row: HoleRowUi,
    hole: Int,
    par: Int,
    onTee: Boolean,
    look: DsLook,
    onAction: (HoleAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val card = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer
    val outline = if (onTee) scheme.primary else if (look == DsLook.DAYLIGHT) scheme.outlineVariant else scheme.surfaceContainerHigh
    val spoken = buildList {
        add(row.name)
        if (onTee) add(S.onTheTee)
        add(S.totalCaption(row.total, ScoreStrings.relParSpoken(row.relPar)).replace(" · ", ", "))
    }.joinToString(", ")
    // The "On the tee" tab straddles the outline: half above the card, half inside it. Its
    // height follows the text size, so the card makes room for the inside half.
    val tab = with(LocalDensity.current) { 20.sp.toDp() }
    Box(modifier.padding(top = if (onTee) tab / 2 else 0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .background(card, shape)
                .border(if (onTee) 2.dp else look.hairline, outline, shape)
                .padding(start = Space.l, end = Space.s, top = Space.s + if (onTee) tab / 2 else 0.dp, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Column(
                modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DsLabel(
                    text = row.name,
                    style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
                    else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 22.sp),
                    caps = look.caps,
                    maxLines = 1,
                    color = scheme.onSurface,
                )
                DsLabel(
                    text = S.totalCaption(row.total, Fmt.relPar(row.relPar)),
                    style = smallLabelStyle(look),
                    caps = look.caps,
                    maxLines = 2,
                    color = scheme.onSurfaceVariant,
                )
            }
            // A fresh stepper per hole: the next hole's par isn't announced as a change.
            key(hole) {
                ScoreStepper(
                    name = row.name,
                    score = row.entry,
                    par = par,
                    onDecrease = { onAction(HoleAction.Decrease(row.name)) },
                    onIncrease = { onAction(HoleAction.Increase(row.name)) },
                    onScoreClick = { onAction(HoleAction.PickScore(row.name)) },
                )
            }
        }
        if (onTee) {
            DsLabel(
                text = S.onTheTee,
                style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
                else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 20.sp),
                caps = look.caps,
                maxLines = 1,
                color = scheme.onPrimary,
                modifier = Modifier
                    .offset(x = Space.l, y = -tab / 2)
                    .background(scheme.primary, CircleShape)
                    .padding(horizontal = Space.s)
                    .clearAndSetSemantics { },
            )
        }
    }
}

// ── Bits shared with the sheets ─────────────────────────────────────────────

/** The "hole saved · undo" message: ink by day, raised at night; the action in a light tint. */
@Composable
private fun RoundSnackbar(data: androidx.compose.material3.SnackbarData) {
    val look = dsLook()
    val scheme = MaterialTheme.colorScheme
    Snackbar(
        snackbarData = data,
        shape = RoundedCornerShape(12.dp),
        containerColor = if (look == DsLook.DAYLIGHT) DgTheme.accents.ink else scheme.surfaceContainerHighest,
        contentColor = if (look == DsLook.DAYLIGHT) Color.White else scheme.onSurface,
        actionColor = if (look == DsLook.DAYLIGHT) scheme.primaryContainer else scheme.primary,
    )
}

@Composable
internal fun BanterIcon.vector(): ImageVector = when (this) {
    BanterIcon.BELT -> AppIcons.Belt
    BanterIcon.PRESSURE -> AppIcons.Bolt
    BanterIcon.STREAK -> AppIcons.Flame
    BanterIcon.RECORD -> AppIcons.Trophy
    BanterIcon.COMEBACK -> AppIcons.TrendUp
}
