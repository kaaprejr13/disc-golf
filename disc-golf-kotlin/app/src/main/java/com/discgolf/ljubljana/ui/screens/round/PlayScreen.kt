package com.discgolf.ljubljana.ui.screens.round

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
import com.discgolf.ljubljana.ui.components.ds.ScoreStrings
import com.discgolf.ljubljana.ui.screens.course.*
import com.discgolf.ljubljana.ui.screens.history.*
import com.discgolf.ljubljana.ui.screens.home.*
import com.discgolf.ljubljana.ui.screens.leaderboard.*
import com.discgolf.ljubljana.ui.screens.player.*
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

/** Collapsible live standings + projected finish shown on the Play screen. */
@Composable
fun LiveStandingsCard(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var expanded by remember { mutableStateOf(false) }
    val ranks = vm.getRankings()
    if (ranks.isEmpty()) return
    val played = state.currentHole - 1
    val totalHoles = state.playingHoles.size
    val parSoFar = vm.parUpTo(played)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
                IconLabel(AppIcons.Standings, S.standings, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold)
                val leader = ranks[0]; val lr = vm.totalScore(leader) - parSoFar
                PlaceMedal(1, size = 18.dp)
                Text(" $leader ", style = MaterialTheme.typography.bodySmall)
                Text(formatRelPar(lr), style = MaterialTheme.typography.bodySmall, color = relParColor(lr), fontWeight = FontWeight.Bold)
                Icon(if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore, null, Modifier.size(20.dp))
            }
            if (expanded) {
                Spacer(Modifier.height(4.dp))
                ranks.forEachIndexed { i, p ->
                    val tot = vm.totalScore(p); val rel = tot - parSoFar
                    val projected = if (played > 0) Math.round(rel.toFloat() / played * totalHoles) else null
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", Modifier.width(22.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(p, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("$tot ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        RelParChip(rel)
                        if (projected != null) {
                            Spacer(Modifier.width(6.dp))
                            Text("→ ${formatRelPar(projected)}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (played > 0) {
                    Text("${S.projected} · $played/$totalHoles", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                // ── Par-buster ghost: leader's pace vs the course record ──
                if (state.challengerMode == null && state.halfRound == null && played > 0) {
                    val best = state.activeCourse?.let { vm.getCourseBestTotal(it.id) }
                    if (best != null) {
                        val ghostPace = Math.round(best.toFloat() / totalHoles * played)
                        val diff = vm.totalScore(ranks[0]) - ghostPace
                        IconLabel(AppIcons.Target, "${S.ghostRecord}: ${if (diff > 0) "+$diff" else if (diff < 0) "$diff" else "="}",
                            Modifier.padding(top = 2.dp), style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold, color = relParColor(diff), iconSize = 14.dp, gap = 4.dp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val ph = state.playingHoles
    if (ph.isEmpty()) return
    val hole = ph[state.currentHole - 1]
    val cumulPar = vm.parUpTo(state.currentHole - 1)
    var pickerPlayer by remember { mutableStateOf<String?>(null) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var confirmBack by remember { mutableStateOf(false) }
    // Back used to undo the previous hole silently (and wipe this hole's entries). An edge
    // swipe with the phone in hand is too easy — always ask first.
    BackHandler(enabled = state.currentHole > 1) { confirmBack = true }
    val hasFreak = state.throwOrder.any { val v = state.holeScores[it] ?: hole.par; v == 1 || v >= hole.par + 5 }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = {
                val holeLabel = if (hole.number != state.currentHole) "${S.hole} ${hole.number} (${state.currentHole}/${ph.size})"
                    else S.holeOf(state.currentHole, ph.size)
                Text(holeLabel)
            },
            navigationIcon = {
                IconButton(onClick = {
                    if (state.currentHole > 1) confirmBack = true
                    else vm.back()
                }) { Icon(AppIcons.Back, S.back) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                SuggestionChip(onClick = {}, label = { Text("${S.par} ${hole.par}") },
                    icon = { Icon(AppIcons.Par, null, Modifier.size(18.dp)) })
                SuggestionChip(onClick = {}, label = { Text("${hole.distance}m") },
                    icon = { Icon(AppIcons.Distance, null, Modifier.size(18.dp)) })
                SuggestionChip(onClick = {}, label = { Text(difficultyStars(hole.difficulty), fontSize = 11.sp) })
            }
            Spacer(Modifier.height(12.dp))
            val animatedProgress by animateFloatAsState(
                targetValue = (state.currentHole - 1f) / ph.size,
                animationSpec = tween(500), label = "holeProgress")
            @Suppress("DEPRECATION")
            LinearProgressIndicator(
                progress = animatedProgress,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant)

            // Challenger mode indicator
            val mode = state.challengerMode
            if (mode != null && mode != ChallengerMode.NORMAL) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(S.challengerEmoji(mode.id), fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(S.challengerName(mode.id), style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        if (mode == ChallengerMode.JOKER_HOLES && state.currentHole in state.jokerHoles) {
                            Spacer(Modifier.width(6.dp))
                            IconLabel(AppIcons.Joker, "JOKER!", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error,
                                iconSize = 16.dp, gap = 4.dp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            LiveStandingsCard(vm)
            Spacer(Modifier.height(12.dp))

            state.throwOrder.forEachIndexed { i, player ->
                val hs = state.holeScores[player] ?: hole.par
                val holeDiff = hs - hole.par
                val cumDiff = vm.totalScore(player) - cumulPar
                val circleColor = when (i) {
                    0 -> MaterialTheme.colorScheme.primary
                    1 -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val circleTextColor = when (i) {
                    0 -> MaterialTheme.colorScheme.onPrimary
                    1 -> MaterialTheme.colorScheme.onTertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                ElevatedCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(circleColor, 36) {
                            Text("${i + 1}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = circleTextColor)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(player, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${S.total}: ${vm.totalScore(player)} ", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRelPar(cumDiff), style = MaterialTheme.typography.bodySmall,
                                    color = relParColor(cumDiff), fontWeight = FontWeight.Bold)
                            }
                        }
                        FilledIconButton(onClick = { vm.updateHoleScore(player, -1) },
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Icon(AppIcons.Remove, ScoreStrings.decreaseScore(player), Modifier.size(20.dp))
                        }
                        Column(Modifier.width(52.dp).clip(RoundedCornerShape(8.dp)).clickable { pickerPlayer = player },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedContent(
                                targetState = hs,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.6f, animationSpec = tween(220)) + fadeIn(tween(220)))
                                        .togetherWith(scaleOut(targetScale = 1.4f, animationSpec = tween(180)) + fadeOut(tween(180)))
                                        .using(SizeTransform(clip = false))
                                },
                                label = "holeScore"
                            ) { v ->
                                Text("$v", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = relParColor(holeDiff).copy(alpha = 0.15f)
                            ) {
                                Text(formatRelPar(holeDiff), Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = relParColor(holeDiff))
                            }
                        }
                        FilledIconButton(onClick = { vm.updateHoleScore(player, 1) },
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Icon(AppIcons.Add, ScoreStrings.increaseScore(player), Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        Button(onClick = { if (hasFreak) confirmSubmit = true else vm.submitHole() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(56.dp)) {
            Text(if (state.currentHole >= ph.size) S.finishRound else S.nextHole,
                style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
            Icon(if (state.currentHole >= ph.size) AppIcons.Trophy else AppIcons.Forward,
                null, Modifier.size(18.dp))
        }
    }

    // Tap-to-pick score entry
    pickerPlayer?.let { pp ->
        ScorePickerDialog(
            par = hole.par,
            current = state.holeScores[pp] ?: hole.par,
            onPick = { vm.setHoleScore(pp, it); pickerPlayer = null },
            onDismiss = { pickerPlayer = null }
        )
    }
    if (confirmBack) {
        val prev = ph.getOrNull(state.currentHole - 2)?.number ?: (state.currentHole - 1)
        DestructiveConfirmDialog(
            title = S.backToHoleTitle(prev), body = S.backToHoleBody(prev, hole.number), confirmLabel = S.goBack,
            onConfirm = { confirmBack = false; vm.goBackToHole() },
            onDismiss = { confirmBack = false }
        )
    }
    // Sanity guard for an ace / blow-up
    if (confirmSubmit) {
        AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text(S.unusualScoreTitle) },
            text = { Text(S.unusualScoreBody) },
            confirmButton = { TextButton(onClick = { confirmSubmit = false; vm.submitHole() }) { Text(S.submitAnyway) } },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text(S.cancel) } }
        )
    }
}
