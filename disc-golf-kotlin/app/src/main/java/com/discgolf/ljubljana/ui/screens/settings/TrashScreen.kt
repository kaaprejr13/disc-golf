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
