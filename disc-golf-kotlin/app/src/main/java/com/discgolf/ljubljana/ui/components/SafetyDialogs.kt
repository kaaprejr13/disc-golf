package com.discgolf.ljubljana.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.ui.components.ds.DsLook
import com.discgolf.ljubljana.ui.components.ds.PrimaryCta
import com.discgolf.ljubljana.ui.components.ds.dsLook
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
import java.io.File

// Confirmations and notices added in v1.2. Kept out of Screens.kt so the redesign can move
// them straight into ui/components and restyle them in one place.

/**
 * The one confirmation for risky actions: a plain question, the consequence in one line, then
 * the safe way out as the big filled button and the risky action below it in red. Same
 * language as the canvas exit sheet: the thumb lands on "keep it safe" first, and tapping
 * outside or Back also dismisses.
 */
@Composable
fun DestructiveConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    safeLabel: String = S.cancel,
    onSafe: () -> Unit = onDismiss,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        DestructiveConfirmCard(title, body, confirmLabel, onConfirm, onDismiss, safeLabel = safeLabel, onSafe = onSafe)
    }
}

/** The dialog's face, split out so screenshot tests can render it without a dialog window. */
@Composable
internal fun DestructiveConfirmCard(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    safeLabel: String = S.cancel,
    onSafe: () -> Unit = onDismiss,
) {
    val scheme = MaterialTheme.colorScheme
    val look = dsLook()
    val sun = look == DsLook.SUN
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        // The sheet is white on the Daylight ground and one step raised at night.
        color = if (look == DsLook.DAYLIGHT) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        border = if (sun) BorderStroke(2.dp, scheme.outlineVariant) else null,
    ) {
        // Never taller than the window, even where the parent doesn't say so (a preview): the
        // text below needs a bounded height to scroll in.
        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        Column(
            modifier = Modifier
                .heightIn(max = if (windowHeight > 0.dp) windowHeight else 2000.dp)
                .padding(Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            // The words scroll and the buttons don't: at 200 % text a long warning (the Slovene
            // strobe one in Sun) is taller than the window, and both actions must stay reachable.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (sun) 28.sp else 26.sp,
                        lineHeight = if (sun) 32.sp else 30.sp,
                    ),
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (sun) 17.sp else 15.sp,
                        lineHeight = if (sun) 24.sp else 22.sp,
                    ),
                    color = scheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                PrimaryCta(text = safeLabel, onClick = onSafe, modifier = Modifier.fillMaxWidth())
                TextButton(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Space.touchLarge),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                ) {
                    Text(
                        text = confirmLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (sun) 17.sp else 15.sp,
                            lineHeight = if (sun) 22.sp else 20.sp,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Shown when some stored data couldn't be read at start-up. The raw copy is already safe in
 * the quarantine folder; sync and auto-backup are paused until the user resumes them here.
 */
@Composable
fun DataProblemCard(files: List<File>, onResume: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Error, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Spacer(Modifier.width(10.dp))
                Text(S.dataProblemTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer)
            }
            Spacer(Modifier.height(6.dp))
            Text(S.dataProblemBody, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (files.isNotEmpty()) {
                    OutlinedButton(onClick = { shareFiles(context, files) }, modifier = Modifier.weight(1f)) {
                        Text(S.shareCopy)
                    }
                }
                Button(onClick = onResume, modifier = Modifier.weight(1f)) { Text(S.resumeSync) }
            }
        }
    }
}

private fun shareFiles(context: Context, files: List<File>) {
    try {
        val uris = ArrayList<Uri>(files.map {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
        })
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/json"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, S.shareCopy))
    } catch (e: Exception) {
        Toast.makeText(context, S.importFailed, Toast.LENGTH_SHORT).show()
    }
}
