package com.discgolf.ljubljana.ui.charts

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
import com.discgolf.ljubljana.ui.components.*
import com.discgolf.ljubljana.ui.screens.course.*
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

/** A tiny DGR sparkline for the Home dashboard (last point coloured by trend direction). */
@Composable
fun MiniSparkline(values: List<Float>, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    val lineColor = MaterialTheme.colorScheme.primary
    val accent = if (values.last() >= values.first()) ScoreBirdie else ScoreDoublePlus
    val lo = values.min(); val hi = values.max()
    val range = (hi - lo).coerceAtLeast(0.01f)
    Canvas(modifier) {
        val n = values.size
        fun px(i: Int) = size.width * (i / (n - 1f))
        fun py(v: Float) = 4f + (size.height - 8f) * (1f - (v - lo) / range)
        val path = Path().apply {
            moveTo(px(0), py(values[0]))
            for (i in 1 until n) lineTo(px(i), py(values[i]))
        }
        drawPath(path, lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
        drawCircle(accent, radius = 5f, center = Offset(px(n - 1), py(values.last())))
    }
}

@Composable
fun DgrTrendChart(values: List<Float>, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    val n = values.size
    val lo = values.min()
    val hi = values.max()
    // Nice padded bounds rounded to 0.05, always bracketing 1.00.
    val minV = (kotlin.math.floor((minOf(lo, 1.0f) - 0.04f) * 20f) / 20f)
    val maxV = (kotlin.math.ceil((maxOf(hi, 1.0f) + 0.04f) * 20f) / 20f)
    val range = (maxV - minV).coerceAtLeast(0.05f)
    val maxIdx = values.indexOf(hi)
    val minIdx = values.indexOf(lo)

    val tm = rememberTextMeasurer()
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val baseColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val pointGood = ScoreBirdie
    val pointBad = ScoreDoublePlus
    val labelStyle = TextStyle(fontSize = 9.sp, color = axisColor)

    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { reveal.animateTo(1f, tween(750)) }
    Canvas(modifier.fillMaxWidth().height(168.dp).drawWithContent {
        val scope = this
        clipRect(right = size.width * reveal.value) { scope.drawContent() }
    }) {
        val leftPad = 34f; val rightPad = 14f; val topPad = 14f; val botPad = 20f
        val chartW = size.width - leftPad - rightPad
        val chartH = size.height - topPad - botPad
        fun px(i: Int) = leftPad + chartW * (i / (n - 1f))
        fun py(v: Float) = topPad + chartH * (1f - (v - minV) / range)

        // Horizontal gridlines + Y labels (4 ticks)
        val ticks = 3
        for (t in 0..ticks) {
            val v = minV + range * (t / ticks.toFloat())
            val y = py(v)
            drawLine(gridColor, Offset(leftPad, y), Offset(leftPad + chartW, y), strokeWidth = 1.5f)
            val lr = tm.measure("%.2f".format(v), labelStyle)
            drawText(lr, topLeft = Offset((leftPad - 5f - lr.size.width).coerceAtLeast(0f), y - lr.size.height / 2f))
        }
        // 1.00 baseline (the "average" line), dashed + labelled
        if (1.0f in minV..maxV) {
            val y = py(1.0f)
            drawLine(baseColor, Offset(leftPad, y), Offset(leftPad + chartW, y), strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            val tag = tm.measure("avg", TextStyle(fontSize = 8.sp, color = baseColor))
            drawText(tag, topLeft = Offset(leftPad + chartW - tag.size.width, y - tag.size.height - 1f))
        }
        // Filled area under the line
        val area = Path().apply {
            moveTo(px(0), py(values[0]))
            for (i in 1 until n) lineTo(px(i), py(values[i]))
            lineTo(px(n - 1), topPad + chartH)
            lineTo(px(0), topPad + chartH)
            close()
        }
        drawPath(area, fillTop)
        // Line
        for (i in 0 until n - 1) {
            drawLine(lineColor, Offset(px(i), py(values[i])), Offset(px(i + 1), py(values[i + 1])),
                strokeWidth = 5f, cap = StrokeCap.Round)
        }
        // Points (highlight best & worst)
        for (i in 0 until n) {
            val c = when (i) { maxIdx -> pointGood; minIdx -> pointBad; else -> lineColor }
            drawCircle(Color.White, radius = 7f, center = Offset(px(i), py(values[i])))
            drawCircle(c, radius = 5f, center = Offset(px(i), py(values[i])))
        }
        // Value labels on best (above) and worst (below)
        val bestL = tm.measure("%.2f".format(hi), TextStyle(fontSize = 9.sp, color = pointGood, fontWeight = FontWeight.Bold))
        drawText(bestL, topLeft = Offset(
            (px(maxIdx) - bestL.size.width / 2f).coerceIn(leftPad, (leftPad + chartW - bestL.size.width).coerceAtLeast(leftPad)),
            (py(hi) - bestL.size.height - 8f).coerceAtLeast(0f)))
        if (minIdx != maxIdx) {
            val worstL = tm.measure("%.2f".format(lo), TextStyle(fontSize = 9.sp, color = pointBad, fontWeight = FontWeight.Bold))
            drawText(worstL, topLeft = Offset(
                (px(minIdx) - worstL.size.width / 2f).coerceIn(leftPad, (leftPad + chartW - worstL.size.width).coerceAtLeast(leftPad)),
                (py(lo) + 8f).coerceAtMost((size.height - worstL.size.height).coerceAtLeast(0f))))
        }
        // X labels: round numbers (all if few, else first/mid/last)
        val xs = if (n <= 12) (0 until n).toList() else listOf(0, (n - 1) / 2, n - 1)
        xs.forEach { i ->
            val xl = tm.measure("${i + 1}", labelStyle)
            drawText(xl, topLeft = Offset(
                (px(i) - xl.size.width / 2f).coerceIn(0f, (size.width - xl.size.width).coerceAtLeast(0f)),
                size.height - xl.size.height))
        }
    }
}

/** Swipeable score breakdown: bar view (page 0) ↔ donut/pie view (page 1). */
@Composable
fun SwipeableBreakdown(dist: ScoreDistribution) {
    val pager = rememberPagerState(pageCount = { 2 })
    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(160.dp),
            verticalAlignment = Alignment.CenterVertically) { page ->
            when (page) {
                0 -> DistributionRow(dist)
                else -> DistributionPie(dist)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(2) { i ->
                val active = pager.currentPage == i
                Box(Modifier.padding(horizontal = 3.dp).size(if (active) 8.dp else 6.dp).clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)))
            }
        }
    }
}

@Composable
fun DistributionPie(dist: ScoreDistribution) {
    val segs = listOf(
        Triple(S.eagle, dist.eagles, ScoreEagle),
        Triple(S.birdie, dist.birdies, ScoreBirdie),
        Triple(S.parName, dist.pars, ScorePar),
        Triple(S.bogey, dist.bogeys, ScoreBogey),
        Triple(S.dblBogey, dist.doubles, ScoreDoublePlus)
    )
    val total = dist.total.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 26f
                val d = minOf(size.width, size.height) - stroke
                val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                val arc = Size(d, d)
                var start = -90f
                segs.forEach { (_, count, color) ->
                    if (count > 0) {
                        val sweep = 360f * (count / total.toFloat())
                        drawArc(color, start, sweep - 1.5f, useCenter = false,
                            topLeft = tl, size = arc, style = Stroke(width = stroke, cap = StrokeCap.Butt))
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(S.holes, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            segs.forEach { (label, count, color) ->
                if (count > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$count", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(" · ${Math.round(count * 100f / total)}%", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun DistributionRow(dist: ScoreDistribution) {
    val segs = listOf(
        Triple(S.eagle, dist.eagles, ScoreEagle),
        Triple(S.birdie, dist.birdies, ScoreBirdie),
        Triple(S.parName, dist.pars, ScorePar),
        Triple(S.bogey, dist.bogeys, ScoreBogey),
        Triple(S.dblBogey, dist.doubles, ScoreDoublePlus)
    )
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(9.dp))) {
            segs.forEach { (_, count, color) ->
                if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(color))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            segs.forEach { (label, count, color) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", fontWeight = FontWeight.Bold, color = color,
                        style = MaterialTheme.typography.titleMedium)
                    Text(label, fontSize = 9.sp, lineHeight = 11.sp, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
