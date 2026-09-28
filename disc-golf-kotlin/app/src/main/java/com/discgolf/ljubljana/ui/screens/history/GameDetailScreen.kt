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
fun GameDetailScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val game = state.selectedGame ?: return
    val lang = state.lang
    var editMode by remember(game.id) { mutableStateOf(false) }
    // Holes exactly as played (snapshot- and half-round-aware), matching editRoundScore.
    val playedHoles = vm.holesForGame(game)

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = {
            Column {
                Text(game.date, style = MaterialTheme.typography.titleMedium)
                Text(game.courseName, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HISTORY) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            actions = {
                if (playedHoles != null) {
                    IconButton(onClick = { editMode = !editMode }) {
                        Icon(if (editMode) Icons.Filled.Done else Icons.Filled.Edit,
                            if (editMode) S.doneEditing else S.editScores)
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            val sorted = game.players.sortedBy { it.total }
            val emojis = listOf("🥇", "🥈", "🥉")
            sorted.forEachIndexed { i, p ->
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (i == 0) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(p.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${p.total} ${S.throws}"); RelParChip(p.relPar)
                            }
                        },
                        leadingContent = {
                            if (i < 3) Text(emojis[i], fontSize = 22.sp)
                            else Text("  ${i + 1}.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingContent = { RatingBadge(p.rating.overall) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }
            if (!editMode) {
                val awards = remember(game) { vm.getMatchAwardsFor(game) }
                if (awards.values.any { it.isNotEmpty() }) {
                    Spacer(Modifier.height(12.dp))
                    MatchAwardsSection(awards, sorted.map { it.name })
                }
            }
            Spacer(Modifier.height(12.dp))
            if (editMode && playedHoles != null) EditableScorecard(game, playedHoles, vm)
            // Read-only view uses the holes exactly as played too (half/reverse rounds, later
            // course edits) — not today's course definition.
            else if (playedHoles != null)
                ScorecardTable(sorted.map { it.name to it.scores }, CourseData(name = game.courseName, holes = playedHoles))
        }
    }
}
