package com.discgolf.ljubljana.ui.screens.setup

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.DsLabel
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.ToggleChip
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.components.ds.caps
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// Play setup, step 2 (canvas: Play-Setup-2): the random tee order (shuffle again if you like)
// and the optional podium predictions, one predictor at a time, then "Tee off".

/** Predictions as the screen shows them: who is picking, and that player's two picks. */
data class PredictionsUi(
    val predictors: List<String>,
    val picking: String,
    val winner: String?,
    val loser: String?,
    val done: Set<String>,
)

data class TeeOrderUi(
    val subtitle: String,
    val order: List<String>,
    val predictions: PredictionsUi?,
)

sealed interface TeeOrderAction {
    data object Back : TeeOrderAction
    data object Shuffle : TeeOrderAction
    data class Picking(val predictor: String) : TeeOrderAction
    data class Winner(val name: String) : TeeOrderAction
    data class Loser(val name: String) : TeeOrderAction
    data object TeeOff : TeeOrderAction
}

@Composable
fun TeeOrderScreen(ui: TeeOrderUi, onAction: (TeeOrderAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = S.teeOrderTitle, subtitle = ui.subtitle, onBack = { onAction(TeeOrderAction.Back) })
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            DsCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
                Row(
                    modifier = Modifier.padding(start = Space.l, end = Space.m, top = Space.m, bottom = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CardTitle(S.teeOrderOnly, Modifier.weight(1f).semantics { heading() })
                    TonalButton(text = S.shuffleAgain, icon = AppIcons.Shuffle, onClick = { onAction(TeeOrderAction.Shuffle) })
                }
                ui.order.forEachIndexed { i, name ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = Space.l))
                    TeeRow(position = i + 1, name = name, first = i == 0)
                }
            }
            ui.predictions?.let { PredictionsCard(it, onAction) }
        }
        PrimaryCta(
            text = S.teeOff,
            onClick = { onAction(TeeOrderAction.TeeOff) },
            icon = AppIcons.Disc,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s),
        )
    }
}

/** "1 · Al · Aleks · Tees off first": one TalkBack stop per player. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeeRow(position: Int, name: String, first: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    val spoken = "$position, $name" + if (first) ", ${S.teesOffFirst}" else ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Text(
            text = position.toString(),
            style = if (look.caps) NumberStyles.neonHero.copy(fontSize = 30.sp, lineHeight = 30.sp) else NumberStyles.tile.copy(fontSize = 28.sp, lineHeight = 28.sp),
            color = if (first && look.caps) scheme.primary else scheme.onSurface,
            modifier = Modifier.widthIn(min = 24.dp),
        )
        // Pairs ("Bodo & Aleks") show the first player's badge; the name says both.
        PlayerAvatar(name = name.substringBefore(" & "), size = 36.dp)
        // The badge wraps under the name when both don't fit (large text), never breaking the name.
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (first) {
                Row(
                    modifier = Modifier
                        .background(scheme.primaryContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = Space.s, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(8.dp).background(DgTheme.accents.cta, CircleShape))
                    DsLabel(
                        text = S.teesOffFirst,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        caps = false,
                        color = scheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Each player calls the winner and the last place, in turn: the avatars along the top say who
 * is picking (a check on the ones who are done), then two rows of chips. Revealed after the round.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PredictionsCard(ui: PredictionsUi, onAction: (TeeOrderAction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    DsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CardTitle(S.predictions, Modifier.semantics { heading() })
                CardCaption(S.isPicking(ui.picking))
            }
            CardCaption(S.predictionsDone(ui.done.size, ui.predictors.size))
        }
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            ui.predictors.forEach { p ->
                val on = p == ui.picking
                Box(
                    modifier = Modifier
                        .size(Space.touch)
                        .clip(CircleShape)
                        .selectable(selected = on, role = Role.Tab, onClick = { onAction(TeeOrderAction.Picking(p)) })
                        .semantics { contentDescription = S.picksOf(p) + if (p in ui.done) ", ✓" else "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .then(if (on) Modifier.border(2.dp, scheme.primary, CircleShape) else Modifier)
                            .padding(if (on) 3.dp else 0.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PlayerAvatar(name = p, size = if (on) 34.dp else 40.dp, modifier = Modifier.clearAndSetSemantics { })
                    }
                    if (p in ui.done) {
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp)
                                .background(scheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.material3.Icon(AppIcons.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
        PickRow(S.whoWins, ui.predictors, ui.winner, onPick = { onAction(TeeOrderAction.Winner(it)) })
        PickRow(S.whoLast, ui.predictors, ui.loser, onPick = { onAction(TeeOrderAction.Loser(it)) })
        CardCaption(S.revealedOnReport)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickRow(question: String, names: List<String>, picked: String?, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(
            question,
            style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            names.forEach { n -> ToggleChip(n, selected = n == picked, onToggle = { onPick(n) }) }
        }
    }
}
