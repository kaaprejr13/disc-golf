package com.discgolf.ljubljana.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.BentoGrid
import com.discgolf.ljubljana.ui.components.ds.BentoTile
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgIconButton
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.EmptyState
import com.discgolf.ljubljana.ui.components.ds.HeroTile
import com.discgolf.ljubljana.ui.components.ds.PlayerAvatar
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.forBand
import com.discgolf.ljubljana.ui.components.ds.SecondaryButton
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.TileSparkline
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.screens.setup.ScreenTitle
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.DgTheme
import com.discgolf.ljubljana.ui.theme.Manrope
import com.discgolf.ljubljana.ui.theme.Space

// Home (canvas: Home-Light, Home-Dark, Home-Empty): hello, the one call to action (start or
// resume), your numbers as a bento, what happened while you were away, the season goal and
// the group's monthly challenge. Stateless: HomeRoute builds HomeUi from the stats engines.

/** A round interrupted on this phone. */
data class ResumeUi(val courseName: String, val hole: Int, val total: Int)

/** Season DGR, the form arrow and the last rounds' line. */
data class HeroUi(val dgr: Float, val form: Float?, val trend: List<Float>)

/** A small bento tile: what it is, the number, one line under it, its sticker. */
data class HomeTileUi(
    val label: String,
    val value: String,
    val sub: String?,
    val icon: HomeTileIcon,
    val action: HomeAction?,
    val valueIsBeer: Boolean = false,
)

enum class HomeTileIcon { STREAK, BELT, RECORD, BEER }

/** One line of the "since you last looked" feed. */
data class FeedRowUi(val key: String, val title: String, val sub: String, val icon: HomeTileIcon, val gameId: Long?)

data class ChallengeUi(val label: String, val title: String, val goal: String, val progress: Int, val target: Int, val line: String)

/** The Home-Empty variant: nobody picked on this phone yet. */
data class PickMeUi(val players: List<String>, val rounds: Int)

data class HomeUi(
    val dayLine: String,
    val greeting: String,
    val resume: ResumeUi?,
    val hero: HeroUi?,
    val tiles: List<HomeTileUi>,
    val feed: List<FeedRowUi>,
    val feedNew: Int,
    val goal: Pair<Int, Int>?,
    val challenge: ChallengeUi?,
    val onThisDay: FeedRowUi?,
    val pickMe: PickMeUi?,
    val noRounds: Boolean,
    val defaultCourse: String?,
)

sealed interface HomeAction {
    data object Settings : HomeAction
    data object StartRound : HomeAction
    data object Resume : HomeAction
    data object DiscardResume : HomeAction
    data object OpenProfile : HomeAction
    data class OpenRival(val name: String) : HomeAction
    data object OpenCourse : HomeAction
    data object OpenBanter : HomeAction
    data class OpenRound(val gameId: Long) : HomeAction
    data object PickMe : HomeAction
    data object SetGoal : HomeAction
}

@Composable
fun HomeScreen(
    ui: HomeUi,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    top: @Composable () -> Unit = {},
) {
    val look = dsLook()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(start = Space.l, end = Space.l, top = Space.xl, bottom = Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        top()
        // Header: day and place, hello, settings.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                CardCaption(ui.dayLine)
                ScreenTitle(ui.greeting, look)
            }
            DgIconButton(AppIcons.Settings, contentDescription = S.settings, onClick = { onAction(HomeAction.Settings) })
        }

        // The one call to action: resume what's open, or start.
        val resume = ui.resume
        if (resume != null) {
            DsCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    StickerBadge(AppIcons.Pause, StickerKind.NEUTRAL)
                    Column(Modifier.weight(1f)) {
                        CardTitle(S.resumeRound)
                        CardCaption("${resume.courseName} · ${S.holeOf(resume.hole, resume.total)}")
                    }
                }
                PrimaryCta(S.resumeAction, onClick = { onAction(HomeAction.Resume) }, icon = AppIcons.Play, modifier = Modifier.fillMaxWidth())
                SecondaryButton(S.discardAction, onClick = { onAction(HomeAction.DiscardResume) }, modifier = Modifier.fillMaxWidth())
            }
        } else if (ui.pickMe == null) {
            PrimaryCta(S.startRound, onClick = { onAction(HomeAction.StartRound) }, icon = AppIcons.Disc, modifier = Modifier.fillMaxWidth())
        }

        ui.pickMe?.let { PickMeCard(it, ui.defaultCourse, onAction) }

        // Your numbers. The beer count is amber: darkened by day to keep 4.5:1 on white.
        val beerInk = if (look == com.discgolf.ljubljana.ui.components.ds.DsLook.DAYLIGHT) Color(0xFF9A6700) else DgTheme.accents.beer
        if (ui.hero != null || ui.tiles.isNotEmpty()) {
            BentoGrid(Modifier.fillMaxWidth()) {
                ui.hero?.let { h ->
                    item(span = 2) {
                        HeroTile(
                            label = "DGR",
                            detail = S.seasonAvg,
                            value = Fmt.dgr(h.dgr),
                            badge = { BandChip(h.dgr) },
                            sub = h.form?.let { S.formLine(Fmt.signed(it, 2)) },
                            subIcon = h.form?.let { if (it >= 0f) AppIcons.TrendUp else AppIcons.TrendDown },
                            subColor = h.form?.let { if (it >= 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error },
                            sparkline = if (h.trend.size >= 2) ({ TileSparkline(h.trend, baseline = 1f) }) else null,
                            sparklineCaption = if (h.trend.size >= 2) S.lastRounds(h.trend.size) else null,
                            onClick = { onAction(HomeAction.OpenProfile) },
                        )
                    }
                }
                ui.tiles.forEach { t ->
                    item {
                        BentoTile(
                            label = t.label,
                            value = t.value,
                            sub = t.sub,
                            icon = t.icon.vector(),
                            iconKind = t.icon.kind(),
                            valueColor = if (t.valueIsBeer) beerInk else null,
                            onClick = t.action?.let { a -> { onAction(a) } },
                        )
                    }
                }
            }
        }

        if (ui.feed.isNotEmpty()) FeedCard(ui.feed, ui.feedNew, onAction)

        ui.goal?.let { (current, target) ->
            DsCard(onClick = { onAction(HomeAction.SetGoal) }, verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardTitle(S.seasonGoal, Modifier.weight(1f))
                    CardCaption(S.roundsOfGoal(current, target))
                }
                ProgressBar(current.toFloat() / target.coerceAtLeast(1))
            }
        }

        ui.challenge?.let { c ->
            DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CardCaption(c.label)
                        CardTitle(c.title)
                        CardCaption(c.goal)
                    }
                    Text(
                        "${c.progress}/${c.target}",
                        style = com.discgolf.ljubljana.ui.theme.NumberStyles.tile.copy(fontSize = 28.sp, lineHeight = 30.sp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = c.line },
                    )
                }
                ProgressBar(c.progress.toFloat() / c.target.coerceAtLeast(1))
                CardCaption(c.line)
            }
        }

        ui.onThisDay?.let { d ->
            DsCard(onClick = d.gameId?.let { id -> { onAction(HomeAction.OpenRound(id)) } }) {
                FeedRow(d, null)
            }
        }

        if (ui.noRounds && ui.pickMe == null) {
            EmptyState(icon = AppIcons.Disc, title = S.noRounds, body = S.noRoundsYet)
        }
    }
}

/** "Since you last looked": rounds other phones added, with the news in each. */
@Composable
private fun FeedCard(rows: List<FeedRowUi>, newCount: Int, onAction: (HomeAction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    DsCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(top = Space.m), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(Modifier.padding(horizontal = Space.l), verticalAlignment = Alignment.CenterVertically) {
            CardTitle(com.discgolf.ljubljana.data.stats.ConsequenceStrings.feedTitle, Modifier.weight(1f).semantics { heading() })
            Text(
                com.discgolf.ljubljana.data.stats.ConsequenceStrings.newRounds(newCount),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                color = scheme.onPrimaryContainer,
                modifier = Modifier.background(scheme.primaryContainer, RoundedCornerShape(8.dp)).padding(horizontal = Space.s, vertical = 2.dp),
            )
        }
        rows.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
            FeedRow(r, r.gameId?.let { id -> { onAction(HomeAction.OpenRound(id)) } })
        }
    }
}

@Composable
private fun FeedRow(r: FeedRowUi, onClick: (() -> Unit)?) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
            .padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        StickerBadge(r.icon.vector(), r.icon.kind(), size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                r.title,
                style = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
                color = scheme.onSurface,
            )
            CardCaption(r.sub)
        }
        if (onClick != null) Icon(AppIcons.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

/** Home-Empty: the group's players as badges and "This is me…", or just start a round. */
@Composable
private fun PickMeCard(ui: PickMeUi, course: String?, onAction: (HomeAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
        if (ui.rounds > 0) CardCaption(S.groupHasRounds(ui.rounds))
        if (ui.players.isNotEmpty()) {
            DsCard(verticalArrangement = Arrangement.spacedBy(Space.l)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardTitle(S.whichIsYou, Modifier.weight(1f).semantics { heading() })
                    CardCaption(S.playersCount(ui.players.size))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val shown = if (ui.players.size > 5) ui.players.take(4) else ui.players
                    shown.forEach { name ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs), modifier = Modifier.width(56.dp)) {
                            PlayerAvatar(name, size = 48.dp)
                            Text(name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (ui.players.size > 5) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs), modifier = Modifier.width(56.dp)) {
                            Box(
                                Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) { Text("+${ui.players.size - 4}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)) }
                            Text(S.more, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                PrimaryCta(S.thisIsMe, onClick = { onAction(HomeAction.PickMe) }, icon = AppIcons.Person, modifier = Modifier.fillMaxWidth())
            }
        }
        DsCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Column(Modifier.weight(1f)) {
                    CardTitle(S.orStartRound)
                    course?.let { CardCaption(it) }
                }
                com.discgolf.ljubljana.ui.components.ds.TonalButton(text = S.startRound, icon = AppIcons.Disc, onClick = { onAction(HomeAction.StartRound) })
            }
        }
    }
}

/** The DGR band as a word on its colour ("Great"), beside the season number. */
@Composable
private fun BandChip(dgr: Float) {
    val band = com.discgolf.ljubljana.ui.components.ds.RatingBand.of(dgr)
    val scores = DgTheme.scores
    Text(
        com.discgolf.ljubljana.ui.components.ds.ScoreStrings.bandName(band),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        color = scores.onPill,
        modifier = Modifier.background(scores.forBand(band), RoundedCornerShape(6.dp)).padding(horizontal = Space.s, vertical = 2.dp),
    )
}

@Composable
private fun ProgressBar(fraction: Float) {
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).clearAndSetSemantics { },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
internal fun HomeTileIcon.vector(): ImageVector = when (this) {
    HomeTileIcon.STREAK -> AppIcons.Flame
    HomeTileIcon.BELT -> AppIcons.Belt
    HomeTileIcon.RECORD -> AppIcons.Trophy
    HomeTileIcon.BEER -> AppIcons.Beer
}

internal fun HomeTileIcon.kind(): StickerKind = when (this) {
    HomeTileIcon.STREAK -> StickerKind.STREAK
    HomeTileIcon.BELT -> StickerKind.BELT
    HomeTileIcon.RECORD -> StickerKind.GOLD
    HomeTileIcon.BEER -> StickerKind.BEER
}

