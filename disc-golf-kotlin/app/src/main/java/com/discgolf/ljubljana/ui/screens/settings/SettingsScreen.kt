package com.discgolf.ljubljana.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.Screen
import com.discgolf.ljubljana.data.ThemePref
import com.discgolf.ljubljana.data.defaultCourse
import com.discgolf.ljubljana.ui.components.DestructiveConfirmDialog
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.SecondaryButton
import com.discgolf.ljubljana.ui.components.ds.Segment
import com.discgolf.ljubljana.ui.components.ds.SegmentedChoice
import com.discgolf.ljubljana.ui.components.ds.SettingsRow
import com.discgolf.ljubljana.ui.components.ds.SwitchRow
import com.discgolf.ljubljana.ui.components.ds.dsLook
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel
import com.discgolf.ljubljana.viewmodel.SyncResult
import com.discgolf.ljubljana.viewmodel.SyncSetup
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

// Settings (canvas: Settings): Appearance · Game · People & courses · Data · Group sync ·
// About, as cards of rows. Messages show as a snackbar at the bottom.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val say: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }
    var confirmImport by remember { mutableStateOf(false) }
    var backupSheet by rememberSaveable { mutableStateOf(false) }
    var strobeWarning by remember { mutableStateOf(false) }
    var clearAll by remember { mutableStateOf(false) }
    var pickMe by rememberSaveable { mutableStateOf(false) }

    // Reminders opt-in: on Android 13+ we must hold POST_NOTIFICATIONS to actually notify.
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> vm.setRemindersEnabled(granted) }
    // Export: create a new JSON document and write the backup into it.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(vm.buildBackupJson().toByteArray()) }
                say(S.exportDone)
            } catch (e: Exception) { say(S.importFailed) }
        }
    }
    // Import: read a chosen file and restore. Broad MIME — some file managers mis-tag .json,
    // so anything is accepted and the contents are validated instead.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val json = try { context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } } catch (e: Exception) { null }
            say(if (json != null && vm.restoreFromBackup(json)) S.importDone else S.importFailed)
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            DgTopBar(title = S.settings, subtitle = "${S.appName} · ${S.appVersionLine(vm.appVersionLabel())}", onBack = vm::back)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Space.l, end = Space.l, bottom = Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                Section(S.appearance) {
                    Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        CardTitle(S.language)
                        SegmentedChoice(listOf(Segment(S.english), Segment("Slovenščina")), if (state.lang == Lang.SI) 1 else 0, { vm.setLanguage(if (it == 1) Lang.SI else Lang.EN) })
                        CardTitle(S.theme, Modifier.padding(top = Space.s))
                        val themes = listOf(ThemePref.SYSTEM to S.themeSystem, ThemePref.LIGHT to S.themeLight, ThemePref.DARK to S.themeDark, ThemePref.HIGH_CONTRAST to S.themeSun, ThemePref.TRAIL to S.themeTrail)
                        SegmentedChoice(themes.map { Segment(it.second) }, themes.indexOfFirst { it.first == state.themePref }.coerceAtLeast(0), { vm.setThemePref(themes[it].first) })
                        CardCaption(S.themeSunNote)
                    }
                    Divider()
                    SwitchRow(AppIcons.Bolt, S.strobeTitle, S.strobeSub, checked = state.strobeMode, onCheckedChange = { on ->
                        if (on && !vm.strobeWarned()) strobeWarning = true else vm.toggleStrobe()
                    })
                    CardCaption(S.strobeCaution, Modifier.padding(start = Space.l, end = Space.l, bottom = Space.m))
                }

                Section(S.gameSection) {
                    val hcp = remember(state.gameHistory, state.primaryPlayer) {
                        val c = defaultCourse(state.gameHistory, state.courses)
                        val me = state.primaryPlayer
                        if (me != null && c != null) vm.getHandicap(me, c.id)?.strokes else null
                    }
                    SwitchRow(AppIcons.Handicap, S.handicaps, S.netScoresHcp(hcp), checked = state.handicapEnabled, onCheckedChange = vm::setHandicapEnabled)
                    Divider()
                    SwitchRow(AppIcons.Bell, S.reminders, S.remindersSub, checked = state.remindersEnabled, onCheckedChange = { want ->
                        when {
                            !want -> vm.setRemindersEnabled(false)
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else -> vm.setRemindersEnabled(true)
                        }
                    })
                }

                Section(S.peopleCourses) {
                    SettingsRow(AppIcons.Crew, S.playersTitle2, S.playersSub(state.savedPlayers.size), onClick = { vm.navigateTo(Screen.MANAGE_PLAYERS) })
                    Divider()
                    val c = defaultCourse(state.gameHistory, state.courses)
                    SettingsRow(AppIcons.Course, S.coursesTitle, c?.let { S.courseLine(it.name, it.totalHoles, it.totalPar) + " · ${state.courses.size}" } ?: S.noCourses, onClick = { vm.navigateTo(Screen.MANAGE_COURSES) })
                    Divider()
                    SettingsRow(AppIcons.Person, S.thisIsMeRow, "${state.primaryPlayer ?: S.noneLabel} · ${S.statsFollowYou}", onClick = { pickMe = true })
                }

                Section(S.dataSection) {
                    SettingsRow(AppIcons.Save, S.backupTitle, S.backupSub, onClick = { backupSheet = true })
                    Divider()
                    SettingsRow(AppIcons.Delete, S.trash, if (state.trash.isEmpty()) S.trashSub else "${S.items(state.trash.size)} · ${S.trashSub}", onClick = { vm.navigateTo(Screen.TRASH) })
                    Divider()
                    SettingsRow(AppIcons.EmptyTrash, S.clearAllTitle, S.clearAllSub, onClick = { clearAll = true })
                }

                Section(S.groupSyncTitle) { SyncCard(vm, onMessage = say) }

                Section(S.aboutSection) {
                    Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        CardTitle(S.appName)
                        CardCaption(S.appVersionLine(vm.appVersionLabel()))
                        CardCaption(S.licences)
                        CardCaption(S.licencesSub)
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(Space.l))
    }

    if (strobeWarning) {
        DestructiveConfirmDialog(
            title = S.strobeWarningTitle, body = S.strobeWarningBody, confirmLabel = S.turnOn,
            onConfirm = { strobeWarning = false; vm.acceptStrobeWarning() },
            onDismiss = { strobeWarning = false },
        )
    }
    if (clearAll) {
        DestructiveConfirmDialog(
            title = S.clearAllConfirmTitle,
            body = if (state.syncConfigured) S.clearHistoryConfirmSynced else S.clearHistoryConfirm,
            confirmLabel = S.clearAllTitle,
            onConfirm = { clearAll = false; vm.clearHistory() },
            onDismiss = { clearAll = false },
        )
    }
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(S.importConfirmTitle) },
            text = { Text(S.importConfirmBody) },
            confirmButton = { TextButton(onClick = { confirmImport = false; importLauncher.launch(arrayOf("*/*")) }) { Text(S.importData) } },
            dismissButton = { TextButton(onClick = { confirmImport = false }) { Text(S.cancel) } },
        )
    }
    val look = dsLook()
    val sheetColor = if (look == DsLook.DAYLIGHT) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerHigh
    if (backupSheet) {
        ModalBottomSheet(onDismissRequest = { backupSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = sheetColor) {
            Column(Modifier.padding(start = Space.l, end = Space.l, bottom = Space.xl), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                CardTitle(S.backupTitle, Modifier.semantics { heading() })
                CardCaption(S.backupDesc)
                PrimaryCta(S.exportData, icon = AppIcons.Export, modifier = Modifier.fillMaxWidth(), onClick = {
                    backupSheet = false
                    exportLauncher.launch("disc-golf-backup-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.json")
                })
                SecondaryButton(S.importData, icon = AppIcons.Import, modifier = Modifier.fillMaxWidth(), onClick = { backupSheet = false; confirmImport = true })
                SecondaryButton(S.shareData, icon = AppIcons.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                    backupSheet = false
                    try {
                        val file = File(context.cacheDir, "disc-golf-backup-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.json")
                        file.writeText(vm.buildBackupJson())
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, S.shareData))
                    } catch (e: Exception) { say(S.importFailed) }
                })
            }
        }
    }
    if (pickMe) {
        ModalBottomSheet(onDismissRequest = { pickMe = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = sheetColor) {
            Column(Modifier.padding(bottom = Space.l)) {
                CardTitle(S.whichIsYou, Modifier.padding(horizontal = Space.l).semantics { heading() })
                SettingsRow(null, S.noneLabel, onClick = { vm.setPrimaryPlayer(null); pickMe = false })
                state.savedPlayers.forEach { p -> SettingsRow(AppIcons.Person, p, onClick = { vm.setPrimaryPlayer(p); pickMe = false }) }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        CardCaption(title, Modifier.padding(start = Space.xs, top = Space.s).semantics { heading() })
        DsCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) { content() }
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = Space.l))

/** Connected: status, Sync now, Copy group code, Disconnect. Not yet: paste a code, or set up by hand. */
@Composable
private fun SyncCard(vm: GameViewModel, onMessage: (String) -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CardTitle(if (state.syncConfigured) "${S.syncConnected} · ${S.syncLastLine(relativeSince(state.lastSyncedAt))}" else S.groupSyncTitle)
                CardCaption(S.groupSyncSub)
            }
            if (state.syncing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        if (state.syncConfigured) {
            PrimaryCta(S.syncNowAction, icon = AppIcons.Sync, enabled = !state.syncing, modifier = Modifier.fillMaxWidth(), onClick = {
                vm.syncNow { r ->
                    onMessage(when (r) {
                        SyncResult.SUCCESS -> S.syncOk
                        SyncResult.NOT_CONFIGURED -> S.syncNotConnected
                        SyncResult.FAILED -> S.syncFailedMsg
                        SyncResult.BUSY -> S.syncBusy
                        SyncResult.OUTDATED -> S.syncOutdated
                    })
                }
            })
            SecondaryButton(S.syncCopyCode, icon = AppIcons.Copy, modifier = Modifier.fillMaxWidth(), onClick = {
                vm.groupCode()?.let { copySensitive(context, S.syncCopyCode, it); onMessage(S.syncCodeCopied) }
            })
            SettingsRow(AppIcons.Unlink, S.syncDisconnect, S.disconnectSub, onClick = { vm.disconnectSync() })
        } else {
            var code by rememberSaveable { mutableStateOf("") }
            var manual by rememberSaveable { mutableStateOf(false) }
            var url by rememberSaveable { mutableStateOf("") }
            var group by rememberSaveable { mutableStateOf("") }
            var token by remember { mutableStateOf("") }
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(S.syncPasteHint) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            PrimaryCta(S.syncConnect, icon = AppIcons.Link, enabled = code.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                // Keep the pasted code until the connection works, so a failed first try
                // (Tailscale off) doesn't mean pasting it again.
                val accepted = vm.configureSync(code.trim()) { r -> if (r == SyncResult.SUCCESS) code = ""; onMessage(connectMessage(r)) }
                setupProblem(accepted)?.let(onMessage)
            })
            TextButton(onClick = { manual = !manual }, modifier = Modifier.fillMaxWidth()) { Text(S.syncManualSetup) }
            if (manual) {
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(S.syncServerUrl) }, singleLine = true,
                    placeholder = { Text("http://truenas.tailnet.ts.net:30090") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text(S.syncGroupId) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = token, onValueChange = { token = it }, visualTransformation = PasswordVisualTransformation(),
                    label = { Text(S.syncToken) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                PrimaryCta(S.syncConnect, enabled = url.isNotBlank() && group.isNotBlank() && token.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                    val accepted = vm.configureSyncManual(url.trim(), group.trim(), token.trim()) { r -> if (r == SyncResult.SUCCESS) manual = false; onMessage(connectMessage(r)) }
                    setupProblem(accepted)?.let(onMessage)
                })
            }
        }
    }
}

/** Human relative time for the "last synced" line. Not reactive; recomputed on each sync. */
internal fun relativeSince(ms: Long): String {
    if (ms <= 0L) return S.syncNever
    return Fmt.relativeTime(System.currentTimeMillis(), ms)
}

/** The message for the outcome of a first connection to the group server. */
internal fun connectMessage(r: SyncResult): String = when (r) {
    SyncResult.SUCCESS -> S.syncOk
    SyncResult.FAILED -> S.syncConnectFailed
    SyncResult.OUTDATED -> S.syncOutdated
    SyncResult.BUSY -> S.syncBusy
    SyncResult.NOT_CONFIGURED -> S.syncBadCode
}

/** Why a sync setup was refused, for a message; null when it was accepted. */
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
