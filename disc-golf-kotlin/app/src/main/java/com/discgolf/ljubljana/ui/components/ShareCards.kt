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
fun ShareCard(courseName: String, date: String, mode: ChallengerMode?,
              rows: List<Triple<String, Int, Int>>, awards: Map<String, List<MatchAwardDef>>) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            // Header band
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.Disc, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(courseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(date, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    }
                    if (mode != null && mode != ChallengerMode.NORMAL) Text(S.challengerEmoji(mode.id), fontSize = 24.sp)
                }
            }
            Column(Modifier.padding(16.dp)) {
                rows.forEachIndexed { i, (name, total, rel) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(30.dp)) {
                            if (i < 3) PlaceMedal(i + 1, size = 22.dp)
                            else Text("${i + 1}.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(name, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Medium)
                            val emojiLine = awards[name].orEmpty().joinToString(" ") { it.emoji }
                            if (emojiLine.isNotBlank()) Text(emojiLine, fontSize = 12.sp)
                        }
                        Text("$total", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        RelParChip(rel)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("${S.discGolf} · DGR", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }
        }
    }
}

/** A polished, shareable per-player season card (captured to PNG). */
@Composable
fun SeasonStatCard(name: String, detail: PlayerDetail, nemesis: String?, victim: String?) {
    val s = detail.stats
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.Disc, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer); Spacer(Modifier.width(10.dp))
                    Column {
                        Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("${S.seasonRecap} · ${S.rounds(s.games)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    StatItem(S.avgDgr, Fmt.dgr(s.avgRating), Modifier.weight(1f), valueColor = ratingColor(s.avgRating))
                    StatItem(S.bestDgr, Fmt.dgr(s.bestRating), Modifier.weight(1f), valueColor = ratingColor(s.bestRating))
                    StatItem(S.best, formatRelPar(s.bestRelPar), Modifier.weight(1f), valueColor = relParColor(s.bestRelPar))
                }
                if (nemesis != null || victim != null) {
                    Spacer(Modifier.height(12.dp))
                    if (nemesis != null) IconLabel(AppIcons.Nemesis, "${S.nemesis}: $nemesis", style = MaterialTheme.typography.bodyMedium)
                    if (victim != null) IconLabel(AppIcons.Victim, "${S.favouriteVictim}: $victim", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
