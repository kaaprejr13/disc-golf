package com.discgolf.ljubljana.ui.screens.history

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
import com.discgolf.ljubljana.ui.screens.home.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val stats = remember(state.gameHistory) { vm.getPlayerStats() }
    val statsCourse = remember(state.gameHistory, state.courses) {
        val id = state.gameHistory
            .filter { it.challengerMode == null && it.halfRound == null }
            .groupingBy { it.courseId }.eachCount().maxByOrNull { it.value }?.key
        state.courses.find { it.id == id }
    }
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(S.clearAllHistory) },
            text = { Text(if (state.syncConfigured) S.clearHistoryConfirmSynced else S.clearHistoryConfirm) },
            confirmButton = {
                TextButton(onClick = { showClearConfirm = false; vm.clearHistory() }) {
                    Text(S.clearAllHistory, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text(S.cancel) } }
        )
    }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.historyStats) },
            navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (statsCourse != null) {
                item {
                    ElevatedCard(onClick = { vm.openCourseStats(statsCourse.id) }, modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(S.holeStats, fontWeight = FontWeight.Bold) },
                            supportingContent = { Text(statsCourse.name) },
                            leadingContent = {
                                CircleIcon(MaterialTheme.colorScheme.tertiaryContainer, 40) {
                                    Icon(AppIcons.Course, null, Modifier.size(22.dp),
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                            },
                            trailingContent = { Icon(AppIcons.ChevronRight, null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                    }
                }
            }
            if (stats.isNotEmpty()) {
                item {
                    Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                        Text(S.playerStatistics, style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(S.tapForDetails, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                }
                items(stats) { s ->
                    ElevatedCard(onClick = { vm.selectPlayer(s.name) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (s.latestForm != null) {
                                    FormBadge(s.latestForm)
                                    Spacer(Modifier.width(4.dp))
                                }
                                RatingBadge(s.avgRating)
                                Icon(AppIcons.ChevronRight, null, Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth()) {
                                StatItem(S.games.replaceFirstChar { it.uppercase() }, "${s.games}", Modifier.weight(1f))
                                StatItem(S.avg, Fmt.decimal(s.avgScore, 1), Modifier.weight(1f))
                                StatItem("${S.avg} ±", formatRelPar(s.avgRelPar.toInt()), Modifier.weight(1f),
                                    valueColor = relParColor(s.avgRelPar.toInt()))
                                StatItem(S.bestDgr, Fmt.dgr(s.bestRating), Modifier.weight(1f),
                                    valueColor = ratingColor(s.bestRating))
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text(S.pastGames, style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            }
            if (state.gameHistory.isEmpty()) {
                item {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(AppIcons.Round, null, Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.height(8.dp))
                            Text(S.noGamesYet, style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(state.gameHistory, key = { it.id }) { game -> GameHistoryCard(game, vm) }
                item {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { showClearConfirm = true }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Icon(AppIcons.DeleteForever, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text(S.clearAllHistory)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameHistoryCard(game: GameRecord, vm: GameViewModel) {
    val winner = game.players.minByOrNull { it.total } ?: return
    Card(onClick = { vm.selectGame(game) }, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(Fmt.roundDate(game), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (game.challengerMode != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (game.challengerMode == "normal") MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    "${S.challengerEmoji(game.challengerMode)} ${S.challengerName(game.challengerMode)}",
                                    Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (game.halfRound != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                val chip = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                val chipStyle = LocalTextStyle.current.copy(fontSize = 10.sp)
                                when (game.halfRound) {
                                    "first" -> IconLabel(AppIcons.FirstHalf, S.firstHalf, chip, style = chipStyle,
                                        fontWeight = FontWeight.Bold, iconSize = 12.dp, gap = 3.dp)
                                    "second" -> IconLabel(AppIcons.SecondHalf, S.secondHalf, chip, style = chipStyle,
                                        fontWeight = FontWeight.Bold, iconSize = 12.dp, gap = 3.dp)
                                    "reverse" -> Icon(AppIcons.Reverse, S.challengerName("reverse_nine"), chip.size(12.dp))
                                    else -> {}
                                }
                            }
                        }
                    }
                    Text(game.courseName, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                }
                IconButton(onClick = { vm.deleteGame(game.id) }, modifier = Modifier.size(32.dp)) {
                    Icon(AppIcons.Delete, S.delete, Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Trophy, S.winner, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(winner.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Text("${winner.total} (${formatRelPar(winner.relPar)})", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f)); RatingBadge(winner.rating.overall)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())) {
                game.players.forEach { p ->
                    SuggestionChip(onClick = {}, label = {
                        Text("${p.name}: ", fontSize = 12.sp)
                        Text(formatRelPar(p.relPar), fontSize = 12.sp,
                            color = relParColor(p.relPar), fontWeight = FontWeight.Bold)
                    })
                }
            }
        }
    }
}
