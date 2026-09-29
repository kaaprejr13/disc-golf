package com.discgolf.ljubljana.ui.screens.player

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Picture
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.discgolf.ljubljana.data.*
import com.discgolf.ljubljana.ui.charts.*
import com.discgolf.ljubljana.ui.components.*
import com.discgolf.ljubljana.ui.screens.course.*
import com.discgolf.ljubljana.ui.screens.history.*
import com.discgolf.ljubljana.ui.screens.home.*
import com.discgolf.ljubljana.ui.screens.leaderboard.*
import com.discgolf.ljubljana.ui.screens.round.*
import com.discgolf.ljubljana.ui.screens.settings.*
import com.discgolf.ljubljana.ui.screens.setup.*
import com.discgolf.ljubljana.ui.screens.summary.*
import com.discgolf.ljubljana.ui.theme.*
import com.discgolf.ljubljana.util.*
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.SyncResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDetailScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val name = state.selectedPlayer ?: return
    val detail = remember(state.gameHistory, name) { vm.getPlayerDetail(name) }
    val achievements = remember(detail) { detail.holeCourseId?.let { vm.getAchievements(name, it) } ?: emptyList() }
    val handicap = remember(detail) { detail.holeCourseId?.let { vm.getHandicap(name, it) } }
    val rivalries = remember(state.gameHistory, name) { vm.getRivalries(name) }
    val strokesGained = remember(detail) { detail.holeCourseId?.let { vm.getStrokesGained(name, it) } ?: emptyList() }
    val winStreak = remember(state.gameHistory, name) { vm.getWinStreak(name) }
    val courseId = detail.holeCourseId
    val coach = remember(detail) { courseId?.let { vm.getScoutingReport(name, it) } ?: emptyList() }
    val consistency = remember(state.gameHistory, name) { vm.getConsistencyProfile(name) }
    val dream = remember(detail) { courseId?.let { vm.getDreamRound(name, it) } }
    val targets = remember(detail) { courseId?.let { vm.getHoleTargets(name, it) } ?: emptyList() }
    val courseHoles = remember(detail, state.courses) {
        courseId?.let { id -> state.courses.find { it.id == id }?.holes } ?: emptyList()
    }
    val context = LocalContext.current
    val seasonPic = remember { Picture() }
    val rankedRivals = rivalries.filter { it.meetings >= 2 }
    val nemesis = rankedRivals.minByOrNull { it.winRate }?.opponent
    val victim = rankedRivals.maxByOrNull { it.winRate }?.opponent?.takeIf { it != nemesis }
    val s = detail.stats

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${S.rounds(s.games)} · ${S.normalGamesOnly}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))

        if (detail.rounds.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(AppIcons.Insights, null, Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))
                Text(S.noStatsYet, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Column
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // ── Overview ──
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(S.avgDgr, style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (winStreak >= 2) {
                            Surface(shape = RoundedCornerShape(8.dp), color = ScoreDoublePlus.copy(alpha = 0.15f)) {
                                IconLabel(AppIcons.Flame, "$winStreak", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    color = ScoreDoublePlus, iconSize = 16.dp, gap = 2.dp,
                                    iconDescription = S.dashWinStreak)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        if (state.handicapEnabled && handicap != null) {
                            Surface(shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text("${S.handicapShort} ${handicap.strokes}${if (handicap.provisional) "?" else ""}",
                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        if (s.latestForm != null) { FormBadge(s.latestForm); Spacer(Modifier.width(6.dp)) }
                        Text(Fmt.dgr(s.avgRating), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = ratingColor(s.avgRating))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatItem(S.avgScore, Fmt.decimal(s.avgScore, 1), Modifier.weight(1f))
                        StatItem(S.avgVsPar, formatRelPar(Math.round(s.avgRelPar)), Modifier.weight(1f),
                            valueColor = relParColor(Math.round(s.avgRelPar)))
                        StatItem(S.best, formatRelPar(s.bestRelPar), Modifier.weight(1f),
                            valueColor = relParColor(s.bestRelPar))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatItem(S.bestDgr, Fmt.dgr(s.bestRating), Modifier.weight(1f),
                            valueColor = ratingColor(s.bestRating))
                        val worstDgr = detail.ratingTrend.minOrNull() ?: s.avgRating
                        StatItem(S.worstDgr, Fmt.dgr(worstDgr), Modifier.weight(1f),
                            valueColor = ratingColor(worstDgr))
                        StatItem(S.worstRound, formatRelPar(detail.worstRelPar), Modifier.weight(1f),
                            valueColor = relParColor(detail.worstRelPar))
                    }
                }
            }

            // ── Season goal ──
            Spacer(Modifier.height(12.dp))
            GoalCard(vm, name)

            // ── Scouting report (auto-coach) ──
            if (coach.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                CoachReportCard(coach)
            }

            // ── DGR trend ──
            if (detail.ratingTrend.size >= 2) {
                Spacer(Modifier.height(12.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(S.dgrTrend, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        DgrTrendChart(detail.ratingTrend)
                    }
                }
            }

            // ── Score breakdown ──
            if (detail.distribution.total > 0) {
                Spacer(Modifier.height(12.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(S.scoreBreakdown, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Icon(AppIcons.Swipe, null, Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.width(4.dp))
                            Text(S.swipeHint, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Spacer(Modifier.height(12.dp))
                        SwipeableBreakdown(detail.distribution)
                    }
                }
            }

            // ── Consistency / volatility ──
            consistency?.let {
                Spacer(Modifier.height(12.dp))
                ConsistencyCard(it)
            }

            // ── Best / toughest hole ──
            if (detail.holePerf.isNotEmpty()) {
                val best = detail.holePerf.minByOrNull { it.avgVsPar }
                val tough = detail.holePerf.maxByOrNull { it.avgVsPar }
                Spacer(Modifier.height(12.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(S.holePerformance, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (detail.holeCourseName != null)
                                Text(detail.holeCourseName, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (best != null) HoleHighlightRow(S.bestHole, best, ScoreBirdie)
                        if (tough != null) { Spacer(Modifier.height(8.dp)); HoleHighlightRow(S.toughestHole, tough, ScoreDoublePlus) }
                    }
                }
            }

            // ── Best-ball "dream round" ──
            dream?.let {
                Spacer(Modifier.height(12.dp))
                DreamRoundCard(it, detail.stats.avgScore)
            }

            // ── Per-hole heatmap + scoring leaks ──
            if (detail.holePerf.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HoleHeatmapCard(detail.holePerf, courseHoles)
            }

            // ── Hole targets ──
            if (targets.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HoleTargetsCard(targets)
            }

            // ── Strokes gained vs field ──
            if (strokesGained.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                StrokesGainedCard(strokesGained)
            }

            // ── Rivalries ──
            RivalriesSection(rivalries) { vm.openH2H(it) }

            // ── Achievements ──
            AchievementsSection(achievements)

            // ── Round history ──
            Spacer(Modifier.height(16.dp))
            Text(S.roundHistory, style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            detail.rounds.forEach { entry ->
                Card(onClick = { vm.selectGame(entry.game) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(Fmt.roundDate(entry.game), fontWeight = FontWeight.Medium) },
                        supportingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(S.throws(entry.result.total)); RelParChip(entry.result.relPar)
                            }
                        },
                        trailingContent = { RatingBadge(entry.result.rating.overall) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }

            // ── Shareable season card (captured to PNG) ──
            Spacer(Modifier.height(16.dp))
            Box(Modifier.drawWithCache {
                val w = size.width.toInt(); val h = size.height.toInt()
                onDrawWithContent {
                    val pc = androidx.compose.ui.graphics.Canvas(seasonPic.beginRecording(w, h))
                    draw(this, this.layoutDirection, pc, this.size) { this@onDrawWithContent.drawContent() }
                    seasonPic.endRecording()
                    drawIntoCanvas { it.nativeCanvas.drawPicture(seasonPic) }
                }
            }) {
                SeasonStatCard(name, detail, nemesis, victim)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { shareBitmap(context, pictureToBitmap(seasonPic), S.importFailed) },
                modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(AppIcons.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.shareSeasonCard)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

internal fun signed1f(x: Float): String = Fmt.signed(x, 1)

@Composable
fun RivalriesSection(rivalries: List<RivalrySummary>, onOpen: (String) -> Unit) {
    if (rivalries.isEmpty()) return
    val ranked = rivalries.filter { it.meetings >= 2 }
    val nemesis = ranked.minByOrNull { it.winRate }
    val favourite = ranked.maxByOrNull { it.winRate }
    Spacer(Modifier.height(16.dp))
    Text(S.rivalries, style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
    rivalries.forEach { r ->
        val isNemesis = nemesis?.opponent == r.opponent && nemesis != favourite
        val isFav = favourite?.opponent == r.opponent && favourite != nemesis
        val recColor = when {
            r.wins > r.losses -> ScoreBirdie
            r.wins < r.losses -> ScoreDoublePlus
            else -> ScorePar
        }
        Card(onClick = { onOpen(r.opponent) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
            ListItem(
                headlineContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.opponent, fontWeight = FontWeight.SemiBold)
                        if (isNemesis) { Spacer(Modifier.width(6.dp)); IconLabel(AppIcons.Nemesis, S.nemesis,
                            style = LocalTextStyle.current.copy(fontSize = 10.sp),
                            color = ScoreDoublePlus, fontWeight = FontWeight.Bold, iconSize = 12.dp, gap = 2.dp) }
                        if (isFav) { Spacer(Modifier.width(6.dp)); IconLabel(AppIcons.Victim, S.favouriteVictim,
                            style = LocalTextStyle.current.copy(fontSize = 10.sp),
                            color = ScoreBirdie, fontWeight = FontWeight.Bold, iconSize = 12.dp, gap = 2.dp) }
                    }
                },
                supportingContent = { Text(S.rounds(r.meetings)) },
                trailingContent = {
                    Text("${r.wins}–${r.losses}${if (r.ties > 0) "–${r.ties}" else ""}",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = recColor)
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent))
        }
    }
}
