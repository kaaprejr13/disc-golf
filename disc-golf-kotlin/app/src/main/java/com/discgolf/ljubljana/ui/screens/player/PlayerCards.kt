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

/** Bilingual rule-based talking points about a player. */
@Composable
fun CoachReportCard(lines: List<String>) {
    if (lines.isEmpty()) return
    ElevatedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Scouting, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(S.scoutingReport, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.height(8.dp))
            lines.forEach { line ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•  ", color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(line, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
    }
}

@Composable
fun ConsistencyCard(cp: ConsistencyProfile) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(S.consistencyTitle, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                val volatile = cp.stdDev >= 4f
                Surface(shape = RoundedCornerShape(8.dp),
                    color = (if (volatile) ScoreDoublePlus else ScoreBirdie).copy(alpha = 0.15f)) {
                    Text(if (volatile) S.volatileTag else S.steadyTag,
                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        color = if (volatile) ScoreDoublePlus else ScoreBirdie)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                StatItem(S.typicalRange, "${formatRelPar(cp.bestRelPar)} … ${formatRelPar(cp.worstRelPar)}", Modifier.weight(1f))
                StatItem("± SD", Fmt.decimal(cp.stdDev, 1), Modifier.weight(1f))
            }
            if (cp.front9Avg != null && cp.back9Avg != null) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    StatItem(S.front9, signed1f(cp.front9Avg), Modifier.weight(1f), valueColor = relParColor(Math.round(cp.front9Avg)))
                    StatItem(S.back9, signed1f(cp.back9Avg), Modifier.weight(1f), valueColor = relParColor(Math.round(cp.back9Avg)))
                }
            }
        }
    }
}

@Composable
fun DreamRoundCard(dream: DreamRound, avgTotal: Float) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(S.dreamRound, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(S.dreamRoundDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${dream.dreamTotal}", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = ScoreBirdie)
                Spacer(Modifier.width(8.dp)); RelParChip(dream.dreamTotal - dream.par)
                Spacer(Modifier.weight(1f))
                val gap = avgTotal - dream.dreamTotal
                Column(horizontalAlignment = Alignment.End) {
                    Text(S.gapToDream, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Fmt.decimal(gap, 1), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = relParColor(Math.round(gap)))
                }
            }
        }
    }
}

@Composable
internal fun LeakRow(label: String, avgVsPar: Float) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(signed1f(avgVsPar), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
            color = relParColor(Math.round(avgVsPar)))
    }
}

/** 18-cell green/red ownership grid + par / difficulty leak breakdown. */
@Composable
fun HoleHeatmapCard(holePerf: List<PlayerHolePerf>, courseHoles: List<HoleData>) {
    if (holePerf.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(S.holeHeatmap, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            holePerf.chunked(9).forEach { rowPerf ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    rowPerf.forEach { hp ->
                        val v = hp.avgVsPar
                        val c = relParColor(Math.round(v))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp))
                                .background(c.copy(alpha = 0.18f + minOf(kotlin.math.abs(v), 2f) / 2f * 0.5f)),
                                contentAlignment = Alignment.Center) {
                                Text("${hp.number}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c)
                            }
                            Text(signed1f(v), fontSize = 9.sp, color = c)
                        }
                    }
                    repeat(9 - rowPerf.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(S.scoringLeaks, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            holePerf.groupBy { it.par }.toSortedMap().forEach { (par, list) ->
                LeakRow("${S.parGroupLabel(par)} · ${list.size}", list.map { it.avgVsPar }.average().toFloat())
            }
            if (courseHoles.size == holePerf.size) {
                val hard = holePerf.filterIndexed { i, _ -> courseHoles[i].difficulty >= 4 }
                val easy = holePerf.filterIndexed { i, _ -> courseHoles[i].difficulty <= 2 }
                if (hard.isNotEmpty()) LeakRow("${S.hardest} ★★★★+", hard.map { it.avgVsPar }.average().toFloat())
                if (easy.isNotEmpty()) LeakRow("${S.easiest} ★★", easy.map { it.avgVsPar }.average().toFloat())
            }
        }
    }
}

@Composable
fun HoleTargetsCard(targets: List<HoleTarget>) {
    if (targets.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(S.strategyCard, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            targets.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { t ->
                        Surface(Modifier.weight(1f), shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
                            Column(Modifier.padding(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("H${t.number}", style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    if (t.attack) Icon(AppIcons.Target, S.attackHole, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                Text("${S.targetLabel} ${t.target}", style = MaterialTheme.typography.bodySmall)
                                IconLabel(AppIcons.Birdie, Fmt.percent(t.birdiePct),
                                    style = LocalTextStyle.current.copy(fontSize = 10.sp), color = ScoreBirdie,
                                    iconSize = 12.dp, gap = 2.dp, iconDescription = S.birdie)
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
fun HoleHighlightRow(label: String, perf: PlayerHolePerf, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircleIcon(accent.copy(alpha = 0.18f), 36) {
            Text("${perf.number}", fontWeight = FontWeight.Bold, color = accent, fontSize = 14.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${S.hole} ${perf.number} · ${S.par} ${perf.par}", style = MaterialTheme.typography.bodyMedium)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(Fmt.decimal(perf.avgScore, 1), fontWeight = FontWeight.Bold)
            val rel = perf.avgVsPar
            Text(Fmt.signed(rel, 1), fontSize = 12.sp,
                color = relParColor(if (rel > 0) 1 else if (rel < 0) -1 else 0), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StrokesGainedCard(data: List<HoleSG>) {
    if (data.isEmpty()) return
    val totalGained = data.sumOf { it.gained.toDouble() }.toFloat()
    val maxAbs = (data.maxOfOrNull { kotlin.math.abs(it.gained) } ?: 0.5f).coerceAtLeast(0.5f)
    val gainColor = ScoreBirdie
    val lossColor = ScoreDoublePlus
    val zeroColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tm = rememberTextMeasurer()
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(S.strokesGained, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(Fmt.signed(totalGained, 1),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = if (totalGained >= 0) gainColor else lossColor)
            }
            Text(S.perRound, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            val reveal = remember(data) { Animatable(0f) }
            LaunchedEffect(data) { reveal.animateTo(1f, tween(750)) }
            Canvas(Modifier.fillMaxWidth().height(120.dp).drawWithContent {
                val scope = this
                clipRect(right = size.width * reveal.value) { scope.drawContent() }
            }) {
                val n = data.size
                val botPad = 14f
                val midY = (size.height - botPad) / 2f
                val gap = 3f
                val barW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
                val maxBar = midY - 6f
                drawLine(zeroColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.5f)
                data.forEachIndexed { i, h ->
                    val x = i * (barW + gap)
                    val barH = (kotlin.math.abs(h.gained) / maxAbs) * maxBar
                    val color = if (h.gained >= 0) gainColor else lossColor
                    val top = if (h.gained >= 0) midY - barH else midY
                    drawRect(color, topLeft = Offset(x, top), size = Size(barW, barH.coerceAtLeast(0f)))
                    if (n <= 18) {
                        val lbl = tm.measure("${h.number}", TextStyle(fontSize = 7.sp, color = labelColor))
                        drawText(lbl, topLeft = Offset(
                            (x + barW / 2f - lbl.size.width / 2f).coerceIn(0f, (size.width - lbl.size.width).coerceAtLeast(0f)),
                            size.height - lbl.size.height))
                    }
                }
            }
        }
    }
}
