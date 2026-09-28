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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.discgolf.ljubljana.viewmodel.SyncSetup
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
            navigationIcon = { IconButton(onClick = { vm.back() }) {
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
                                        copySensitive(context, S.syncCopyCode, it)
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
                                setupProblem(accepted)?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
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
                                visualTransformation = PasswordVisualTransformation(),
                                label = { Text(S.syncToken) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val accepted = vm.configureSyncManual(manualUrl.trim(), manualGroup.trim(), manualToken.trim()) { r ->
                                        if (r == SyncResult.SUCCESS) showManual = false
                                        Toast.makeText(context, connectMessage(r), Toast.LENGTH_LONG).show()
                                    }
                                    setupProblem(accepted)?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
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
internal fun relativeSince(ms: Long): String {
    if (ms <= 0L) return S.syncNever
    val mins = (System.currentTimeMillis() - ms).coerceAtLeast(0L) / 60000
    return when {
        mins < 1 -> S.syncJustNow
        mins < 60 -> S.syncMinutesAgo(mins.toInt())
        mins < 1440 -> S.syncHoursAgo((mins / 60).toInt())
        else -> S.syncDaysAgo((mins / 1440).toInt())
    }
}

/** The message for the outcome of a first connection to the group server. */
internal fun connectMessage(r: SyncResult): String = when (r) {
    SyncResult.SUCCESS -> S.syncOk
    SyncResult.FAILED -> S.syncConnectFailed
    SyncResult.OUTDATED -> S.syncOutdated
    SyncResult.BUSY -> S.syncBusy
    SyncResult.NOT_CONFIGURED -> S.syncBadCode
}

/** Why a sync setup was refused, for a toast; null when it was accepted. */
internal fun setupProblem(r: SyncSetup): String? = when (r) {
    SyncSetup.STARTED -> null
    SyncSetup.BAD_CODE -> S.syncBadCode
    SyncSetup.INSECURE_URL -> S.syncInsecureUrl
}

/**
 * Copy the group code, marked sensitive so Android 13+ doesn't show it in the clipboard
 * preview (it contains the group's token).
 */
internal fun copySensitive(context: android.content.Context, label: String, text: String) {
    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText(label, text)
    clip.description.extras = android.os.PersistableBundle().apply {
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    cm.setPrimaryClip(clip)
}
