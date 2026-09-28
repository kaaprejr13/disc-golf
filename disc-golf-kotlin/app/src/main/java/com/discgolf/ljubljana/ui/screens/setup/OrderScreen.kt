package com.discgolf.ljubljana.ui.screens.setup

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
fun OrderScreen(vm: GameViewModel, isNext: Boolean) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val rankings = remember(state.scores) { vm.getRankings() }
    val parSoFar = if (isNext) vm.parUpTo(state.currentHole - 1) else 0
    val lang = state.lang
    var confirmBack by remember { mutableStateOf(false) }
    // Between holes, "back" means "fix the hole I just entered" — ask first, and never let the
    // system back gesture skip ahead to the next hole.
    BackHandler(enabled = isNext) { confirmBack = true }
    if (confirmBack && isNext) {
        val ph = state.playingHoles
        val prev = ph.getOrNull(state.currentHole - 2)?.number ?: (state.currentHole - 1)
        val next = ph.getOrNull(state.currentHole - 1)?.number ?: state.currentHole
        DestructiveConfirmDialog(
            title = S.backToHoleTitle(prev), body = S.backToHoleBody(prev, next), confirmLabel = S.goBack,
            onConfirm = { confirmBack = false; vm.goBackToHole() },
            onDismiss = { confirmBack = false }
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (isNext) "${S.hole} ${state.currentHole} — ${S.throwOrder}" else S.startingOrder) },
            navigationIcon = {
                if (isNext) {
                    IconButton(onClick = { confirmBack = true }) { Icon(Icons.Filled.ArrowBack, S.back) }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (isNext) {
                Text(S.basedOnHole(state.currentHole - 1), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
            }
            state.throwOrder.forEachIndexed { i, player ->
                val scores = state.scores[player] ?: emptyList()
                val lastScore = scores.lastOrNull()
                val isFirst = i == 0
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor =
                    if (isFirst) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(player, fontWeight = if (isFirst) FontWeight.Bold else FontWeight.Medium) },
                        supportingContent = if (isNext && scores.isNotEmpty()) { {
                            val total = vm.totalScore(player); val rel = total - parSoFar
                            Text(buildString {
                                append("${S.total}: $total (${formatRelPar(rel)})")
                                if (lastScore != null) append(" · ${S.last}: $lastScore (${holeName(lastScore, state.playingHoles[state.currentHole - 2].par)})")
                            })
                        } } else null,
                        leadingContent = {
                            CircleIcon(
                                if (isFirst) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text("${i + 1}",
                                    color = if (isFirst) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold)
                            }
                        },
                        trailingContent = if (isFirst) { {
                            AssistChip(onClick = {}, label = { Text(S.tee, fontSize = 12.sp) },
                                leadingIcon = { Text("🥏", fontSize = 14.sp) })
                        } } else null,
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }
            if (!isNext && state.challengerMode == null && state.halfRound == null && state.players.size >= 3) {
                Spacer(Modifier.height(8.dp))
                PredictionsCard(vm, state.players, state.predictions)
            }
            if (isNext) {
                Spacer(Modifier.height(8.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(S.standingsAfter(state.currentHole - 1), style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
                        rankings.forEachIndexed { i, p ->
                            val total = vm.totalScore(p); val rel = total - parSoFar
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                                Text(p, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text("$total", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = relParColor(rel).copy(alpha = 0.15f)
                                ) {
                                    Text(formatRelPar(rel), Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        color = relParColor(rel), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (isNext) {
            TextButton(onClick = { vm.goBackToHole() },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Icon(Icons.Filled.Undo, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(S.undoLastHole)
            }
        }
        Button(onClick = { if (isNext) vm.continueToHole() else vm.startGame() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(56.dp)) {
            Text(if (isNext) S.playHole(state.currentHole) else S.startGame, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.ArrowForward, null, Modifier.size(18.dp))
        }
    }
}

/** Optional pre-round podium predictions (winner + last) per player. */
@Composable
fun PredictionsCard(vm: GameViewModel, players: List<String>, predictions: Map<String, PodiumPick>) {
    var expanded by remember { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
                Text("🔮 ${S.predictionsTitle}", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${predictions.size}/${players.size}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(20.dp))
            }
            if (expanded) {
                Text(S.predictionsHint, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                players.forEach { predictor ->
                    val pick = predictions[predictor]
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(predictor.take(8), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium, maxLines = 1)
                        Text("🏆", fontSize = 13.sp)
                        PlayerDropdown(S.predictWinner, pick?.winner, players) { w -> vm.setPrediction(predictor, w, pick?.loser ?: "") }
                        Spacer(Modifier.width(4.dp))
                        Text("💩", fontSize = 13.sp)
                        PlayerDropdown(S.predictLoser, pick?.loser, players) { l -> vm.setPrediction(predictor, pick?.winner ?: "", l) }
                    }
                }
            }
        }
    }
}
