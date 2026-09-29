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
fun SelectCourseScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    // A course tapped while an unfinished round is saved: asks resume-or-discard first, so a
    // new round never silently throws the old one away.
    var startingOver by remember { mutableStateOf<CourseData?>(null) }
    val unfinished = state.resumable
    startingOver?.let { course ->
        if (unfinished != null) {
            DestructiveConfirmDialog(
                title = S.unfinishedTitle,
                body = S.unfinishedBody(unfinished.activeCourse.name, unfinished.currentHole, unfinished.playingHoles.size),
                confirmLabel = S.discardAndStart,
                onConfirm = { startingOver = null; vm.discardResumable(); vm.selectCourse(course) },
                onDismiss = { startingOver = null },
                safeLabel = S.resumeInstead,
                onSafe = { startingOver = null; vm.resumeGame() },
            )
        }
    }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.chooseCourse) },
            // A tab's first screen has no back arrow: the bottom bar is the way out.
            navigationIcon = { if (!LocalAtTabRoot.current) IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.courses.isEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(AppIcons.Course, null, Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(8.dp))
                        Text(S.noCourses, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(onClick = { vm.navigateTo(Screen.SETTINGS) }) { Text(S.goToSettings) }
                    }
                }
            } else {
                state.courses.forEach { course ->
                    val gc = state.gameHistory.count { it.courseId == course.id }
                    ElevatedCard(
                        onClick = { if (unfinished != null) startingOver = course else vm.selectCourse(course) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text(course.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionChip(onClick = {}, label = { Text(S.holes(course.totalHoles)) })
                                SuggestionChip(onClick = {}, label = { Text("${S.par} ${course.totalPar}") })
                                if (gc > 0) SuggestionChip(onClick = {}, label = { Text(S.games(gc)) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameModeScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val mid = course.totalHoles / 2
    val canSplit = course.totalHoles >= 4

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(
            title = { Text(S.gameMode) },
            navigationIcon = { IconButton(onClick = { vm.back() }) {
                Icon(AppIcons.Back, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        LazyColumn(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Text(course.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SuggestionChip(onClick = {}, label = { Text(S.holes(course.totalHoles)) })
                    SuggestionChip(onClick = {}, label = { Text("${S.par} ${course.totalPar}") })
                }
            }

            // ── Normal Mode ──
            item {
                Spacer(Modifier.height(4.dp))
                IconLabel(AppIcons.Target, S.normalGame, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            // Full round
            item {
                ElevatedCard(
                    onClick = { vm.chooseNormalMode(null) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    ListItem(
                        headlineContent = { Text(S.fullRound, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer) },
                        supportingContent = { Text("${S.holes(course.totalHoles)} · ${S.par} ${course.totalPar}",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)) },
                        leadingContent = { Icon(AppIcons.Hole, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) },
                        trailingContent = { Icon(AppIcons.Forward, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            if (canSplit) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val firstPar = course.holes.take(mid).sumOf { it.par }
                        ElevatedCard(
                            onClick = { vm.chooseNormalMode("first") },
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Icon(AppIcons.FirstHalf, null, Modifier.size(28.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(S.firstHalf, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(S.holesRange(1, mid), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${S.par} $firstPar", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        val secondPar = course.holes.drop(mid).sumOf { it.par }
                        ElevatedCard(
                            onClick = { vm.chooseNormalMode("second") },
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Icon(AppIcons.SecondHalf, null, Modifier.size(28.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(S.secondHalf, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(S.holesRange(mid + 1, course.totalHoles), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${S.par} $secondPar", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // ── Challenger Mode ──
            item {
                Spacer(Modifier.height(8.dp))
                IconLabel(AppIcons.Dice, S.challengerGame, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            // Random roll button
            item {
                ElevatedCard(
                    onClick = { vm.chooseChallengerMode() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    ListItem(
                        headlineContent = { Text(S.challengerGame, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer) },
                        supportingContent = { Text(S.challengerGameDesc,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f)) },
                        leadingContent = { Icon(AppIcons.Dice, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer) },
                        trailingContent = { Icon(AppIcons.Forward, null, tint = MaterialTheme.colorScheme.onTertiaryContainer) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            // Expandable modes list
            item {
                Spacer(Modifier.height(2.dp))
                Text("${ChallengerMode.CHALLENGER_POOL.size} modes:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            items(ChallengerMode.CHALLENGER_POOL) { mode ->
                ChallengerModeCard(mode)
            }
        }
    }
}

@Composable
fun ChallengerModeCard(mode: ChallengerMode) {
    var expanded by remember { mutableStateOf(false) }
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { expanded = !expanded }
    ) {
        Column {
            ListItem(
                headlineContent = {
                    Text(
                        "${S.challengerEmoji(mode.id)}  ${S.challengerName(mode.id)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                trailingContent = {
                    Icon(
                        if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            if (expanded) {
                Text(
                    S.challengerDesc(mode.id),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    var nameInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val stats = remember(state.gameHistory) { vm.getPlayerStats() }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(course.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                val ph = state.playingHoles
                SuggestionChip(onClick = {}, label = { Text(S.holes(ph.size)) })
                SuggestionChip(onClick = {}, label = { Text("${S.par} ${ph.sumOf { it.par }}") })
                val halfLabel = when (state.halfRound) {
                    "first" -> S.firstHalf; "second" -> S.secondHalf; else -> null
                }
                if (halfLabel != null) SuggestionChip(onClick = {}, label = { Text(halfLabel) })
                if (state.halfRound == "reverse") SuggestionChip(onClick = {},
                    label = { Icon(AppIcons.Reverse, S.challengerName("reverse_nine"), Modifier.size(18.dp)) })
            }
            // Show challenger mode banner
            val mode = state.challengerMode
            if (mode != null) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (mode == ChallengerMode.NORMAL) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(S.challengerEmoji(mode.id), fontSize = 28.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.challengerName(mode.id), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(S.challengerDesc(mode.id), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = nameInput, onValueChange = { if (it.length <= 20) nameInput = it },
                    placeholder = { Text(S.playerName) }, modifier = Modifier.weight(1f), singleLine = true,
                    shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { vm.addPlayer(nameInput); nameInput = ""; focusManager.clearFocus() }))
                FloatingActionButton(onClick = { vm.addPlayer(nameInput); nameInput = "" },
                    containerColor = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp)) {
                    Icon(AppIcons.Add, S.add)
                }
            }
            val available = state.savedPlayers.filter { it !in state.players }
            if (available.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(S.quickAdd, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    available.forEach { p ->
                        SuggestionChip(onClick = { vm.addPlayer(p) }, label = { Text(p) },
                            icon = { Icon(AppIcons.Add, null, Modifier.size(16.dp)) })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (state.players.isEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(AppIcons.Crew, null, Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(8.dp))
                        Text(S.addAtLeast2, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                state.players.forEachIndexed { i, player ->
                    val pStat = stats.find { it.name == player }
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                        ListItem(
                            headlineContent = { Text(player, fontWeight = FontWeight.Medium) },
                            supportingContent = if (pStat != null) { {
                                val formStr = if (pStat.latestForm != null) " · ${S.form}: ${formatForm(pStat.latestForm)}" else ""
                                Text("${S.avg}: ${formatRelPar(pStat.avgRelPar.toInt())} · ${S.games(pStat.games)}$formStr")
                            } } else null,
                            leadingContent = {
                                CircleIcon(MaterialTheme.colorScheme.primary, 36) {
                                    Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            },
                            trailingContent = { IconButton(onClick = { vm.removePlayer(player) }) {
                                Icon(AppIcons.Close, S.remove, tint = MaterialTheme.colorScheme.error) } },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            val isPairs = state.challengerMode?.isPairs == true
            if (isPairs && state.players.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    Icon(AppIcons.Pairs, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(S.pairsHint, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Button(onClick = { vm.randomizeOrder() }, modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = state.players.size >= (if (isPairs) 2 else 1)) {
                Icon(AppIcons.Shuffle, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Text(if (isPairs) S.makePairs else S.randomizeOrder, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
