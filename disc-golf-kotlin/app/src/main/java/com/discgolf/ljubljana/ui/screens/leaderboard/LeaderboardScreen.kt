package com.discgolf.ljubljana.ui.screens.leaderboard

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
import com.discgolf.ljubljana.ui.LocalAtTabRoot
import com.discgolf.ljubljana.ui.charts.*
import com.discgolf.ljubljana.ui.components.*
import com.discgolf.ljubljana.ui.screens.course.*
import com.discgolf.ljubljana.ui.screens.history.*
import com.discgolf.ljubljana.ui.screens.home.*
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
fun BeltsCard(belts: List<Belt>) {
    if (belts.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Belt, S.titleBelts, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            belts.take(6).forEach { b ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(b.holder, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(S.vsName(b.opponent), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    if (b.defenses >= 2) IconLabel(AppIcons.Flame, S.defensesText(b.defenses),
                        style = LocalTextStyle.current.copy(fontSize = 11.sp),
                        color = ScoreDoublePlus, fontWeight = FontWeight.Bold, iconSize = 13.dp, gap = 2.dp)
                }
            }
        }
    }
}

@Composable
fun BeerLedgerCard(ledger: List<BeerDebt>) {
    if (ledger.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Beer, S.beerLedger, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            ledger.take(8).forEach { d ->
                Text(S.owesBeers(d.debtor, d.creditor, d.beers), style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

@Composable
fun OracleCard(standings: List<OracleStanding>) {
    if (standings.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Prediction, S.oracleTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            standings.take(6).forEach { o ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(o.name, Modifier.weight(1f), maxLines = 1)
                    Text("${o.correct}/${o.calls}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(Fmt.percent(o.pct), fontWeight = FontWeight.Bold, color = ratingColor(0.9f + o.pct * 0.3f))
                }
            }
        }
    }
}

@Composable
fun MvpTallyCard(tally: List<MvpCount>) {
    if (tally.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            IconLabel(AppIcons.Star, S.seasonMvp, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            tally.take(6).forEachIndexed { i, m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (i == 0) { Icon(AppIcons.Crown, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                    Text(m.name, Modifier.weight(1f), fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    Text(S.votes(m.votes), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var range by remember { mutableStateOf(SeasonRange.ALL) }
    var metric by remember { mutableStateOf(LeaderboardMetric.AVG_DGR) }
    val entries = remember(state.gameHistory, range) { vm.getLeaderboard(range) }
    val sorted = remember(entries, metric) {
        when (metric) {
            LeaderboardMetric.AVG_DGR -> entries.sortedByDescending { it.avgDgr }
            LeaderboardMetric.POINTS -> entries.sortedByDescending { it.points }
            LeaderboardMetric.WINS -> entries.sortedWith(compareByDescending<LeaderboardEntry> { it.wins }.thenByDescending { it.avgDgr })
        }
    }
    val belts = remember(state.gameHistory, state.savedPlayers) { vm.getBelts() }
    val ledger = remember(state.gameHistory, state.savedPlayers) { vm.getBeerLedger() }
    val oracle = remember(state.gameHistory) { vm.getOracleStandings() }
    val mvp = remember(state.gameHistory) { vm.getMvpTally() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(S.leaderboard) },
            // A tab's first screen has no back arrow: the bottom bar is the way out.
            navigationIcon = { if (!LocalAtTabRoot.current) IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(SeasonRange.THIS_YEAR to S.thisYear, SeasonRange.LAST_90 to S.last90, SeasonRange.ALL to S.allTime).forEach { (r, label) ->
                    FilterChip(selected = range == r, onClick = { range = r }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(LeaderboardMetric.AVG_DGR to S.avgDgr, LeaderboardMetric.POINTS to S.points, LeaderboardMetric.WINS to S.wins).forEach { (m, label) ->
                    FilterChip(selected = metric == m, onClick = { metric = m }, label = { Text(label) })
                }
            }
            if (state.gameHistory.any { it.challengerMode == null && it.halfRound == null }) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = { vm.openWrapped() }, Modifier.fillMaxWidth()) {
                    Icon(AppIcons.Sparkle, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(S.seasonRecap)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (sorted.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(AppIcons.Trophy, null, Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))
                Text(S.noStatsYet, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            itemsIndexed(sorted) { i, e ->
                Card(onClick = { vm.selectPlayer(e.name) }, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (i == 0) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        leadingContent = {
                            if (i < 3) PlaceMedal(i + 1, size = 32.dp)
                            else CircleIcon(MaterialTheme.colorScheme.surfaceVariant, 32) {
                                Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        headlineContent = { Text(e.name, fontWeight = FontWeight.Bold) },
                        supportingContent = {
                            Text("${S.rounds(e.rounds)} · ${S.wins(e.wins)} · ${S.best} ${formatRelPar(e.bestRelPar)}",
                                style = MaterialTheme.typography.bodySmall)
                        },
                        trailingContent = {
                            when (metric) {
                                LeaderboardMetric.AVG_DGR -> RatingBadge(e.avgDgr)
                                LeaderboardMetric.POINTS -> Text("${e.points}", style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                LeaderboardMetric.WINS -> Text("${e.wins}", style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }
            if (belts.isNotEmpty()) item { BeltsCard(belts) }
            if (ledger.isNotEmpty()) item { BeerLedgerCard(ledger) }
            if (oracle.isNotEmpty()) item { OracleCard(oracle) }
            if (mvp.isNotEmpty()) item { MvpTallyCard(mvp) }
        }
    }
}
