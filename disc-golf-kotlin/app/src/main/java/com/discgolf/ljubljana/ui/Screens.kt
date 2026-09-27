package com.discgolf.ljubljana.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Picture
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.io.FileOutputStream
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.random.Random
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discgolf.ljubljana.data.*
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.SyncResult
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ─── RATING COMPONENTS ───────────────────────────────────────────────────────

@Composable
fun RatingBadge(rating: Float, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ratingColor(rating).copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Text("%.2f".format(rating), Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontWeight = FontWeight.Bold, color = ratingColor(rating), fontSize = 14.sp)
    }
}

@Composable
fun FormBadge(form: Float, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = formColor(form).copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Text(formatForm(form), Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontWeight = FontWeight.Bold, color = formColor(form), fontSize = 14.sp)
    }
}

@Composable
fun RatingBreakdownCard(rating: PlayerRating) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DGR", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("%.2f".format(rating.overall), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = ratingColor(rating.overall))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                RatingSubItem(S.efficiency, rating.efficiency, S.effDesc, Modifier.weight(1f))
                RatingSubItem(S.clutch, rating.clutch, S.clutchDesc, Modifier.weight(1f))
                RatingSubItem(S.consistency, rating.consistency, S.consDesc, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text(S.ratingExplain, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun RatingSubItem(label: String, value: Float, desc: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
        Text("%.2f".format(value), style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, color = ratingColor(value))
        Text(desc, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            fontSize = 9.sp, lineHeight = 11.sp)
    }
}

fun difficultyStars(diff: Int): String = "★".repeat(diff) + "☆".repeat(5 - diff)

// Helper to create a circle icon holder
@Composable
fun CircleIcon(
    bgColor: Color,
    size: Int = 40,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier.size(size.dp)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
fun RelParChip(rel: Int) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = relParColor(rel).copy(alpha = 0.15f)
    ) {
        Text(
            formatRelPar(rel),
            Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = relParColor(rel)
        )
    }
}

// ─── HOME ────────────────────────────────────────────────────────────────────

@Composable
fun HomeScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    // Reading state.lang ensures recomposition on language change
    val lang = state.lang
    val onThisDay = remember(state.gameHistory) { vm.getOnThisDay() }

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.dataProblem) {
            val files = remember(state.dataProblem) { vm.quarantinedFiles() }
            DataProblemCard(files) { vm.acknowledgeDataProblem() }
        }
        // ── Crash-safe resume: offer to continue an interrupted round ──
        state.resumable?.let { rg ->
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(Modifier.padding(16.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("⏸️", fontSize = 22.sp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.resumeRound, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("${rg.activeCourse.name} · ${S.resumeAt(rg.currentHole, rg.playingHoles.size)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.resumeGame() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(S.resumeAction)
                        }
                        TextButton(onClick = { vm.discardResumable() }) { Text(S.discardAction) }
                    }
                }
            }
        }
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🥏", fontSize = 48.sp)
                Spacer(Modifier.height(8.dp))
                Text(S.discGolf, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${state.courses.size} ${S.courses} · ${state.savedPlayers.size} ${S.players}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
            }
        }

        HomeDashboard(vm)

        onThisDay?.let { g -> OnThisDayCard(g) { vm.selectGame(g) } }

        Button(onClick = { vm.navigateTo(Screen.SELECT_COURSE) }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(Icons.Filled.Add, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.newGame, style = MaterialTheme.typography.labelLarge)
        }
        FilledTonalButton(onClick = { vm.navigateTo(Screen.HISTORY) }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(Icons.Outlined.BarChart, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.gameHistory, style = MaterialTheme.typography.labelLarge)
            if (state.gameHistory.isNotEmpty()) {
                Spacer(Modifier.width(8.dp)); Badge { Text("${state.gameHistory.size}") }
            }
        }
        FilledTonalButton(onClick = { vm.openLeaderboard() }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(Icons.Outlined.EmojiEvents, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.leaderboard, style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(onClick = { vm.navigateTo(Screen.SETTINGS) }, Modifier.fillMaxWidth().height(56.dp)) {
            Icon(Icons.Outlined.Settings, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(S.settings, style = MaterialTheme.typography.labelLarge)
        }
    }
}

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

/** Home "season pulse": season leader plus the primary player's form, streaks & next milestone. */
@Composable
fun HomeDashboard(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val d = remember(state.gameHistory, state.primaryPlayer, state.savedPlayers) { vm.getDashboard() }
    if (d.totalRounds == 0) return
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    AnimatedVisibility(visible = show, enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 6 }) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(S.dashSeason.uppercase(), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                Spacer(Modifier.height(10.dp))
                d.seasonLeader?.let { l ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("👑", fontSize = 22.sp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.dashLeader, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(l.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("%.2f".format(l.avgDgr), fontWeight = FontWeight.Bold, color = ratingColor(l.avgDgr))
                            Text("${l.points} ${S.points} · ${l.wins} ${S.wins}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (d.primary == null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { vm.navigateTo(Screen.SETTINGS) }) {
                        Icon(Icons.Outlined.Person, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text(S.dashPickPlayer)
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(MaterialTheme.colorScheme.tertiaryContainer, 36) {
                            Text(d.primary.take(1).uppercase(), fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.primary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (d.primaryForm != null) FormBadge(d.primaryForm)
                                if (d.winStreak >= 2) Text("🔥 ${d.winStreak}",
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                if (d.playStreakWeeks >= 2) Text("📅 ${d.playStreakWeeks}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (d.primaryTrend.size >= 2) MiniSparkline(d.primaryTrend, Modifier.width(64.dp).height(32.dp))
                    }
                    d.nextMilestone?.let { m ->
                        Spacer(Modifier.height(14.dp))
                        Text(S.dashNextMilestone, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.def.emoji, fontSize = 20.sp); Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.def.name, style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                @Suppress("DEPRECATION")
                                LinearProgressIndicator(progress = m.fraction,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${m.current}/${m.def.target}", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    vm.getGoalProgress(d.primary)?.let { gp ->
                        Spacer(Modifier.height(14.dp))
                        Text("🎯 ${S.seasonGoal}", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            @Suppress("DEPRECATION")
                            LinearProgressIndicator(progress = gp.fraction,
                                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = if (gp.done) ScoreBirdie else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text("${gp.current}/${gp.target}", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (gp.done) ScoreBirdie else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

/** Player-detail card to set / track a personal "rounds this season" goal. */
@Composable
fun GoalCard(vm: GameViewModel, player: String) {
    val progress = vm.getGoalProgress(player)
    var editing by remember { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🎯 ${S.seasonGoal}", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (progress != null) {
                    TextButton(onClick = { editing = true }) { Text(S.editGoal) }
                    TextButton(onClick = { vm.clearGoal(player) }) { Text(S.clearGoal) }
                }
            }
            if (progress == null) {
                Text(S.seasonGoalDesc, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(onClick = { editing = true }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(S.setGoal)
                }
            } else {
                Spacer(Modifier.height(10.dp))
                @Suppress("DEPRECATION")
                LinearProgressIndicator(progress = progress.fraction,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (progress.done) ScoreBirdie else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(if (progress.done) S.goalReached else S.goalProgress(progress.current, progress.target),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = if (progress.done) ScoreBirdie else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
    if (editing) {
        GoalSettingDialog(
            initial = progress?.target ?: 20,
            onConfirm = { vm.setGoal(player, it); editing = false },
            onDismiss = { editing = false }
        )
    }
}

@Composable
fun GoalSettingDialog(initial: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var target by remember { mutableStateOf(initial.coerceAtLeast(1)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(S.seasonGoal) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(S.goalRoundsTarget, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FilledIconButton(onClick = { target = (target - 1).coerceAtLeast(1) }) { Icon(Icons.Filled.Remove, null) }
                    Text("$target", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    FilledIconButton(onClick = { target += 1 }) { Icon(Icons.Filled.Add, null) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(target) }) { Text(S.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(S.cancel) } }
    )
}

// ─── SETTINGS ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val lang = state.lang
    val context = LocalContext.current
    var showImportConfirm by remember { mutableStateOf(false) }

    // Reminders opt-in: on Android 13+ we must hold POST_NOTIFICATIONS to actually notify.
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> vm.setRemindersEnabled(granted) }

    // Export: create a new JSON document and write the backup into it.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(vm.buildBackupJson().toByteArray())
                }
                Toast.makeText(context, S.exportDone, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, S.importFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Import: read a chosen file and restore. Broad MIME — some file managers
    // mis-tag .json, so we accept anything and validate the contents instead.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            } catch (e: Exception) { null }
            val ok = json != null && vm.restoreFromBackup(json)
            Toast.makeText(context, if (ok) S.importDone else S.importFailed, Toast.LENGTH_SHORT).show()
        }
    }

    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false },
            title = { Text(S.importConfirmTitle) },
            text = { Text(S.importConfirmBody) },
            confirmButton = {
                TextButton(onClick = {
                    showImportConfirm = false
                    importLauncher.launch(arrayOf("*/*"))
                }) { Text(S.importData) }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirm = false }) { Text(S.cancel) }
            }
        )
    }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = {
                Column {
                    Text(S.settings)
                    // Which build this phone runs — the first thing to ask when sync misbehaves.
                    Text(S.appVersionLine(vm.appVersionLabel()), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HOME) }) {
                Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))

        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Language toggle
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(S.language, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = lang == Lang.EN,
                            onClick = { vm.setLanguage(Lang.EN) },
                            label = { Text(S.english) },
                            leadingIcon = if (lang == Lang.EN) { { Text("🇬🇧", fontSize = 16.sp) } } else null
                        )
                        FilterChip(
                            selected = lang == Lang.SI,
                            onClick = { vm.setLanguage(Lang.SI) },
                            label = { Text(S.slovenian) },
                            leadingIcon = if (lang == Lang.SI) { { Text("🇸🇮", fontSize = 16.sp) } } else null
                        )
                    }
                }
            }

            // Theme
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(S.theme, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(S.themeDesc, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    val themeOptions = buildList {
                        add(ThemePref.SYSTEM to S.themeSystem)
                        add(ThemePref.LIGHT to S.themeLight)
                        add(ThemePref.DARK to S.themeDark)
                        add(ThemePref.HIGH_CONTRAST to S.themeSun)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(ThemePref.DYNAMIC to S.themeDynamic)
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        themeOptions.forEach { (pref, label) ->
                            FilterChip(
                                selected = state.themePref == pref,
                                onClick = { vm.setThemePref(pref) },
                                label = { Text(label) },
                                leadingIcon = if (state.themePref == pref) {
                                    { Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }

            // Manage Courses
            Card(onClick = { vm.navigateTo(Screen.MANAGE_COURSES) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                ListItem(
                    headlineContent = { Text(S.manageCourses, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("${state.courses.size} ${S.courses}") },
                    leadingContent = { CircleIcon(MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Outlined.Map, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) } },
                    trailingContent = { Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent))
            }

            // Handicaps (net scoring)
            ElevatedCard(Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(S.handicaps, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(S.handicapsDesc) },
                    leadingContent = {
                        CircleIcon(
                            if (state.handicapEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) { Text("⚖️", fontSize = 18.sp) }
                    },
                    trailingContent = {
                        Switch(checked = state.handicapEnabled, onCheckedChange = { vm.setHandicapEnabled(it) })
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            // Strobe Mode
            ElevatedCard(Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(S.strobeMode, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(S.strobeModeDesc) },
                    leadingContent = {
                        CircleIcon(
                            if (state.strobeMode) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text("⚡", fontSize = 20.sp)
                        }
                    },
                    trailingContent = {
                        var showStrobeWarning by remember { mutableStateOf(false) }
                        Switch(
                            checked = state.strobeMode,
                            onCheckedChange = { on ->
                                if (on && !vm.strobeWarned()) showStrobeWarning = true else vm.toggleStrobe()
                            }
                        )
                        if (showStrobeWarning) {
                            DestructiveConfirmDialog(
                                title = S.strobeWarningTitle, body = S.strobeWarningBody, confirmLabel = S.turnOn,
                                onConfirm = { showStrobeWarning = false; vm.acceptStrobeWarning() },
                                onDismiss = { showStrobeWarning = false }
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            // Reminders
            ElevatedCard(Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(S.reminders, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(S.remindersDesc) },
                    leadingContent = {
                        CircleIcon(
                            if (state.remindersEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) { Text("🔔", fontSize = 18.sp) }
                    },
                    trailingContent = {
                        Switch(
                            checked = state.remindersEnabled,
                            onCheckedChange = { want ->
                                when {
                                    !want -> vm.setRemindersEnabled(false)
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                        PackageManager.PERMISSION_GRANTED ->
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    else -> vm.setRemindersEnabled(true)
                                }
                            }
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            // Manage Players
            Card(onClick = { vm.navigateTo(Screen.MANAGE_PLAYERS) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                ListItem(
                    headlineContent = { Text(S.managePlayers, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("${state.savedPlayers.size} ${S.players}") },
                    leadingContent = { CircleIcon(MaterialTheme.colorScheme.tertiaryContainer) {
                        Icon(Icons.Outlined.Group, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer) } },
                    trailingContent = { Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent))
            }

            // Your player (personalises Home)
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleIcon(MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Outlined.Person, null, Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(S.primaryPlayer, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(S.primaryPlayerDesc, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    var open by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { open = true }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                            Text(state.primaryPlayer ?: S.noneLabel, maxLines = 1)
                            Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            DropdownMenuItem(text = { Text(S.noneLabel) },
                                onClick = { vm.setPrimaryPlayer(null); open = false })
                            state.savedPlayers.forEach { p ->
                                DropdownMenuItem(text = { Text(p) },
                                    onClick = { vm.setPrimaryPlayer(p); open = false })
                            }
                        }
                    }
                }
            }

            // Trash
            Card(onClick = { vm.navigateTo(Screen.TRASH) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                ListItem(
                    headlineContent = { Text(S.trash, fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        val c = state.trash.size
                        Text(if (c == 0) S.trashEmpty else "$c ${S.items}")
                    },
                    leadingContent = { CircleIcon(MaterialTheme.colorScheme.errorContainer) {
                        Icon(Icons.Outlined.Delete, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onErrorContainer) } },
                    trailingContent = {
                        if (state.trash.isNotEmpty()) Badge(containerColor = MaterialTheme.colorScheme.error) { Text("${state.trash.size}") }
                        else Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent))
            }

            // Backup & Restore
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(MaterialTheme.colorScheme.secondaryContainer) {
                            Icon(Icons.Outlined.Save, null, Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.backupRestore, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(S.backupDesc, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                exportLauncher.launch("disc-golf-backup-$stamp.json")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.IosShare, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(S.exportData)
                        }
                        OutlinedButton(
                            onClick = { showImportConfirm = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.SaveAlt, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(S.importData)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    // Share the backup via any app (email, Drive, messaging…)
                    TextButton(
                        onClick = {
                            try {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                val file = File(context.cacheDir, "disc-golf-backup-$stamp.json")
                                file.writeText(vm.buildBackupJson())
                                val uri = FileProvider.getUriForFile(
                                    context, "${context.packageName}.fileprovider", file
                                )
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(send, S.shareData))
                            } catch (e: Exception) {
                                Toast.makeText(context, S.importFailed, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(S.shareData)
                    }
                }
            }

            // Group Sync — share all data across the group's phones via the home server
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    var codeInput by remember { mutableStateOf("") }
                    var showManual by remember { mutableStateOf(false) }
                    var manualUrl by remember { mutableStateOf("") }
                    var manualGroup by remember { mutableStateOf("") }
                    var manualToken by remember { mutableStateOf("") }
                    val clipboard = LocalClipboardManager.current

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(MaterialTheme.colorScheme.secondaryContainer) {
                            Icon(Icons.Outlined.Sync, null, Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(S.groupSync, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(S.groupSyncDesc, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (state.syncing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    Spacer(Modifier.height(12.dp))

                    if (state.syncConfigured) {
                        val rel = remember(state.lastSyncedAt, state.syncing) { relativeSince(state.lastSyncedAt) }
                        Text("${S.syncConnected} · ${S.syncLastLine(rel)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    vm.syncNow { r ->
                                        val msg = when (r) {
                                            SyncResult.SUCCESS -> S.syncOk
                                            SyncResult.NOT_CONFIGURED -> S.syncNotConnected
                                            SyncResult.FAILED -> S.syncFailedMsg
                                            SyncResult.BUSY -> S.syncBusy
                                            SyncResult.OUTDATED -> S.syncOutdated
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = !state.syncing, modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Sync, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text(S.syncNowAction)
                            }
                            OutlinedButton(
                                onClick = {
                                    vm.groupCode()?.let {
                                        clipboard.setText(AnnotatedString(it))
                                        Toast.makeText(context, S.syncCodeCopied, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp)); Text(S.syncCopyCode)
                            }
                        }
                        TextButton(onClick = { vm.disconnectSync() }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.LinkOff, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp)); Text(S.syncDisconnect)
                        }
                    } else {
                        OutlinedTextField(
                            value = codeInput, onValueChange = { codeInput = it },
                            label = { Text(S.syncPasteHint) }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val accepted = vm.configureSync(codeInput.trim()) { r ->
                                    // Keep the pasted code until the connection actually works, so a
                                    // failed first try (Tailscale off) doesn't mean pasting it again.
                                    if (r == SyncResult.SUCCESS) codeInput = ""
                                    Toast.makeText(context, connectMessage(r), Toast.LENGTH_LONG).show()
                                }
                                if (!accepted) Toast.makeText(context, S.syncBadCode, Toast.LENGTH_SHORT).show()
                            },
                            enabled = codeInput.isNotBlank(), modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Link, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp)); Text(S.syncConnect)
                        }
                        TextButton(onClick = { showManual = !showManual }, modifier = Modifier.fillMaxWidth()) {
                            Text(S.syncManualSetup)
                        }
                        if (showManual) {
                            OutlinedTextField(value = manualUrl, onValueChange = { manualUrl = it },
                                label = { Text(S.syncServerUrl) }, singleLine = true,
                                placeholder = { Text("http://truenas.tailnet.ts.net:30090") },
                                modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = manualGroup, onValueChange = { manualGroup = it },
                                label = { Text(S.syncGroupId) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = manualToken, onValueChange = { manualToken = it },
                                label = { Text(S.syncToken) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val accepted = vm.configureSyncManual(manualUrl.trim(), manualGroup.trim(), manualToken.trim()) { r ->
                                        if (r == SyncResult.SUCCESS) showManual = false
                                        Toast.makeText(context, connectMessage(r), Toast.LENGTH_LONG).show()
                                    }
                                    if (!accepted) Toast.makeText(context, S.syncBadCode, Toast.LENGTH_SHORT).show()
                                },
                                enabled = manualUrl.isNotBlank() && manualGroup.isNotBlank() && manualToken.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(S.syncConnect) }
                        }
                    }
                }
            }
        }
    }
}

/** Human relative time for the "last synced" line. Not reactive; recomputed on each sync. */
private fun relativeSince(ms: Long): String {
    if (ms <= 0L) return S.syncNever
    val mins = (System.currentTimeMillis() - ms).coerceAtLeast(0L) / 60000
    return when {
        mins < 1 -> S.syncJustNow
        mins < 60 -> S.syncMinutesAgo(mins.toInt())
        mins < 1440 -> S.syncHoursAgo((mins / 60).toInt())
        else -> S.syncDaysAgo((mins / 1440).toInt())
    }
}

// ─── MANAGE COURSES ──────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageCoursesScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val lang = state.lang
    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.coursesTitle) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.SETTINGS) }) {
                Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
            items(state.courses, key = { it.id }) { course ->
                Card(onClick = { vm.editCourse(course) }, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(course.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("${course.totalHoles} ${S.holes} · ${S.par} ${course.totalPar}") },
                        leadingContent = { CircleIcon(MaterialTheme.colorScheme.primaryContainer) {
                            Text("${course.totalHoles}", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer) } },
                        trailingContent = {
                            if (course.id != "ljubljana-default") {
                                IconButton(onClick = { vm.deleteCourse(course.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Outlined.Delete, S.delete, Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) }
                            } else Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Button(onClick = { vm.startNewCourse() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Filled.Add, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(S.createNewCourse) }
            }
        }
    }
}

// ─── EDIT COURSE ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCourseScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.editingCourse ?: return
    val lang = state.lang

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(
            title = { Text(if (course.name.isBlank()) S.newCourse else course.name) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.MANAGE_COURSES) }) {
                Icon(Icons.Filled.ArrowBack, S.back) } },
            actions = { TextButton(onClick = { vm.saveCourse() }, enabled = course.name.isNotBlank()) {
                Text(S.save, fontWeight = FontWeight.Bold) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))

        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                OutlinedTextField(value = course.name, onValueChange = { vm.updateEditingCourseName(it) },
                    label = { Text(S.courseName) }, placeholder = { Text(S.courseNameHint) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
            }
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(S.numberOfHoles, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${S.currentlyHoles} ${course.totalHoles} ${S.holes} · ${S.par} ${course.totalPar}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledIconButton(onClick = { vm.updateEditingHoleCount(course.totalHoles - 1) },
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) { Icon(Icons.Filled.Remove, null) }
                        Text("${course.totalHoles}", Modifier.width(44.dp), textAlign = TextAlign.Center,
                            fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        FilledIconButton(onClick = { vm.updateEditingHoleCount(course.totalHoles + 1) },
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) { Icon(Icons.Filled.Add, null) }
                    }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(S.holesUpper, style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 2.sp)
            }
            itemsIndexed(course.holes) { i, hole ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleIcon(MaterialTheme.colorScheme.primary, 28) {
                                Text("${hole.number}", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${S.hole} ${hole.number}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(S.par, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledIconButton(
                                        onClick = { vm.updateEditingHole(i, par = (hole.par - 1).coerceAtLeast(1)) },
                                        modifier = Modifier.size(32.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) { Text("−", fontWeight = FontWeight.Bold) }
                                    Text("${hole.par}", Modifier.width(32.dp), textAlign = TextAlign.Center,
                                        fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    FilledIconButton(
                                        onClick = { vm.updateEditingHole(i, par = hole.par + 1) },
                                        modifier = Modifier.size(32.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) { Text("+", fontWeight = FontWeight.Bold) }
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(S.distanceM, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                var distText by remember(hole.distance) { mutableStateOf("${hole.distance}") }
                                OutlinedTextField(
                                    value = distText,
                                    onValueChange = { v ->
                                        distText = v.filter { it.isDigit() }.take(4)
                                        distText.toIntOrNull()?.let { vm.updateEditingHole(i, distance = it) }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                            Column(Modifier.weight(1.2f)) {
                                Text(S.difficulty, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row {
                                    (1..5).forEach { d ->
                                        Box(
                                            modifier = Modifier.size(28.dp).clip(CircleShape).background(
                                                if (d <= hole.difficulty) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ).clickable { vm.updateEditingHole(i, difficulty = d) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("$d", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                                color = if (d <= hole.difficulty) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (d < 5) Spacer(Modifier.width(2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.saveCourse() }, modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = course.name.isNotBlank()) {
                    Icon(Icons.Filled.Check, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(S.saveCourse)
                }
            }
        }
    }
}

// ─── MANAGE PLAYERS ──────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePlayersScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var nameInput by remember { mutableStateOf("") }
    var editingPlayer by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val stats = remember(state.gameHistory) { vm.getPlayerStats() }
    val lang = state.lang

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.playersTitle) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.SETTINGS) }) {
                Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = nameInput, onValueChange = { if (it.length <= 20) nameInput = it },
                    placeholder = { Text(S.newPlayerName) }, modifier = Modifier.weight(1f), singleLine = true,
                    shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { vm.addSavedPlayer(nameInput); nameInput = ""; focusManager.clearFocus() }))
                FloatingActionButton(onClick = { vm.addSavedPlayer(nameInput); nameInput = "" },
                    containerColor = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Add, S.add)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (state.savedPlayers.isEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.PersonAdd, null, Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(8.dp))
                        Text(S.noPlayersYet, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(state.savedPlayers) { player ->
                        val pStat = stats.find { it.name == player }
                        val isEditing = editingPlayer == player
                        Card(
                            onClick = { if (!isEditing && pStat != null) vm.selectPlayer(player) },
                            enabled = !isEditing && pStat != null,
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                            if (isEditing) {
                                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = editText, onValueChange = { editText = it },
                                        modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            vm.renameSavedPlayer(player, editText); editingPlayer = null; focusManager.clearFocus()
                                        }))
                                    IconButton(onClick = { vm.renameSavedPlayer(player, editText); editingPlayer = null }) {
                                        Icon(Icons.Filled.Check, S.save, tint = MaterialTheme.colorScheme.primary) }
                                    IconButton(onClick = { editingPlayer = null }) { Icon(Icons.Filled.Close, null) }
                                }
                            } else {
                                ListItem(
                                    headlineContent = { Text(player, fontWeight = FontWeight.Medium) },
                                    supportingContent = if (pStat != null) { {
                                        val formStr = if (pStat.latestForm != null) " · ${S.form}: ${formatForm(pStat.latestForm)}" else ""
                                        Text("${pStat.games} ${S.games} · ${S.avg}: ${formatRelPar(pStat.avgRelPar.toInt())} · DGR: ${"%.2f".format(pStat.avgRating)}$formStr")
                                    } } else null,
                                    leadingContent = {
                                        CircleIcon(MaterialTheme.colorScheme.tertiaryContainer, 36) {
                                            Text(player.take(1).uppercase(), fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                        }
                                    },
                                    trailingContent = {
                                        Row {
                                            IconButton(onClick = { editingPlayer = player; editText = player }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp)) }
                                            IconButton(onClick = { vm.removeSavedPlayer(player) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Outlined.Delete, S.delete, Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) }
                                        }
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── SELECT COURSE ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectCourseScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val lang = state.lang

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.chooseCourse) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.courses.isEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Map, null, Modifier.size(48.dp),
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
                    ElevatedCard(onClick = { vm.selectCourse(course) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Text(course.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionChip(onClick = {}, label = { Text("${course.totalHoles} ${S.holes}") })
                                SuggestionChip(onClick = {}, label = { Text("${S.par} ${course.totalPar}") })
                                if (gc > 0) SuggestionChip(onClick = {}, label = { Text("$gc ${S.games}") })
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── GAME MODE ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameModeScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val lang = state.lang
    val mid = course.totalHoles / 2
    val canSplit = course.totalHoles >= 4

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(
            title = { Text(S.gameMode) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.SELECT_COURSE) }) {
                Icon(Icons.Filled.ArrowBack, S.back) } },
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
                    SuggestionChip(onClick = {}, label = { Text("${course.totalHoles} ${S.holes}") })
                    SuggestionChip(onClick = {}, label = { Text("${S.par} ${course.totalPar}") })
                }
            }

            // ── Normal Mode ──
            item {
                Spacer(Modifier.height(4.dp))
                Text("🎯 ${S.normalGame}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                        supportingContent = { Text("${course.totalHoles} ${S.holes} · ${S.par} ${course.totalPar}",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)) },
                        leadingContent = { Text("⛳", fontSize = 28.sp) },
                        trailingContent = { Icon(Icons.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) },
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
                                Text("1️⃣", fontSize = 24.sp)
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
                                Text("2️⃣", fontSize = 24.sp)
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
                Text("🎲 ${S.challengerGame}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                        leadingContent = { Text("🎲", fontSize = 28.sp) },
                        trailingContent = { Icon(Icons.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onTertiaryContainer) },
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
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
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

// ─── SETUP ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    var nameInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val stats = remember(state.gameHistory) { vm.getPlayerStats() }
    val lang = state.lang

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(course.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.GAME_MODE) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                val ph = state.playingHoles
                SuggestionChip(onClick = {}, label = { Text("${ph.size} ${S.holes}") })
                SuggestionChip(onClick = {}, label = { Text("${S.par} ${ph.sumOf { it.par }}") })
                val halfLabel = when (state.halfRound) {
                    "first" -> S.firstHalf; "second" -> S.secondHalf; "reverse" -> "🔀"; else -> null
                }
                if (halfLabel != null) SuggestionChip(onClick = {}, label = { Text(halfLabel) })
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
                    Icon(Icons.Filled.Add, S.add)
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
                            icon = { Icon(Icons.Filled.Add, null, Modifier.size(16.dp)) })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (state.players.isEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(32.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Group, null, Modifier.size(48.dp),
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
                                Text("${S.avg}: ${formatRelPar(pStat.avgRelPar.toInt())} · ${pStat.games} ${S.games}$formStr")
                            } } else null,
                            leadingContent = {
                                CircleIcon(MaterialTheme.colorScheme.primary, 36) {
                                    Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            },
                            trailingContent = { IconButton(onClick = { vm.removePlayer(player) }) {
                                Icon(Icons.Outlined.Close, null, tint = MaterialTheme.colorScheme.error) } },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            val isPairs = state.challengerMode?.isPairs == true
            if (isPairs && state.players.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    Text("🤝", fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(S.pairsHint, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Button(onClick = { vm.randomizeOrder() }, modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = state.players.size >= (if (isPairs) 2 else 1)) {
                Icon(Icons.Filled.Shuffle, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Text(if (isPairs) S.makePairs else S.randomizeOrder, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ─── ORDER ───────────────────────────────────────────────────────────────────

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

// ─── SCORE PICKER (shared by Play entry & round editing) ──────────────────────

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

/** Collapsible live standings + projected finish shown on the Play screen. */
@Composable
fun LiveStandingsCard(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    var expanded by remember { mutableStateOf(false) }
    val ranks = vm.getRankings()
    if (ranks.isEmpty()) return
    val played = state.currentHole - 1
    val totalHoles = state.playingHoles.size
    val parSoFar = vm.parUpTo(played)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
                Text("📊 ${S.standings}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                val leader = ranks[0]; val lr = vm.totalScore(leader) - parSoFar
                Text("🥇 $leader ", style = MaterialTheme.typography.bodySmall)
                Text(formatRelPar(lr), style = MaterialTheme.typography.bodySmall, color = relParColor(lr), fontWeight = FontWeight.Bold)
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(20.dp))
            }
            if (expanded) {
                Spacer(Modifier.height(4.dp))
                ranks.forEachIndexed { i, p ->
                    val tot = vm.totalScore(p); val rel = tot - parSoFar
                    val projected = if (played > 0) Math.round(rel.toFloat() / played * totalHoles) else null
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", Modifier.width(22.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(p, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("$tot ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        RelParChip(rel)
                        if (projected != null) {
                            Spacer(Modifier.width(6.dp))
                            Text("→ ${formatRelPar(projected)}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (played > 0) {
                    Text("${S.projected} · $played/$totalHoles", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                // ── Par-buster ghost: leader's pace vs the course record ──
                if (state.challengerMode == null && state.halfRound == null && played > 0) {
                    val best = state.activeCourse?.let { vm.getCourseBestTotal(it.id) }
                    if (best != null) {
                        val ghostPace = Math.round(best.toFloat() / totalHoles * played)
                        val diff = vm.totalScore(ranks[0]) - ghostPace
                        Text("🎯 ${S.ghostRecord}: ${if (diff > 0) "+$diff" else if (diff < 0) "$diff" else "="}",
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            color = relParColor(diff), modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}

// ─── PLAY ────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val ph = state.playingHoles
    if (ph.isEmpty()) return
    val hole = ph[state.currentHole - 1]
    val cumulPar = vm.parUpTo(state.currentHole - 1)
    val lang = state.lang
    var pickerPlayer by remember { mutableStateOf<String?>(null) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var confirmBack by remember { mutableStateOf(false) }
    // Back used to undo the previous hole silently (and wipe this hole's entries). An edge
    // swipe with the phone in hand is too easy — always ask first.
    BackHandler(enabled = state.currentHole > 1) { confirmBack = true }
    val hasFreak = state.throwOrder.any { val v = state.holeScores[it] ?: hole.par; v == 1 || v >= hole.par + 5 }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = {
                val holeLabel = if (hole.number != state.currentHole) "${S.hole} ${hole.number} (${state.currentHole}/${ph.size})"
                    else S.holeOf(state.currentHole, ph.size)
                Text(holeLabel)
            },
            navigationIcon = {
                IconButton(onClick = {
                    if (state.currentHole > 1) confirmBack = true
                    else vm.navigateTo(Screen.ORDER)
                }) { Icon(Icons.Filled.ArrowBack, S.back) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                SuggestionChip(onClick = {}, label = { Text("${S.par} ${hole.par}") },
                    icon = { Icon(Icons.Outlined.Flag, null, Modifier.size(18.dp)) })
                SuggestionChip(onClick = {}, label = { Text("${hole.distance}m") },
                    icon = { Icon(Icons.Outlined.Straighten, null, Modifier.size(18.dp)) })
                SuggestionChip(onClick = {}, label = { Text(difficultyStars(hole.difficulty), fontSize = 11.sp) })
            }
            Spacer(Modifier.height(12.dp))
            val animatedProgress by animateFloatAsState(
                targetValue = (state.currentHole - 1f) / ph.size,
                animationSpec = tween(500), label = "holeProgress")
            @Suppress("DEPRECATION")
            LinearProgressIndicator(
                progress = animatedProgress,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant)

            // Challenger mode indicator
            val mode = state.challengerMode
            if (mode != null && mode != ChallengerMode.NORMAL) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(S.challengerEmoji(mode.id), fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(S.challengerName(mode.id), style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        if (mode == ChallengerMode.JOKER_HOLES && state.currentHole in state.jokerHoles) {
                            Spacer(Modifier.width(6.dp))
                            Text("🃏 JOKER!", style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            LiveStandingsCard(vm)
            Spacer(Modifier.height(12.dp))

            state.throwOrder.forEachIndexed { i, player ->
                val hs = state.holeScores[player] ?: hole.par
                val holeDiff = hs - hole.par
                val cumDiff = vm.totalScore(player) - cumulPar
                val circleColor = when (i) {
                    0 -> MaterialTheme.colorScheme.primary
                    1 -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val circleTextColor = when (i) {
                    0 -> MaterialTheme.colorScheme.onPrimary
                    1 -> MaterialTheme.colorScheme.onTertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                ElevatedCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(circleColor, 36) {
                            Text("${i + 1}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = circleTextColor)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(player, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${S.total}: ${vm.totalScore(player)} ", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRelPar(cumDiff), style = MaterialTheme.typography.bodySmall,
                                    color = relParColor(cumDiff), fontWeight = FontWeight.Bold)
                            }
                        }
                        FilledIconButton(onClick = { vm.updateHoleScore(player, -1) },
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Icon(Icons.Filled.Remove, null, Modifier.size(20.dp))
                        }
                        Column(Modifier.width(52.dp).clip(RoundedCornerShape(8.dp)).clickable { pickerPlayer = player },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedContent(
                                targetState = hs,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.6f, animationSpec = tween(220)) + fadeIn(tween(220)))
                                        .togetherWith(scaleOut(targetScale = 1.4f, animationSpec = tween(180)) + fadeOut(tween(180)))
                                        .using(SizeTransform(clip = false))
                                },
                                label = "holeScore"
                            ) { v ->
                                Text("$v", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = relParColor(holeDiff).copy(alpha = 0.15f)
                            ) {
                                Text(formatRelPar(holeDiff), Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = relParColor(holeDiff))
                            }
                        }
                        FilledIconButton(onClick = { vm.updateHoleScore(player, 1) },
                            modifier = Modifier.size(40.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Icon(Icons.Filled.Add, null, Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        Button(onClick = { if (hasFreak) confirmSubmit = true else vm.submitHole() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(56.dp)) {
            Text(if (state.currentHole >= ph.size) S.finishRound else S.nextHole,
                style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
            Icon(if (state.currentHole >= ph.size) Icons.Filled.EmojiEvents else Icons.Filled.ArrowForward,
                null, Modifier.size(18.dp))
        }
    }

    // Tap-to-pick score entry
    pickerPlayer?.let { pp ->
        ScorePickerDialog(
            par = hole.par,
            current = state.holeScores[pp] ?: hole.par,
            onPick = { vm.setHoleScore(pp, it); pickerPlayer = null },
            onDismiss = { pickerPlayer = null }
        )
    }
    if (confirmBack) {
        val prev = ph.getOrNull(state.currentHole - 2)?.number ?: (state.currentHole - 1)
        DestructiveConfirmDialog(
            title = S.backToHoleTitle(prev), body = S.backToHoleBody(prev, hole.number), confirmLabel = S.goBack,
            onConfirm = { confirmBack = false; vm.goBackToHole() },
            onDismiss = { confirmBack = false }
        )
    }
    // Sanity guard for an ace / blow-up
    if (confirmSubmit) {
        AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text(S.unusualScoreTitle) },
            text = { Text(S.unusualScoreBody) },
            confirmButton = { TextButton(onClick = { confirmSubmit = false; vm.submitHole() }) { Text(S.submitAnyway) } },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text(S.cancel) } }
        )
    }
}

// ─── SUMMARY ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val course = state.activeCourse ?: return
    val ph = state.playingHoles
    val playPar = vm.playingTotalPar()
    val rankings = remember(state.scores, state.throwOrder) { vm.getRankings() }
    val emojis = listOf("🥇", "🥈", "🥉")
    val lang = state.lang
    val context = LocalContext.current
    val sharePicture = remember { Picture() }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.results) }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.padding(horizontal = 16.dp)) {
            // Challenger mode banner
            val mode = state.challengerMode
            if (mode != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (mode == ChallengerMode.NORMAL) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(S.challengerEmoji(mode.id), fontSize = 24.sp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("${S.challengerLabel}: ${S.challengerName(mode.id)}",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (mode != ChallengerMode.NORMAL) {
                                Text(S.excludedFromStats, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (rankings.isNotEmpty()) {
                val winner = rankings[0]; val wt = vm.totalScore(winner); val wr = wt - playPar
                val aced = state.scores.values.any { it.contains(1) }
                val pbNames = remember(state.gameHistory, state.finishedGameId) { vm.getRoundPersonalBests() }
                CelebrationBanner(aced, pbNames)
                var showWinner by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { showWinner = true }
                AnimatedVisibility(visible = showWinner, enter = fadeIn() + scaleIn(initialScale = 0.7f)) {
                    ElevatedCard(modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🏆", fontSize = 48.sp); Spacer(Modifier.height(4.dp))
                            Text(winner, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("$wt ${S.throws} · ${formatRelPar(wr)}", style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                    }
                }
            }
            // ── Newly unlocked achievements (celebratory) ──
            val unlocks = remember(state.gameHistory) { vm.getRoundUnlocks() }
            if (unlocks.isNotEmpty()) {
                var showUnlocks by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(300); showUnlocks = true }
                Spacer(Modifier.height(16.dp))
                AnimatedVisibility(visible = showUnlocks, enter = fadeIn() + scaleIn(initialScale = 0.85f)) {
                    NewAchievementsCard(unlocks)
                }
            }
            Spacer(Modifier.height(16.dp))
            rankings.forEachIndexed { i, p ->
                val total = vm.totalScore(p); val rel = total - playPar; val rating = vm.getRating(p)
                val form = vm.getPlayerForm(p)
                var showRow by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(80L * i); showRow = true }
                AnimatedVisibility(visible = showRow,
                    enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 3 }) {
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(p, fontWeight = FontWeight.SemiBold) },
                        supportingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("$total ${S.throws}"); RelParChip(rel)
                            }
                        },
                        leadingContent = {
                            if (i < 3) Text(emojis[i], fontSize = 24.sp)
                            else CircleIcon(MaterialTheme.colorScheme.surfaceVariant, 32) {
                                Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (form != null) FormBadge(form)
                                RatingBadge(rating.overall)
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
                }
            }
            // ── Net results (handicap-adjusted) ──
            if (state.handicapEnabled && state.challengerMode == null && state.halfRound == null) {
                val net = remember(state.scores, state.throwOrder) { vm.getNetStandings() }
                if (net.any { it.handicap > 0 }) {
                    Spacer(Modifier.height(12.dp))
                    NetResultsCard(net)
                }
            }
            if (rankings.isNotEmpty()) { Spacer(Modifier.height(8.dp)); RatingBreakdownCard(vm.getRating(rankings[0])) }
            // ── Match awards (CS2-style end-of-round cards) ──
            val awards = remember(state.scores, state.throwOrder) { vm.getMatchAwards() }
            if (awards.values.any { it.isNotEmpty() }) {
                Spacer(Modifier.height(16.dp))
                MatchAwardsSection(awards, rankings)
            }
            // ── Social: predictions reveal + MVP vote (normal full rounds) ──
            if (state.challengerMode == null && state.halfRound == null && rankings.size >= 2) {
                val latest = vm.finishedGame()
                if (latest != null) {
                    val preds = latest.social?.predictions ?: emptyMap()
                    if (preds.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        PredictionsReveal(preds, rankings.first(), rankings.last())
                    }
                    Spacer(Modifier.height(16.dp))
                    MvpVoteCard(vm, latest.id, rankings, latest.social?.mvpVotes ?: emptyList())
                }
            }
            Spacer(Modifier.height(12.dp))
            ScorecardTable(rankings.map { it to (state.scores[it] ?: emptyList()) },
                CourseData(name = course.name, holes = ph))

            // ── Shareable result card (captured to PNG) ──
            Spacer(Modifier.height(16.dp))
            val shareRows = rankings.map { Triple(it, vm.totalScore(it), vm.totalScore(it) - playPar) }
            val shareDate = vm.finishedGame()?.date ?: ""
            Box(Modifier.drawWithCache {
                val w = size.width.toInt(); val h = size.height.toInt()
                onDrawWithContent {
                    val pictureCanvas = androidx.compose.ui.graphics.Canvas(sharePicture.beginRecording(w, h))
                    draw(this, this.layoutDirection, pictureCanvas, this.size) { this@onDrawWithContent.drawContent() }
                    sharePicture.endRecording()
                    drawIntoCanvas { it.nativeCanvas.drawPicture(sharePicture) }
                }
            }) {
                ShareCard(course.name, shareDate, state.challengerMode, shareRows, awards)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { shareBitmap(context, pictureToBitmap(sharePicture), S.importFailed) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.shareImage)
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { vm.navigateTo(Screen.HISTORY) }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Outlined.BarChart, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.history)
                }
                Button(onClick = { vm.newGame() }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.newGame)
                }
            }
        }
    }
}

// ─── SCORECARD TABLE ─────────────────────────────────────────────────────────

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

// ─── HISTORY ─────────────────────────────────────────────────────────────────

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
    val lang = state.lang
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
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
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
                                    Icon(Icons.Outlined.Map, null, Modifier.size(22.dp),
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                            },
                            trailingContent = { Icon(Icons.Filled.ChevronRight, null,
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
                                Icon(Icons.Filled.ChevronRight, null, Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth()) {
                                StatItem(S.games.replaceFirstChar { it.uppercase() }, "${s.games}", Modifier.weight(1f))
                                StatItem(S.avg, "%.1f".format(s.avgScore), Modifier.weight(1f))
                                StatItem("${S.avg} ±", formatRelPar(s.avgRelPar.toInt()), Modifier.weight(1f),
                                    valueColor = relParColor(s.avgRelPar.toInt()))
                                StatItem(S.bestDgr, "%.2f".format(s.bestRating), Modifier.weight(1f),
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
                            Icon(Icons.Outlined.SportsGolf, null, Modifier.size(48.dp),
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
                        Icon(Icons.Outlined.DeleteForever, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text(S.clearAllHistory)
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color? = null) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface)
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
                        Text(game.date, style = MaterialTheme.typography.labelMedium,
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
                                val halfText = when (game.halfRound) {
                                    "first" -> "1️⃣ ${S.firstHalf}"
                                    "second" -> "2️⃣ ${S.secondHalf}"
                                    "reverse" -> "🔀"
                                    else -> ""
                                }
                                Text(halfText, Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(game.courseName, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                }
                IconButton(onClick = { vm.deleteGame(game.id) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Delete, S.delete, Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏆", fontSize = 18.sp); Spacer(Modifier.width(6.dp))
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

// ─── GAME DETAIL ─────────────────────────────────────────────────────────────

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

// ─── TRASH ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    // Purged tombstones stay stored for the merge but must not be listed again.
    val sortedTrash = remember(state.trash) { vm.visibleTrash().sortedByDescending { it.deletedAt } }
    val lang = state.lang
    var confirmEmpty by remember { mutableStateOf(false) }
    if (confirmEmpty) {
        DestructiveConfirmDialog(
            title = S.confirmEmptyTrashTitle, body = S.confirmEmptyTrashBody(sortedTrash.size),
            confirmLabel = S.deleteForever,
            onConfirm = { confirmEmpty = false; vm.emptyTrash() },
            onDismiss = { confirmEmpty = false }
        )
    }

    Column(Modifier.fillMaxWidth()) {
        TopAppBar(title = { Text(S.trash) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.SETTINGS) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            actions = {
                if (sortedTrash.isNotEmpty()) {
                    TextButton(onClick = { confirmEmpty = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text(S.trashEmpty, fontWeight = FontWeight.Bold)
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        if (sortedTrash.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.DeleteSweep, null, Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                Spacer(Modifier.height(12.dp))
                Text(S.trashIsEmpty, style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                Spacer(Modifier.height(4.dp))
                Text(S.trashDescription, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Text("${sortedTrash.size} ${S.itemsInTrash}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                }
                items(sortedTrash, key = { it.id }) { item -> TrashItemCard(item, vm) }
                item {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { confirmEmpty = true }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Icon(Icons.Outlined.DeleteForever, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text(S.permanentlyDeleteAll)
                    }
                }
            }
        }
    }
}

@Composable
fun TrashItemCard(item: TrashedItem, vm: GameViewModel) {
    val typeIcon = when (item.type) {
        "player" -> Icons.Outlined.Person
        "game" -> Icons.Outlined.SportsGolf
        "course" -> Icons.Outlined.Map
        else -> Icons.Outlined.Delete
    }
    val typeColor = when (item.type) {
        "player" -> MaterialTheme.colorScheme.tertiaryContainer
        "game" -> MaterialTheme.colorScheme.primaryContainer
        "course" -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val typeOnColor = when (item.type) {
        "player" -> MaterialTheme.colorScheme.onTertiaryContainer
        "game" -> MaterialTheme.colorScheme.onPrimaryContainer
        "course" -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val typeLabel = when (item.type) {
        "player" -> S.player; "game" -> S.game; "course" -> S.course; else -> item.type
    }
    val timeAgo = remember(item.deletedAt) {
        val diff = System.currentTimeMillis() - item.deletedAt
        val mins = diff / 60000; val hours = mins / 60; val days = hours / 24
        when {
            mins < 1 -> S.justNow; mins < 60 -> S.mAgo(mins); hours < 24 -> S.hAgo(hours)
            days < 30 -> S.dAgo(days); else -> S.moAgo(days / 30)
        }
    }

    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        DestructiveConfirmDialog(
            title = S.confirmDeleteForeverTitle, body = S.confirmDeleteForeverBody(item.label),
            confirmLabel = S.deleteForever,
            onConfirm = { confirmDelete = false; vm.permanentlyDelete(item.id) },
            onDismiss = { confirmDelete = false }
        )
    }
    Card(modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(typeColor, 36) {
                    Icon(typeIcon, null, Modifier.size(20.dp), tint = typeOnColor)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        SuggestionChip(onClick = {}, label = { Text(typeLabel, fontSize = 11.sp) },
                            modifier = Modifier.height(24.dp))
                        Text(timeAgo, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { vm.restoreFromTrash(item.id) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.RestoreFromTrash, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp)); Text(S.restore)
                }
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Icon(Icons.Outlined.DeleteForever, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp)); Text(S.delete)
                }
            }
        }
    }
}

// ─── PLAYER DETAIL ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDetailScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val name = state.selectedPlayer ?: return
    val detail = remember(state.gameHistory, name) { vm.getPlayerDetail(name) }
    val achievements = remember(detail) { detail.holeCourseId?.let { vm.getAchievements(name, it) } ?: emptyList() }
    val handicap = remember(detail) { detail.holeCourseId?.let { vm.getHandicap(name, it) } }
    val rivalries = remember(state.gameHistory, name) { vm.getRivalries(name) }
    val strokesGained = remember(detail) { detail.holeCourseId?.let { vm.getStrokesGained(name, it) } ?: emptyList() }
    val winStreak = remember(state.gameHistory, name) { vm.getWinStreak(name) }
    val courseId = detail.holeCourseId
    val coach = remember(detail) { courseId?.let { vm.getScoutingReport(name, it) } ?: emptyList() }
    val consistency = remember(state.gameHistory, name) { vm.getConsistencyProfile(name) }
    val dream = remember(detail) { courseId?.let { vm.getDreamRound(name, it) } }
    val targets = remember(detail) { courseId?.let { vm.getHoleTargets(name, it) } ?: emptyList() }
    val courseHoles = remember(detail, state.courses) {
        courseId?.let { id -> state.courses.find { it.id == id }?.holes } ?: emptyList()
    }
    val context = LocalContext.current
    val seasonPic = remember { Picture() }
    val rankedRivals = rivalries.filter { it.meetings >= 2 }
    val nemesis = rankedRivals.minByOrNull { it.winRate }?.opponent
    val victim = rankedRivals.maxByOrNull { it.winRate }?.opponent?.takeIf { it != nemesis }
    val s = detail.stats

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${s.games} ${S.rounds} · ${S.normalGamesOnly}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HISTORY) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))

        if (detail.rounds.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.QueryStats, null, Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))
                Text(S.noStatsYet, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Column
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // ── Overview ──
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(S.avgDgr, style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (winStreak >= 2) {
                            Surface(shape = RoundedCornerShape(8.dp), color = ScoreDoublePlus.copy(alpha = 0.15f)) {
                                Text("🔥 $winStreak", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    color = ScoreDoublePlus)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        if (state.handicapEnabled && handicap != null) {
                            Surface(shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text("${S.handicapShort} ${handicap.strokes}${if (handicap.provisional) "?" else ""}",
                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        if (s.latestForm != null) { FormBadge(s.latestForm); Spacer(Modifier.width(6.dp)) }
                        Text("%.2f".format(s.avgRating), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = ratingColor(s.avgRating))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatItem(S.avgScore, "%.1f".format(s.avgScore), Modifier.weight(1f))
                        StatItem(S.avgVsPar, formatRelPar(Math.round(s.avgRelPar)), Modifier.weight(1f),
                            valueColor = relParColor(Math.round(s.avgRelPar)))
                        StatItem(S.best, formatRelPar(s.bestRelPar), Modifier.weight(1f),
                            valueColor = relParColor(s.bestRelPar))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatItem(S.bestDgr, "%.2f".format(s.bestRating), Modifier.weight(1f),
                            valueColor = ratingColor(s.bestRating))
                        val worstDgr = detail.ratingTrend.minOrNull() ?: s.avgRating
                        StatItem(S.worstDgr, "%.2f".format(worstDgr), Modifier.weight(1f),
                            valueColor = ratingColor(worstDgr))
                        StatItem(S.worstRound, formatRelPar(detail.worstRelPar), Modifier.weight(1f),
                            valueColor = relParColor(detail.worstRelPar))
                    }
                }
            }

            // ── Season goal ──
            Spacer(Modifier.height(12.dp))
            GoalCard(vm, name)

            // ── Scouting report (auto-coach) ──
            if (coach.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                CoachReportCard(coach)
            }

            // ── DGR trend ──
            if (detail.ratingTrend.size >= 2) {
                Spacer(Modifier.height(12.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(S.dgrTrend, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        DgrTrendChart(detail.ratingTrend)
                    }
                }
            }

            // ── Score breakdown ──
            if (detail.distribution.total > 0) {
                Spacer(Modifier.height(12.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(S.scoreBreakdown, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.SwipeLeft, null, Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.width(4.dp))
                            Text(S.swipeHint, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Spacer(Modifier.height(12.dp))
                        SwipeableBreakdown(detail.distribution)
                    }
                }
            }

            // ── Consistency / volatility ──
            consistency?.let {
                Spacer(Modifier.height(12.dp))
                ConsistencyCard(it)
            }

            // ── Best / toughest hole ──
            if (detail.holePerf.isNotEmpty()) {
                val best = detail.holePerf.minByOrNull { it.avgVsPar }
                val tough = detail.holePerf.maxByOrNull { it.avgVsPar }
                Spacer(Modifier.height(12.dp))
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(S.holePerformance, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (detail.holeCourseName != null)
                                Text(detail.holeCourseName, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (best != null) HoleHighlightRow(S.bestHole, best, ScoreBirdie)
                        if (tough != null) { Spacer(Modifier.height(8.dp)); HoleHighlightRow(S.toughestHole, tough, ScoreDoublePlus) }
                    }
                }
            }

            // ── Best-ball "dream round" ──
            dream?.let {
                Spacer(Modifier.height(12.dp))
                DreamRoundCard(it, detail.stats.avgScore)
            }

            // ── Per-hole heatmap + scoring leaks ──
            if (detail.holePerf.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HoleHeatmapCard(detail.holePerf, courseHoles)
            }

            // ── Hole targets ──
            if (targets.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HoleTargetsCard(targets)
            }

            // ── Strokes gained vs field ──
            if (strokesGained.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                StrokesGainedCard(strokesGained)
            }

            // ── Rivalries ──
            RivalriesSection(rivalries) { vm.openH2H(it) }

            // ── Achievements ──
            AchievementsSection(achievements)

            // ── Round history ──
            Spacer(Modifier.height(16.dp))
            Text(S.roundHistory, style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            detail.rounds.forEach { entry ->
                Card(onClick = { vm.selectGame(entry.game) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                    ListItem(
                        headlineContent = { Text(entry.game.date, fontWeight = FontWeight.Medium) },
                        supportingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${entry.result.total} ${S.throws}"); RelParChip(entry.result.relPar)
                            }
                        },
                        trailingContent = { RatingBadge(entry.result.rating.overall) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                }
            }

            // ── Shareable season card (captured to PNG) ──
            Spacer(Modifier.height(16.dp))
            Box(Modifier.drawWithCache {
                val w = size.width.toInt(); val h = size.height.toInt()
                onDrawWithContent {
                    val pc = androidx.compose.ui.graphics.Canvas(seasonPic.beginRecording(w, h))
                    draw(this, this.layoutDirection, pc, this.size) { this@onDrawWithContent.drawContent() }
                    seasonPic.endRecording()
                    drawIntoCanvas { it.nativeCanvas.drawPicture(seasonPic) }
                }
            }) {
                SeasonStatCard(name, detail, nemesis, victim)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { shareBitmap(context, pictureToBitmap(seasonPic), S.importFailed) },
                modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(S.shareSeasonCard)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun signed1f(x: Float): String = (if (x > 0f) "+" else "") + "%.1f".format(x)

/** Bilingual rule-based talking points about a player. */
@Composable
fun CoachReportCard(lines: List<String>) {
    if (lines.isEmpty()) return
    ElevatedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🧠", fontSize = 18.sp); Spacer(Modifier.width(8.dp))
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
                StatItem("± SD", "%.1f".format(cp.stdDev), Modifier.weight(1f))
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
                    Text("%.1f".format(gap), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = relParColor(Math.round(gap)))
                }
            }
        }
    }
}

@Composable
private fun LeakRow(label: String, avgVsPar: Float) {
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
                                    if (t.attack) Text("🎯", fontSize = 11.sp)
                                }
                                Text("${S.targetLabel} ${t.target}", style = MaterialTheme.typography.bodySmall)
                                Text("🐦 ${Math.round(t.birdiePct * 100)}%", fontSize = 10.sp, color = ScoreBirdie)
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
            Text("%.1f".format(perf.avgScore), fontWeight = FontWeight.Bold)
            val rel = perf.avgVsPar
            Text((if (rel >= 0) "+%.1f" else "%.1f").format(rel), fontSize = 12.sp,
                color = relParColor(if (rel > 0) 1 else if (rel < 0) -1 else 0), fontWeight = FontWeight.Bold)
        }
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

// ─── COURSE / HOLE STATS ─────────────────────────────────────────────────────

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
fun MiniStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, color = color, style = MaterialTheme.typography.bodyMedium)
        Text(label, fontSize = 9.sp, lineHeight = 11.sp, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ─── ACHIEVEMENTS & MATCH AWARDS ──────────────────────────────────────────────

fun tierColor(t: AchTier): Color = when (t) {
    AchTier.BRONZE -> BronzeMedal
    AchTier.SILVER -> SilverMedal
    AchTier.GOLD -> GoldMedal
    AchTier.PLATINUM -> ScoreEagle
}

@Composable
fun TierTag(tier: AchTier) {
    val tc = tierColor(tier)
    Surface(shape = RoundedCornerShape(6.dp), color = tc.copy(alpha = 0.2f)) {
        Text(tier.name.lowercase().replaceFirstChar { it.uppercase() },
            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 9.sp, color = tc, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AchievementRow(ea: EarnedAchievement) {
    val tc = tierColor(ea.def.tier)
    val unlocked = ea.unlocked
    val nameAlpha = if (unlocked) 1f else 0.6f
    OutlinedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (unlocked) tc.copy(alpha = 0.08f) else Color.Transparent)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape)
                .background(tc.copy(alpha = if (unlocked) 0.22f else 0.10f)),
                contentAlignment = Alignment.Center) {
                if (unlocked) Text(ea.def.emoji, fontSize = 22.sp)
                else Icon(Icons.Outlined.Lock, null, Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ea.def.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = nameAlpha),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    TierTag(ea.def.tier)
                }
                Text(ea.def.desc, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = nameAlpha * 0.9f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (unlocked) {
                    Text("✓ ${S.unlocked}", fontSize = 10.sp, color = tc, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp))
                } else if (ea.def.target > 1) {
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(progress = ea.fraction,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = tc, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    Text("${ea.current} / ${ea.def.target}", fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
fun AchievementsSection(achievements: List<EarnedAchievement>) {
    if (achievements.isEmpty()) return
    var showAll by remember { mutableStateOf(false) }
    val unlockedCount = achievements.count { it.unlocked }
    val sorted = remember(achievements) {
        achievements.sortedWith(
            compareByDescending<EarnedAchievement> { it.unlocked }
                .thenByDescending { if (it.unlocked) it.def.tier.ordinal else -1 }
                .thenByDescending { it.fraction })
    }
    val visible = if (showAll) sorted else sorted.filter { it.unlocked || it.current > 0 }
    val hidden = sorted.size - visible.size

    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        Text(S.achievements, style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text("$unlockedCount / ${achievements.size}", style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
    visible.forEach { ea ->
        AchievementRow(ea)
        Spacer(Modifier.height(6.dp))
    }
    if (hidden > 0 || showAll) {
        TextButton(onClick = { showAll = !showAll }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showAll) S.showLess else "${S.showAll} ($hidden)")
        }
    }
}

@Composable
fun MatchAwardsSection(awards: Map<String, List<MatchAwardDef>>, orderedNames: List<String>) {
    if (awards.values.none { it.isNotEmpty() }) return
    Text(S.matchAwards, style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(S.matchAwardsDesc, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.padding(bottom = 8.dp))
    orderedNames.forEach { name ->
        val list = awards[name].orEmpty()
        if (list.isNotEmpty()) {
            Card(Modifier.fillMaxWidth().padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                Column(Modifier.padding(12.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    list.forEach { a ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Text(a.emoji, fontSize = 22.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontWeight = FontWeight.Bold,
                                    color = if (a.positive) ScoreBirdie else ScoreBogey)
                                Text(a.desc, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun pictureToBitmap(picture: Picture): Bitmap {
    val w = picture.width.coerceAtLeast(1)
    val h = picture.height.coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(bmp).drawPicture(picture)
    return bmp
}

private fun shareBitmap(context: Context, bitmap: Bitmap, errMsg: String) {
    try {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(context.cacheDir, "disc-golf-$stamp.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null))
    } catch (e: Exception) {
        Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ShareCard(courseName: String, date: String, mode: ChallengerMode?,
              rows: List<Triple<String, Int, Int>>, awards: Map<String, List<MatchAwardDef>>) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            // Header band
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🥏", fontSize = 28.sp)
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
                        Text(if (i < 3) listOf("🥇", "🥈", "🥉")[i] else "${i + 1}.",
                            modifier = Modifier.width(30.dp), fontSize = if (i < 3) 18.sp else 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text((if (totalGained >= 0) "+%.1f" else "%.1f").format(totalGained),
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

@Composable
fun NewAchievementsCard(unlocks: Map<String, List<AchievementDef>>) {
    ElevatedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text("🎉 ${S.newAchievements}", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.height(10.dp))
            unlocks.forEach { (player, list) ->
                Text(player, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
                list.forEach { def ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(def.emoji, fontSize = 20.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(def.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onTertiaryContainer)
                        TierTag(def.tier)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
fun NetResultsCard(net: List<NetStanding>) {
    ElevatedCard(Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⚖️", fontSize = 18.sp); Spacer(Modifier.width(8.dp))
                Text(S.netResults, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            net.forEachIndexed { i, ns ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (i == 0) "🥇" else "${i + 1}.", modifier = Modifier.width(30.dp),
                        fontSize = if (i == 0) 18.sp else 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(ns.name, modifier = Modifier.weight(1f),
                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Medium)
                    Text("${formatRelPar(ns.grossRelPar)} · ${S.handicapShort} ${ns.handicap}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    RelParChip(ns.netRelPar)
                }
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

// ─── LEADERBOARD ──────────────────────────────────────────────────────────────

// ─── SOCIAL & RIVALRY (Wave 2) ────────────────────────────────────────────────

@Composable
fun PlayerDropdown(label: String, selected: String?, options: List<String>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip(onClick = { open = true },
            label = { Text(if (selected.isNullOrBlank()) label else selected.take(6), maxLines = 1) })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); open = false })
            }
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

/** Reveal & score predictions at round end. */
@Composable
fun PredictionsReveal(predictions: Map<String, PodiumPick>, actualWinner: String, actualLoser: String) {
    if (predictions.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("🔮 ${S.predictionsTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            predictions.forEach { (predictor, pick) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(predictor.take(8), Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1)
                    if (pick.winner.isNotBlank()) {
                        val ok = pick.winner == actualWinner
                        Text("🏆 ${pick.winner.take(6)} ${if (ok) "✓" else "✗"}", fontSize = 12.sp,
                            color = if (ok) ScoreBirdie else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (pick.loser.isNotBlank()) {
                        val ok = pick.loser == actualLoser
                        Text("💩 ${pick.loser.take(6)} ${if (ok) "✓" else "✗"}", fontSize = 12.sp,
                            color = if (ok) ScoreBirdie else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Tap-to-vote MVP at round end; persists onto the saved round. */
@Composable
fun MvpVoteCard(vm: GameViewModel, gameId: Long, players: List<String>, votes: List<String>) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("⭐ ${S.voteMvp}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(S.tapToVote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            players.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { p ->
                        val c = votes.count { it == p }
                        FilterChip(selected = c > 0, onClick = { vm.addMvpVote(gameId, p) }, modifier = Modifier.weight(1f),
                            label = { Text(if (c > 0) "${p.take(7)} ·$c" else p.take(7), maxLines = 1) })
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun BeltsCard(belts: List<Belt>) {
    if (belts.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("🏆 ${S.titleBelts}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            belts.take(6).forEach { b ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(b.holder, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(S.vsName(b.opponent), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    if (b.defenses >= 2) Text("🔥 ${S.defensesText(b.defenses)}", fontSize = 11.sp,
                        color = ScoreDoublePlus, fontWeight = FontWeight.Bold)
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
            Text("🍺 ${S.beerLedger}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
            Text("🔮 ${S.oracleTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            standings.take(6).forEach { o ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(o.name, Modifier.weight(1f), maxLines = 1)
                    Text("${o.correct}/${o.calls}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text("${Math.round(o.pct * 100)}%", fontWeight = FontWeight.Bold, color = ratingColor(0.9f + o.pct * 0.3f))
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
            Text("⭐ ${S.seasonMvp}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            tally.take(6).forEachIndexed { i, m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (i == 0) "👑 " else "", fontSize = 13.sp)
                    Text(m.name, Modifier.weight(1f), fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    Text("${m.votes} ${S.votesLabel}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun OnThisDayCard(game: GameRecord, onOpen: () -> Unit) {
    val winner = game.players.minByOrNull { it.total }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("📅", fontSize = 22.sp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${S.onThisDay} · ${game.date}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${game.courseName} — 🏆 ${winner?.name ?: ""}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ─── CELEBRATION & RECAP (Wave 2) ─────────────────────────────────────────────

private class ConfettiPiece(
    val xFrac: Float, val delay: Float, val colorIdx: Int, val size: Float, val drift: Float
)

/** Animated celebratory banner shown at round end for an ace or a personal best. */
@Composable
fun CelebrationBanner(ace: Boolean, pbNames: List<String>) {
    if (!ace && pbNames.isEmpty()) return
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(1500)) }
    val confettiColors = listOf(ScoreBirdie, ScoreEagle, ScoreBogey, GoldMedal, MaterialTheme.colorScheme.primary)
    val pieces = remember {
        List(30) {
            ConfettiPiece(
                xFrac = Random.nextFloat(),
                delay = Random.nextFloat() * 0.35f,
                colorIdx = Random.nextInt(5),
                size = 5f + Random.nextFloat() * 5f,
                drift = (Random.nextFloat() - 0.5f) * 40f
            )
        }
    }
    AnimatedVisibility(visible = show, enter = fadeIn() + scaleIn(initialScale = 0.6f)) {
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("🎉", fontSize = 22.sp); Spacer(Modifier.width(8.dp))
                    Text(if (ace) S.aceBanner else S.pbBannerFor(pbNames.joinToString(", ")),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Spacer(Modifier.width(8.dp)); Text("🎉", fontSize = 22.sp)
                }
            }
            Canvas(Modifier.matchParentSize()) {
                pieces.forEach { p ->
                    val t = ((progress.value - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
                    if (t > 0f && t < 1f) {
                        drawRect(
                            color = confettiColors[p.colorIdx].copy(alpha = (1f - t).coerceIn(0f, 1f)),
                            topLeft = Offset(p.xFrac * size.width + p.drift * t, t * size.height),
                            size = Size(p.size, p.size)
                        )
                    }
                }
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
                    Text("🥏", fontSize = 28.sp); Spacer(Modifier.width(10.dp))
                    Column {
                        Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("${S.seasonRecap} · ${s.games} ${S.rounds}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    StatItem(S.avgDgr, "%.2f".format(s.avgRating), Modifier.weight(1f), valueColor = ratingColor(s.avgRating))
                    StatItem(S.bestDgr, "%.2f".format(s.bestRating), Modifier.weight(1f), valueColor = ratingColor(s.bestRating))
                    StatItem(S.best, formatRelPar(s.bestRelPar), Modifier.weight(1f), valueColor = relParColor(s.bestRelPar))
                }
                if (nemesis != null || victim != null) {
                    Spacer(Modifier.height(12.dp))
                    if (nemesis != null) Text("😈 ${S.nemesis}: $nemesis", style = MaterialTheme.typography.bodyMedium)
                    if (victim != null) Text("😏 ${S.favouriteVictim}: $victim", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SeasonWrappedScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val slides = remember(state.gameHistory) { vm.getSeasonWrapped() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(S.seasonRecap) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.LEADERBOARD) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        if (slides.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(S.noStatsYet, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            return@Column
        }
        val pagerState = rememberPagerState(pageCount = { slides.size })
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val slide = slides[page]
            var show by remember(page) { mutableStateOf(false) }
            LaunchedEffect(page) { show = true }
            Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                AnimatedVisibility(visible = show, enter = fadeIn() + scaleIn(initialScale = 0.8f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(slide.emoji, fontSize = 72.sp)
                        Spacer(Modifier.height(16.dp))
                        Text(slide.title.uppercase(), style = MaterialTheme.typography.labelLarge,
                            letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(slide.headline, style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        if (slide.sub.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(slide.sub, style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(slides.size) { i ->
                val sel = pagerState.currentPage == i
                Box(Modifier.padding(horizontal = 3.dp).size(if (sel) 10.dp else 7.dp).clip(CircleShape)
                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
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
    val emojis = listOf("🥇", "🥈", "🥉")

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(S.leaderboard) },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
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
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text("✨ ${S.seasonRecap}")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (sorted.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.EmojiEvents, null, Modifier.size(56.dp),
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
                            if (i < 3) Text(emojis[i], fontSize = 24.sp)
                            else CircleIcon(MaterialTheme.colorScheme.surfaceVariant, 32) {
                                Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        headlineContent = { Text(e.name, fontWeight = FontWeight.Bold) },
                        supportingContent = {
                            Text("${e.rounds} ${S.rounds} · ${e.wins} ${S.wins} · ${S.best} ${formatRelPar(e.bestRelPar)}",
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

// ─── RIVALRIES & HEAD-TO-HEAD ─────────────────────────────────────────────────

@Composable
fun RivalriesSection(rivalries: List<RivalrySummary>, onOpen: (String) -> Unit) {
    if (rivalries.isEmpty()) return
    val ranked = rivalries.filter { it.meetings >= 2 }
    val nemesis = ranked.minByOrNull { it.winRate }
    val favourite = ranked.maxByOrNull { it.winRate }
    Spacer(Modifier.height(16.dp))
    Text(S.rivalries, style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
    rivalries.forEach { r ->
        val isNemesis = nemesis?.opponent == r.opponent && nemesis != favourite
        val isFav = favourite?.opponent == r.opponent && favourite != nemesis
        val recColor = when {
            r.wins > r.losses -> ScoreBirdie
            r.wins < r.losses -> ScoreDoublePlus
            else -> ScorePar
        }
        Card(onClick = { onOpen(r.opponent) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
            ListItem(
                headlineContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.opponent, fontWeight = FontWeight.SemiBold)
                        if (isNemesis) { Spacer(Modifier.width(6.dp)); Text("😈 ${S.nemesis}", fontSize = 10.sp,
                            color = ScoreDoublePlus, fontWeight = FontWeight.Bold) }
                        if (isFav) { Spacer(Modifier.width(6.dp)); Text("😏 ${S.favouriteVictim}", fontSize = 10.sp,
                            color = ScoreBirdie, fontWeight = FontWeight.Bold) }
                    }
                },
                supportingContent = { Text("${r.meetings} ${S.rounds}") },
                trailingContent = {
                    Text("${r.wins}–${r.losses}${if (r.ties > 0) "–${r.ties}" else ""}",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = recColor)
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeadToHeadScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val a = state.selectedPlayer ?: return
    val b = state.h2hOpponent ?: return
    val h2h = remember(state.gameHistory, a, b) { vm.getHeadToHead(a, b) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("$a ${S.vsName(b)}") },
            navigationIcon = { IconButton(onClick = { vm.navigateTo(Screen.PLAYER_DETAIL) }) { Icon(Icons.Filled.ArrowBack, S.back) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // Record card
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${h2h.wins}", style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold, color = ScoreBirdie)
                            Text(a, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        }
                        Text("–", style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${h2h.losses}", style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold, color = ScoreDoublePlus)
                            Text(b, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        }
                    }
                    if (h2h.ties > 0) Text("${h2h.ties} ${if (S.lang == Lang.SI) "izenačeno" else "tied"}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (h2h.streakText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("${S.streakLabel}: ${h2h.streakText}", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(S.recentMeetings, style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            h2h.meetings.forEach { m ->
                val aWon = m.aTotal < m.bTotal; val bWon = m.bTotal < m.aTotal
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceHigh)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(m.date, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text("${m.aTotal}", fontWeight = if (aWon) FontWeight.Bold else FontWeight.Normal,
                            color = if (aWon) ScoreBirdie else MaterialTheme.colorScheme.onSurface)
                        RelParChip(m.aRelPar)
                        Text(" : ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        RelParChip(m.bRelPar)
                        Text("${m.bTotal}", fontWeight = if (bWon) FontWeight.Bold else FontWeight.Normal,
                            color = if (bWon) ScoreBirdie else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** The message for the outcome of a first connection to the group server. */
private fun connectMessage(r: SyncResult): String = when (r) {
    SyncResult.SUCCESS -> S.syncOk
    SyncResult.FAILED -> S.syncConnectFailed
    SyncResult.OUTDATED -> S.syncOutdated
    SyncResult.BUSY -> S.syncBusy
    SyncResult.NOT_CONFIGURED -> S.syncBadCode
}
