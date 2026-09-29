package com.discgolf.ljubljana.ui.screens.home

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
import com.discgolf.ljubljana.ui.screens.leaderboard.*
import com.discgolf.ljubljana.ui.screens.player.*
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

@Composable
fun HomeScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val onThisDay = remember(state.gameHistory) { vm.getOnThisDay() }

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.dataProblem) {
            val files = remember(state.dataProblem) { vm.quarantinedFiles() }
            DataProblemCard(files) { vm.acknowledgeDataProblem() }
        }
        // ── Crash-safe resume: offer to continue an interrupted round ──
        state.resumable?.let { rg ->
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(Modifier.padding(16.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Pause, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.resumeRound, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("${rg.activeCourse.name} · ${S.resumeAt(rg.currentHole, rg.playingHoles.size)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.resumeGame() }, modifier = Modifier.weight(1f)) {
                            Icon(AppIcons.Play, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(S.resumeAction)
                        }
                        TextButton(onClick = { vm.discardResumable() }) { Text(S.discardAction) }
                    }
                }
            }
        }
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(AppIcons.Disc, null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.height(8.dp))
                Text(S.discGolf, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${S.courses(state.courses.size)} · ${S.players(state.savedPlayers.size)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
            }
        }

        HomeDashboard(vm)

        onThisDay?.let { g -> OnThisDayCard(g) { vm.selectGame(g) } }

        Button(onClick = { vm.navigateTo(Screen.SELECT_COURSE) }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(AppIcons.Add, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.newGame, style = MaterialTheme.typography.labelLarge)
        }
        FilledTonalButton(onClick = { vm.navigateTo(Screen.HISTORY) }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(AppIcons.Stats, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.gameHistory, style = MaterialTheme.typography.labelLarge)
            if (state.gameHistory.isNotEmpty()) {
                Spacer(Modifier.width(8.dp)); Badge { Text("${state.gameHistory.size}") }
            }
        }
        FilledTonalButton(onClick = { vm.openLeaderboard() }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(AppIcons.Trophy, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.leaderboard, style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(onClick = { vm.navigateTo(Screen.SETTINGS) }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(AppIcons.Settings, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.settings, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Home "season pulse": season leader plus the primary player's form, streaks & next milestone. */
@Composable
fun HomeDashboard(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val d = remember(state.gameHistory, state.primaryPlayer, state.savedPlayers) { vm.getDashboard() }
    if (d.totalRounds == 0) return
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    AnimatedVisibility(visible = show, enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 6 }) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(S.dashSeason.uppercase(), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                Spacer(Modifier.height(10.dp))
                d.seasonLeader?.let { l ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Crown, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.dashLeader, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(l.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Fmt.dgr(l.avgDgr), fontWeight = FontWeight.Bold, color = ratingColor(l.avgDgr))
                            Text("${S.points(l.points)} · ${S.wins(l.wins)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (d.primary == null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { vm.navigateTo(Screen.SETTINGS) }) {
                        Icon(AppIcons.Person, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text(S.dashPickPlayer)
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(MaterialTheme.colorScheme.tertiaryContainer, 36) {
                            Text(d.primary.take(1).uppercase(), fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.primary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (d.primaryForm != null) FormBadge(d.primaryForm)
                                if (d.winStreak >= 2) IconLabel(AppIcons.Flame, "${d.winStreak}",
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    iconSize = 16.dp, gap = 2.dp, iconDescription = S.dashWinStreak)
                                if (d.playStreakWeeks >= 2) IconLabel(AppIcons.Calendar, "${d.playStreakWeeks}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    iconSize = 16.dp, gap = 2.dp, iconDescription = S.dashWeeksActive)
                            }
                        }
                        if (d.primaryTrend.size >= 2) MiniSparkline(d.primaryTrend, Modifier.width(64.dp).height(32.dp))
                    }
                    d.nextMilestone?.let { m ->
                        Spacer(Modifier.height(14.dp))
                        Text(S.dashNextMilestone, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.def.emoji, fontSize = 20.sp); Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.def.name, style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                @Suppress("DEPRECATION")
                                LinearProgressIndicator(progress = m.fraction,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${m.current}/${m.def.target}", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    vm.getGoalProgress(d.primary)?.let { gp ->
                        Spacer(Modifier.height(14.dp))
                        IconLabel(AppIcons.Target, S.seasonGoal, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, iconSize = 14.dp, gap = 4.dp)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            @Suppress("DEPRECATION")
                            LinearProgressIndicator(progress = gp.fraction,
                                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = if (gp.done) ScoreBirdie else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text("${gp.current}/${gp.target}", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (gp.done) ScoreBirdie else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

/** Player-detail card to set / track a personal "rounds this season" goal. */
@Composable
fun GoalCard(vm: GameViewModel, player: String) {
    val progress = vm.getGoalProgress(player)
    var editing by remember { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconLabel(AppIcons.Target, S.seasonGoal, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
                if (progress != null) {
                    TextButton(onClick = { editing = true }) { Text(S.editGoal) }
                    TextButton(onClick = { vm.clearGoal(player) }) { Text(S.clearGoal) }
                }
            }
            if (progress == null) {
                Text(S.seasonGoalDesc, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(onClick = { editing = true }) {
                    Icon(AppIcons.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(S.setGoal)
                }
            } else {
                Spacer(Modifier.height(10.dp))
                @Suppress("DEPRECATION")
                LinearProgressIndicator(progress = progress.fraction,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (progress.done) ScoreBirdie else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(if (progress.done) S.goalReached else S.goalProgress(progress.current, progress.target),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = if (progress.done) ScoreBirdie else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
    if (editing) {
        GoalSettingDialog(
            initial = progress?.target ?: 20,
            onConfirm = { vm.setGoal(player, it); editing = false },
            onDismiss = { editing = false }
        )
    }
}

@Composable
fun GoalSettingDialog(initial: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var target by remember { mutableStateOf(initial.coerceAtLeast(1)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(S.seasonGoal) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(S.goalRoundsTarget, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FilledIconButton(onClick = { target = (target - 1).coerceAtLeast(1) }) { Icon(AppIcons.Remove, S.oneLess) }
                    Text("$target", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    FilledIconButton(onClick = { target += 1 }) { Icon(AppIcons.Add, S.oneMore) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(target) }) { Text(S.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(S.cancel) } }
    )
}

@Composable
fun OnThisDayCard(game: GameRecord, onOpen: () -> Unit) {
    val winner = game.players.minByOrNull { it.total }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.Calendar, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${S.onThisDay} · ${Fmt.roundDate(game)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${game.courseName} — ", Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconLabel(AppIcons.Trophy, winner?.name ?: "", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, iconSize = 14.dp, gap = 2.dp,
                        iconDescription = S.winner)
                }
            }
            Icon(AppIcons.ChevronRight, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
