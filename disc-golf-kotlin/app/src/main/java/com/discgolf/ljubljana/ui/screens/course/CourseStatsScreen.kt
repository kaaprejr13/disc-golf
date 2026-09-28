package com.discgolf.ljubljana.ui.screens.course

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
import com.discgolf.ljubljana.ui.screens.history.*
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
fun CourseStatsScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val courseId = state.statsCourseId ?: return
    val stats = remember(state.gameHistory, courseId) { vm.getCourseStats(courseId) } ?: return
    val records = remember(state.gameHistory, courseId) { vm.getCourseRecords(courseId) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(S.holeStats, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stats.course.name, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HISTORY) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))

        if (stats.playerRounds == 0) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.QueryStats, null, Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))
                Text(S.noStatsYet, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Column
        }

        val hardest = stats.hardest
        val easiest = stats.easiest
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            StatItem(S.par, "${stats.course.totalPar}", Modifier.weight(1f))
                            StatItem(S.holes.replaceFirstChar { it.uppercase() }, "${stats.course.totalHoles}", Modifier.weight(1f))
                            StatItem(S.rounds, "${stats.games}", Modifier.weight(1f))
                        }
                        if (hardest != null && easiest != null) {
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth()) {
                                StatItem("${S.hardest} #${hardest.hole.number}",
                                    "+%.1f".format(hardest.avgVsPar), Modifier.weight(1f),
                                    valueColor = ScoreDoublePlus)
                                StatItem("${S.easiest} #${easiest.hole.number}",
                                    (if (easiest.avgVsPar >= 0) "+%.1f" else "%.1f").format(easiest.avgVsPar),
                                    Modifier.weight(1f), valueColor = ScoreBirdie)
                            }
                        }
                    }
                }
            }
            if (records.isNotEmpty()) {
                item {
                    Text(S.courseRecords, style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                item { CourseRecordsCard(records) }
            }
            item {
                Text(S.holeByHole, style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            items(stats.holes) { hs -> HoleStatCard(hs) }
        }
    }
}

@Composable
fun HoleStatCard(hs: CourseHoleStat) {
    Card(Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(MaterialTheme.colorScheme.primaryContainer, 40) {
                    Text("${hs.hole.number}", fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${S.par} ${hs.hole.par} · ${hs.hole.distance}m", fontWeight = FontWeight.SemiBold)
                    Text(difficultyStars(hs.hole.difficulty), fontSize = 12.sp, color = ScoreBogey)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("%.2f".format(hs.avgScore), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    val rel = hs.avgVsPar
                    val relColor = relParColor(if (rel > 0) 1 else if (rel < 0) -1 else 0)
                    Surface(shape = RoundedCornerShape(8.dp), color = relColor.copy(alpha = 0.15f)) {
                        Text((if (rel >= 0) "+%.1f" else "%.1f").format(rel),
                            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            color = relColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // birdie / par / bogey+ proportion bar
            Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))) {
                if (hs.birdieRate > 0) Box(Modifier.weight(hs.birdieRate).fillMaxHeight().background(ScoreBirdie))
                if (hs.parRate > 0) Box(Modifier.weight(hs.parRate).fillMaxHeight().background(ScorePar))
                if (hs.bogeyPlusRate > 0) Box(Modifier.weight(hs.bogeyPlusRate).fillMaxHeight().background(ScoreDoublePlus))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                MiniStat(S.birdieRate, "${Math.round(hs.birdieRate * 100)}%", ScoreBirdie, Modifier.weight(1f))
                MiniStat(S.parRate, "${Math.round(hs.parRate * 100)}%", ScorePar, Modifier.weight(1f))
                MiniStat(S.bogeyRate, "${Math.round(hs.bogeyPlusRate * 100)}%", ScoreDoublePlus, Modifier.weight(1f))
                MiniStat(S.bestScoreLabel, "${hs.bestScore}", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CourseRecordsCard(records: List<CourseRecord>) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            records.forEachIndexed { i, r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.emoji, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(buildString {
                            append(r.holder)
                            if (r.date.isNotBlank()) append(" · ${r.date}")
                        }, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(r.value, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                if (i < records.size - 1) Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}
