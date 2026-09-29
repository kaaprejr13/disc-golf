package com.discgolf.ljubljana.ui.screens.round

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.HoleData
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.DgIconButton
import com.discgolf.ljubljana.ui.components.ds.DsLabel
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.RankedRow
import com.discgolf.ljubljana.ui.components.ds.RatingBand
import com.discgolf.ljubljana.ui.components.ds.RatingPill
import com.discgolf.ljubljana.ui.components.ds.ScoreGlyph
import com.discgolf.ljubljana.ui.components.ds.ScoreLegend
import com.discgolf.ljubljana.ui.components.ds.ScoreStepper
import com.discgolf.ljubljana.ui.components.ds.ScoreStrings
import com.discgolf.ljubljana.ui.components.ds.Scorecard
import com.discgolf.ljubljana.ui.components.ds.ScorecardCell
import com.discgolf.ljubljana.ui.components.ds.ScorecardRow
import com.discgolf.ljubljana.ui.components.ds.SecondaryButton
import com.discgolf.ljubljana.ui.components.ds.Sticker
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.caps
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.components.ds.hairline
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.NumberStyles
import com.discgolf.ljubljana.ui.theme.Space

// The round's sheets and dialogs (canvas: Hole-ExitSheet, Hole-Scorecard, Hole-FinishReview,
// Hole-Ace). Stateless faces only; HoleRoute hosts them in sheets and dialogs.

// ── Shared type ─────────────────────────────────────────────────────────────

@Composable
private fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    val sun = dsLook() == DsLook.SUN
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (sun) 28.sp else 26.sp, lineHeight = if (sun) 32.sp else 30.sp),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun SheetBody(text: String, modifier: Modifier = Modifier) {
    val sun = dsLook() == DsLook.SUN
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = if (sun) 17.sp else 15.sp, lineHeight = if (sun) 24.sp else 22.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun SheetCaption(text: String, modifier: Modifier = Modifier) {
    val look = dsLook()
    DsLabel(
        text = text,
        style = if (look.caps) NumberStyles.neonLabel
        else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
        caps = look.caps,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** A red text action with a quiet second line ("Discard round" over "Can't be undone"). */
@Composable
private fun DangerTextButton(text: String, note: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Space.touchLarge),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 20.sp),
                textAlign = TextAlign.Center,
            )
            Text(
                text = note,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ── Exit ────────────────────────────────────────────────────────────────────

/**
 * "Leave the round?": where the round stands, then Keep playing (the safe default), Leave —
 * resume later, and Discard (which asks once more).
 */
@Composable
internal fun ExitSheetContent(
    ui: HoleUi,
    onKeepPlaying: () -> Unit,
    onLeave: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.xl, end = Space.xl, bottom = Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            SheetTitle(S.leaveTitle)
            SheetBody(S.leaveBody(ui.position, ui.holesTotal))
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            SheetCaption("${S.holesSaved(ui.saved)} · ${S.resumeAtHole(ui.holeNumber)}")
            HoleProgress(position = ui.position, total = ui.holesTotal)
        }
        if (ui.standings.isNotEmpty()) StandingsStrip(ui.standings)
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            PrimaryCta(text = S.keepPlaying, onClick = onKeepPlaying, modifier = Modifier.fillMaxWidth())
            SecondaryButton(text = S.leaveResumeLater, onClick = onLeave, modifier = Modifier.fillMaxWidth())
            DangerTextButton(text = S.discardRoundAction, note = S.cantBeUndone, onClick = onDiscard)
        }
    }
}

// ── Scorecard (fix a saved hole) ────────────────────────────────────────────

/** The saved hole being corrected: whose, which hole (index in the round), the new value. */
data class ScoreFix(val row: Int, val hole: Int, val value: Int)

/**
 * The live scorecard in tee order as the round started. Saved holes can be tapped; the fix
 * panel then corrects that one cell ("Fixing a hole never touches the others"). The hole being
 * played is framed and still blank: its scores are entered on the hole screen.
 */
@Composable
internal fun ScorecardSheetContent(
    saved: Int,
    holes: List<HoleData>,
    rows: List<ScorecardRow>,
    currentIndex: Int,
    fix: ScoreFix?,
    onCellClick: (row: Int, hole: Int) -> Unit,
    onFixChange: (Int) -> Unit,
    onSaveFix: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.l, end = Space.l, bottom = Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            SheetTitle("${S.scorecard} · ${S.afterHoles(saved)}", Modifier.weight(1f))
            DgIconButton(AppIcons.Close, contentDescription = S.closeScorecard, onClick = onClose)
        }
        Scorecard(
            holes = holes,
            rows = rows,
            currentHoleIndex = currentIndex,
            onCellClick = { r, h -> if (h < saved) onCellClick(r, h) },
            selectedCell = fix?.let { ScorecardCell(it.row, it.hole) },
        )
        val name = fix?.let { rows.getOrNull(it.row)?.name }
        val hole = fix?.let { holes.getOrNull(it.hole) }
        if (fix != null && name != null && hole != null) {
            val shape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer)
                    .border(look.hairline, scheme.outlineVariant, shape)
                    .padding(Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DsLabel(
                            text = S.fixTitle(name, hole.number),
                            style = if (look.caps) NumberStyles.neonLabel.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
                            else TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 22.sp),
                            caps = look.caps,
                            color = scheme.onSurface,
                        )
                        SheetCaption("Par ${hole.par} · ${ScoreStrings.scoreName(fix.value, hole.par)}")
                    }
                    ScoreStepper(
                        name = name,
                        score = fix.value,
                        par = hole.par,
                        onDecrease = { onFixChange(fix.value - 1) },
                        onIncrease = { onFixChange(fix.value + 1) },
                    )
                }
                PrimaryCta(text = S.saveFix, onClick = onSaveFix, icon = AppIcons.Check, modifier = Modifier.fillMaxWidth())
                SheetCaption(S.fixNote)
            }
        } else if (saved > 0) {
            SheetBody(S.tapToFix)
        }
        ScoreLegend()
    }
}

// ── Finish review ───────────────────────────────────────────────────────────

/** One line of the finish review's table. */
data class FinishRowUi(
    val rank: Int,
    val name: String,
    val strokes: Int,
    val relPar: Int,
    val rating: Float,
    val record: Boolean = false,
)

/** The last hole's entries, as played: who, and what. */
data class LastHoleEntry(val name: String, val score: Int)

/**
 * "Finish the round?": the whole round at a glance before it's saved for good, best first with
 * DGR, and the last hole's scores (the ones just entered, the likeliest to be wrong) with a way
 * back to fix them. Saving is the one CTA; nothing is minted until then.
 */
@Composable
internal fun FinishReview(
    courseName: String,
    dateLabel: String,
    holesTotal: Int,
    rows: List<FinishRowUi>,
    lastHole: HoleData,
    lastEntries: List<LastHoleEntry>,
    onBack: () -> Unit,
    onFullScorecard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    val card = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainer
    val cardShape = MaterialTheme.shapes.medium
    Column(modifier.fillMaxSize().background(scheme.background)) {
        RoundHeader(
            title = "$courseName · ${S.playedOf(holesTotal, holesTotal)}",
            look = look,
            leading = { DgIconButton(AppIcons.Back, contentDescription = S.backToHole(lastHole.number), onClick = onBack) },
            trailing = { DgIconButton(AppIcons.Scorecard, contentDescription = S.fullScorecard, onClick = onFullScorecard) },
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            item(key = "progress") { HoleProgress(position = holesTotal + 1, total = holesTotal) }
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    SheetTitle(S.finishTitle)
                    SheetCaption("$courseName · $dateLabel · ${S.playersCount(rows.size)}")
                }
            }
            item(key = "table") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(card)
                        .border(look.hairline, scheme.outlineVariant, cardShape)
                ) {
                    // At large text the score moves under the name, so the name and band keep
                    // room for whole words beside the DGR pill.
                    val compact = LocalDensity.current.fontScale > 1.3f
                    rows.forEachIndexed { i, row ->
                        if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
                        val score = "${row.strokes} ${Fmt.relPar(row.relPar)}"
                        val band = if (row.rating.isNaN()) null else ScoreStrings.bandName(RatingBand.of(row.rating))
                        RankedRow(
                            rank = row.rank,
                            name = row.name,
                            supporting = if (compact) listOfNotNull(score, band).joinToString(" · ") else band,
                            supportingColor = DgTheme.scores.forRating(row.rating),
                            leader = row.rank == 1,
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                    if (row.record) {
                                        StickerBadge(AppIcons.Trophy, StickerKind.GOLD, size = 28.dp, contentDescription = S.courseRecordChip)
                                    }
                                    if (!compact) Text(
                                        text = score,
                                        style = NumberStyles.inline.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    RatingPill(row.rating)
                                }
                            },
                        )
                    }
                }
            }
            item(key = "last") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(card)
                        .border(look.hairline, scheme.outlineVariant, cardShape)
                        .padding(Space.l),
                    verticalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SheetCaption(S.lastHoleLine(lastHole.number, lastHole.par), Modifier.weight(1f))
                        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = Space.touch)) {
                            Text(S.edit, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        lastEntries.forEach { e ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Space.xs),
                            ) {
                                ScoreGlyph(score = e.score, par = lastHole.par, size = 40.dp)
                                Text(
                                    text = e.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            SheetCaption(S.savingShares, Modifier.fillMaxWidth())
            PrimaryCta(text = S.saveRound, onClick = onSave, icon = AppIcons.Check, modifier = Modifier.fillMaxWidth())
            SecondaryButton(text = S.backToHole(lastHole.number), onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ── Ace and blow-up checks ──────────────────────────────────────────────────

/**
 * "Ace for Bert?": an ace goes in the book and the ace pot, so it's confirmed before it's
 * entered. "Yes" leads (aces are real far more often than slips); "Oops, fix it" leaves the
 * score as it was.
 */
@Composable
internal fun AceCard(
    name: String,
    holeNumber: Int,
    distance: Int,
    potLine: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) = RoundCheckCard(
    title = S.aceTitle(name),
    body = S.aceBody(holeNumber, distance),
    confirmLabel = S.aceYes,
    dismissLabel = S.aceOops,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
    modifier = modifier,
) {
    Sticker(text = potLine, kind = StickerKind.GOLD, icon = AppIcons.Star)
}

/** "9 on one hole?": asked once per blow-up before the hole is saved. */
@Composable
internal fun BlowUpCard(
    title: String,
    body: String,
    onKeep: () -> Unit,
    onFix: () -> Unit,
    modifier: Modifier = Modifier,
) = RoundCheckCard(
    title = title,
    body = body,
    confirmLabel = S.keepScore,
    dismissLabel = S.fixScoreAction,
    onConfirm = onKeep,
    onDismiss = onFix,
    modifier = modifier,
)

/** A question about a score, two non-destructive answers. The words scroll; the buttons stay. */
@Composable
private fun RoundCheckCard(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        border = if (look == DsLook.SUN) BorderStroke(2.dp, scheme.outlineVariant) else null,
    ) {
        Column(modifier = Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.l)) {
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                SheetTitle(title)
                SheetBody(body)
            }
            extra()
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                PrimaryCta(text = confirmLabel, onClick = onConfirm, modifier = Modifier.fillMaxWidth())
                SecondaryButton(text = dismissLabel, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
