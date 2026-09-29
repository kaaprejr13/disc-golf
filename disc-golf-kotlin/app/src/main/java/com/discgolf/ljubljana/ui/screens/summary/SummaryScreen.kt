package com.discgolf.ljubljana.ui.screens.summary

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
import com.discgolf.ljubljana.ui.screens.player.*
import com.discgolf.ljubljana.ui.screens.round.*
import com.discgolf.ljubljana.ui.screens.settings.*
import com.discgolf.ljubljana.ui.screens.setup.*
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
fun SummaryScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val ph = state.playingHoles
    val playPar = vm.playingTotalPar()
    val rankings = remember(state.scores, state.throwOrder) { vm.getRankings() }
    val context = LocalContext.current
    val sharePicture = remember { Picture() }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.results) }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp)) {
            // Challenger mode banner
            val mode = state.challengerMode
            if (mode != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (mode == ChallengerMode.NORMAL) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(S.challengerEmoji(mode.id), fontSize = 24.sp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("${S.challengerLabel}: ${S.challengerName(mode.id)}",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (mode != ChallengerMode.NORMAL) {
                                Text(S.excludedFromStats, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (rankings.isNotEmpty()) {
                val winner = rankings[0]; val wt = vm.totalScore(winner); val wr = wt - playPar
                val aced = state.scores.values.any { it.contains(1) }
                val pbNames = remember(state.gameHistory, state.finishedGameId) { vm.getRoundPersonalBests() }
                CelebrationBanner(aced, pbNames)
                var showWinner by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { showWinner = true }
                AnimatedVisibility(visible = showWinner, enter = fadeIn() + scaleIn(initialScale = 0.7f)) {
                    ElevatedCard(modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(AppIcons.Trophy, null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.height(4.dp))
                            Text(winner, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("${S.throws(wt)} · ${formatRelPar(wr)}", style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                    }
                }
            }
            // ── Newly unlocked achievements (celebratory) ──
            val unlocks = remember(state.gameHistory) { vm.getRoundUnlocks() }
            if (unlocks.isNotEmpty()) {
                var showUnlocks by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(300); showUnlocks = true }
                Spacer(Modifier.height(16.dp))
                AnimatedVisibility(visible = showUnlocks, enter = fadeIn() + scaleIn(initialScale = 0.85f)) {
                    NewAchievementsCard(unlocks)
                }
            }
            Spacer(Modifier.height(16.dp))
            rankings.forEachIndexed { i, p ->
                val total = vm.totalScore(p); val rel = total - playPar; val rating = vm.getRating(p)
                val form = vm.getPlayerForm(p)
                var showRow by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(80L * i); showRow = true }
                AnimatedVisibility(visible = showRow,
                    enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 3 }) {
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(p, fontWeight = FontWeight.SemiBold) },
                        supportingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(S.throws(total)); RelParChip(rel)
                            }
                        },
                        leadingContent = {
                            if (i < 3) PlaceMedal(i + 1, size = 32.dp)
                            else CircleIcon(MaterialTheme.colorScheme.surfaceVariant, 32) {
                                Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (form != null) FormBadge(form)
                                RatingBadge(rating.overall)
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
                }
            }
            // ── Net results (handicap-adjusted) ──
            if (state.handicapEnabled && state.challengerMode == null && state.halfRound == null) {
                val net = remember(state.scores, state.throwOrder) { vm.getNetStandings() }
                if (net.any { it.handicap > 0 }) {
                    Spacer(Modifier.height(12.dp))
                    NetResultsCard(net)
                }
            }
            if (rankings.isNotEmpty()) { Spacer(Modifier.height(8.dp)); RatingBreakdownCard(vm.getRating(rankings[0])) }
            // ── Match awards (CS2-style end-of-round cards) ──
            val awards = remember(state.scores, state.throwOrder) { vm.getMatchAwards() }
            if (awards.values.any { it.isNotEmpty() }) {
                Spacer(Modifier.height(16.dp))
                MatchAwardsSection(awards, rankings)
            }
            // ── Social: predictions reveal + MVP vote (normal full rounds) ──
            if (state.challengerMode == null && state.halfRound == null && rankings.size >= 2) {
                val latest = vm.finishedGame()
                if (latest != null) {
                    val preds = latest.social?.predictions ?: emptyMap()
                    if (preds.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        PredictionsReveal(preds, rankings.first(), rankings.last())
                    }
                    Spacer(Modifier.height(16.dp))
                    MvpVoteCard(vm, latest.id, rankings, latest.social?.mvpVotes ?: emptyList())
                }
            }
            Spacer(Modifier.height(12.dp))
            ScorecardTable(rankings.map { it to (state.scores[it] ?: emptyList()) },
                CourseData(name = course.name, holes = ph))

            // ── Shareable result card (captured to PNG) ──
            Spacer(Modifier.height(16.dp))
            val shareRows = rankings.map { Triple(it, vm.totalScore(it), vm.totalScore(it) - playPar) }
            val shareDate = vm.finishedGame()?.let { Fmt.roundDate(it) } ?: ""
            Box(Modifier.drawWithCache {
                val w = size.width.toInt(); val h = size.height.toInt()
                onDrawWithContent {
                    val pictureCanvas = androidx.compose.ui.graphics.Canvas(sharePicture.beginRecording(w, h))
                    draw(this, this.layoutDirection, pictureCanvas, this.size) { this@onDrawWithContent.drawContent() }
                    sharePicture.endRecording()
                    drawIntoCanvas { it.nativeCanvas.drawPicture(sharePicture) }
                }
            }) {
                ShareCard(course.name, shareDate, state.challengerMode, shareRows, awards)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { shareBitmap(context, pictureToBitmap(sharePicture), S.importFailed) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(AppIcons.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.shareImage)
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { vm.navigateTo(Screen.HISTORY) }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(AppIcons.Stats, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.history)
                }
                Button(onClick = { vm.newGame() }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(AppIcons.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.newGame)
                }
            }
        }
    }
}

@Composable
fun NetResultsCard(net: List<NetStanding>) {
    ElevatedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Handicap, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(S.netResults, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            net.forEachIndexed { i, ns ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(30.dp)) {
                        if (i == 0) PlaceMedal(1, size = 22.dp)
                        else Text("${i + 1}.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(ns.name, modifier = Modifier.weight(1f),
                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Medium)
                    Text("${formatRelPar(ns.grossRelPar)} · ${S.handicapShort} ${ns.handicap}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    RelParChip(ns.netRelPar)
                }
            }
        }
    }
}

/** Reveal & score predictions at round end. */
@Composable
fun PredictionsReveal(predictions: Map<String, PodiumPick>, actualWinner: String, actualLoser: String) {
    if (predictions.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Prediction, S.predictionsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            predictions.forEach { (predictor, pick) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(predictor.take(8), Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1)
                    if (pick.winner.isNotBlank()) {
                        val ok = pick.winner == actualWinner
                        PickResult(winnerPick = true, name = pick.winner.take(6), ok = ok)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (pick.loser.isNotBlank()) {
                        val ok = pick.loser == actualLoser
                        PickResult(winnerPick = false, name = pick.loser.take(6), ok = ok)
                    }
                }
            }
        }
    }
}

/**
 * One revealed pick: which call it was, who, and whether it landed. Right/wrong is carried by the
 * check/cross glyph and its spoken label, not by the colour alone.
 */
@Composable
private fun PickResult(winnerPick: Boolean, name: String, ok: Boolean) {
    val c = if (ok) ScoreBirdie else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(if (winnerPick) AppIcons.Trophy else AppIcons.ThumbDown,
            if (winnerPick) S.predictWinner else S.predictLoser, Modifier.size(14.dp), tint = c)
        Text(name, fontSize = 12.sp, color = c)
        Icon(if (ok) AppIcons.Check else AppIcons.Close, if (ok) S.correct else S.wrong, Modifier.size(14.dp), tint = c)
    }
}

/** Tap-to-vote MVP at round end; persists onto the saved round. */
@Composable
fun MvpVoteCard(vm: GameViewModel, gameId: Long, players: List<String>, votes: List<String>) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Star, S.voteMvp, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(S.tapToVote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            players.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { p ->
                        val c = votes.count { it == p }
                        FilterChip(selected = c > 0, onClick = { vm.addMvpVote(gameId, p) }, modifier = Modifier.weight(1f),
                            label = { Text(if (c > 0) "${p.take(7)} ·$c" else p.take(7), maxLines = 1) })
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
