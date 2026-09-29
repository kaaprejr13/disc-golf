package com.discgolf.ljubljana.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.discgolf.ljubljana.data.Fmt
import com.discgolf.ljubljana.data.S
import com.discgolf.ljubljana.data.TrashedItem
import com.discgolf.ljubljana.ui.components.DestructiveConfirmDialog
import com.discgolf.ljubljana.ui.components.ds.CardCaption
import com.discgolf.ljubljana.ui.components.ds.CardTitle
import com.discgolf.ljubljana.ui.components.ds.DgTopBar
import com.discgolf.ljubljana.ui.components.ds.DsCard
import com.discgolf.ljubljana.ui.components.ds.EmptyState
import com.discgolf.ljubljana.ui.components.ds.StickerBadge
import com.discgolf.ljubljana.ui.components.ds.StickerKind
import com.discgolf.ljubljana.ui.components.ds.TonalButton
import com.discgolf.ljubljana.ui.theme.AppIcons
import com.discgolf.ljubljana.ui.theme.Space
import com.discgolf.ljubljana.viewmodel.GameViewModel

// Settings › Trash: deleted players, rounds and courses, each restorable or deleted for good.

@Composable
fun TrashScreen(vm: GameViewModel) {
    val state by vm.state.collectAsState()
    // Purged tombstones stay stored for the merge but must not be listed again.
    val sortedTrash = remember(state.trash) { vm.visibleTrash().sortedByDescending { it.deletedAt } }
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DgTopBar(title = S.trash, subtitle = if (sortedTrash.isEmpty()) null else S.itemsInTrash(sortedTrash.size), onBack = vm::back)
        if (sortedTrash.isEmpty()) {
            EmptyState(AppIcons.EmptyTrash, S.trashIsEmpty, S.trashDescription, modifier = Modifier.padding(Space.l))
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = Space.l, end = Space.l, top = Space.s, bottom = Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                items(sortedTrash, key = { it.id }) { item -> TrashItemCard(item, vm) }
                item(key = "empty") {
                    TextButton(
                        onClick = { confirmEmpty = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Space.touchLarge),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(S.permanentlyDeleteAll, fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
    if (confirmEmpty) {
        DestructiveConfirmDialog(
            title = S.confirmEmptyTrashTitle, body = S.confirmEmptyTrashBody(sortedTrash.size),
            confirmLabel = S.deleteForever,
            onConfirm = { confirmEmpty = false; vm.emptyTrash() },
            onDismiss = { confirmEmpty = false },
        )
    }
}

@Composable
fun TrashItemCard(item: TrashedItem, vm: GameViewModel) {
    val icon = when (item.type) {
        "player" -> AppIcons.Person
        "game" -> AppIcons.Round
        "course" -> AppIcons.Course
        else -> AppIcons.Delete
    }
    val typeLabel = when (item.type) { "player" -> S.player; "game" -> S.game; "course" -> S.course; else -> item.type }
    val timeAgo = remember(item.deletedAt, S.lang) { Fmt.relativeTime(System.currentTimeMillis(), item.deletedAt).replaceFirstChar { it.titlecase() } }
    val label = remember(item, S.lang) { Fmt.trashLabel(item) }
    var confirmDelete by remember { mutableStateOf(false) }

    DsCard(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            StickerBadge(icon, StickerKind.NEUTRAL)
            Column(Modifier.weight(1f)) {
                CardTitle(label)
                CardCaption("$typeLabel · $timeAgo")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            TonalButton(S.restore, icon = AppIcons.Restore, onClick = { vm.restoreFromTrash(item.id) }, modifier = Modifier.weight(1f))
            TextButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.weight(1f).heightIn(min = Space.touch),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(S.delete, fontWeight = FontWeight.Bold) }
        }
    }
    if (confirmDelete) {
        DestructiveConfirmDialog(
            title = S.confirmDeleteForeverTitle, body = S.confirmDeleteForeverBody(label),
            confirmLabel = S.deleteForever,
            onConfirm = { confirmDelete = false; vm.permanentlyDelete(item.id) },
            onDismiss = { confirmDelete = false },
        )
    }
}
