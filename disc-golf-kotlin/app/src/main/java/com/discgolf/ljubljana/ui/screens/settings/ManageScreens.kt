package com.discgolf.ljubljana.ui.screens.settings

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
import com.discgolf.ljubljana.ui.screens.history.*
import com.discgolf.ljubljana.ui.screens.home.*
import com.discgolf.ljubljana.ui.screens.leaderboard.*
import com.discgolf.ljubljana.ui.screens.player.*
import com.discgolf.ljubljana.ui.screens.round.*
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
