package com.discgolf.ljubljana.ui.components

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

@Composable
fun ScorePickerDialog(par: Int, current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var value by remember { mutableStateOf(current.coerceAtLeast(1)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(S.selectScore) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FilledIconButton(onClick = { value = (value - 1).coerceAtLeast(1) }) { Icon(Icons.Filled.Remove, null) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$value", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(formatRelPar(value - par), fontSize = 12.sp, color = relParColor(value - par), fontWeight = FontWeight.Bold)
                    }
                    FilledIconButton(onClick = { value += 1 }) { Icon(Icons.Filled.Add, null) }
                }
                (1..9).chunked(5).forEach { rowNums ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowNums.forEach { n ->
                            val sel = n == value
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) MaterialTheme.colorScheme.primary
                                    else if (n == par) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(46.dp).clickable { value = n }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$n", fontWeight = FontWeight.Bold,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(value) }) { Text(S.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(S.cancel) } }
    )
}

@Composable
fun ScorecardTable(playerScores: List<Pair<String, List<Int>>>, course: CourseData) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
            Text(S.scorecard, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
            val minW = (32 + 28 + playerScores.size * 48).dp
            Row(Modifier.widthIn(min = minW).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(vertical = 8.dp)) {
                Text("H", Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("P", Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                playerScores.forEach { (name, _) ->
                    Text(name.take(5), Modifier.width(48.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            for (h in 0 until course.totalHoles) {
                Row(Modifier.widthIn(min = minW).background(
                    if (h % 2 == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f) else Color.Transparent
                ).padding(vertical = 6.dp)) {
                    Text("${course.holes[h].number}", Modifier.width(32.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${course.holes[h].par}", Modifier.width(28.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    playerScores.forEach { (_, scores) ->
                        val s = scores.getOrNull(h)
                        val diff = if (s != null) s - course.holes[h].par else 0
                        Text("${s ?: "–"}", Modifier.width(48.dp), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (s != null) relParColor(diff) else MaterialTheme.colorScheme.outline,
                            fontWeight = if (diff != 0 && s != null) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            Divider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.widthIn(min = minW).padding(vertical = 6.dp)) {
                Text("TOT", Modifier.width(32.dp), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("${course.totalPar}", Modifier.width(28.dp), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                playerScores.forEach { (_, scores) ->
                    val total = scores.sum(); val rel = total - course.totalPar
                    Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$total", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(formatRelPar(rel), fontSize = 10.sp, color = relParColor(rel), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** A tap-to-edit scorecard for a finished round (used in Game Detail edit mode). */
@Composable
fun EditableScorecard(game: GameRecord, holes: List<HoleData>, vm: GameViewModel) {
    val players = game.players.sortedBy { it.total }
    var editing by remember { mutableStateOf<Pair<String, Int>?>(null) } // player name, hole index
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
            Text(S.tapToEdit, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 8.dp))
            val minW = (32 + 28 + players.size * 48).dp
            Row(Modifier.widthIn(min = minW).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(vertical = 8.dp)) {
                Text("H", Modifier.width(32.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("P", Modifier.width(28.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                players.forEach { p ->
                    Text(p.name.take(5), Modifier.width(48.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            for (h in holes.indices) {
                Row(Modifier.widthIn(min = minW).background(
                    if (h % 2 == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f) else Color.Transparent
                ).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${holes[h].number}", Modifier.width(32.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${holes[h].par}", Modifier.width(28.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    players.forEach { p ->
                        val s = p.scores.getOrNull(h)
                        val diff = if (s != null) s - holes[h].par else 0
                        Box(Modifier.width(48.dp).height(34.dp).clip(RoundedCornerShape(6.dp))
                            .then(if (s != null) Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .clickable { editing = p.name to h } else Modifier),
                            contentAlignment = Alignment.Center) {
                            Text("${s ?: "–"}", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                                color = if (s != null) relParColor(diff) else MaterialTheme.colorScheme.outline,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    editing?.let { (pname, hidx) ->
        val cur = game.players.find { it.name == pname }?.scores?.getOrNull(hidx) ?: holes[hidx].par
        ScorePickerDialog(
            par = holes[hidx].par, current = cur,
            onPick = { vm.editRoundScore(game.id, pname, hidx, it); editing = null },
            onDismiss = { editing = null }
        )
    }
}
