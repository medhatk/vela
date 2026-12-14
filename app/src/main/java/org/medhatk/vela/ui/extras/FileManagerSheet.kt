package org.medhatk.vela.ui.extras

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.extras.SafConflictResolver
import org.medhatk.vela.extras.SafFileEntry
import org.medhatk.vela.extras.SafFileRepository
import org.medhatk.vela.ui.library.InlineNameEditor
import org.medhatk.vela.ui.media.TransportButton

@Composable
internal fun FileManagerSheet(
    treeUri: Uri,
    repository: SafFileRepository,
    onDismiss: () -> Unit,
) {
    val theme = VelaTheme.spec
    val scope = rememberCoroutineScope()
    val rootDocId = remember(treeUri) { DocumentsContract.getTreeDocumentId(treeUri) }
    val docStack = remember(treeUri) { mutableStateListOf(rootDocId) }
    var entries by remember { mutableStateOf<List<SafFileEntry>>(emptyList()) }
    var newFolderName by remember { mutableStateOf("") }
    var copyProgress by remember { mutableFloatStateOf(-1f) }
    var refreshNonce by remember { mutableStateOf(0) }

    val currentDocId = docStack.last()
    LaunchedEffect(treeUri, currentDocId, refreshNonce) {
        entries = repository.listChildren(treeUri, currentDocId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backdrop.top.copy(alpha = 0.97f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FileManagerTopBar(
            canGoUp = docStack.size > 1,
            onGoUp = { if (docStack.size > 1) docStack.removeAt(docStack.lastIndex) },
            onDismiss = onDismiss,
        )
        FileManagerControls(
            copyProgress = copyProgress,
            newFolderName = newFolderName,
            onFolderNameChange = { newFolderName = it },
            onCreateFolder = {
                scope.launch {
                    if (repository.createFolder(treeUri, currentDocId, newFolderName)) {
                        newFolderName = ""
                        refreshNonce++
                    }
                }
            },
        )
        FileManagerList(
            entries = entries,
            onOpenFolder = { docStack.add(it.documentId) },
            onDuplicate = { entry ->
                scope.launch {
                    copyProgress = 0f
                    repository.duplicateFile(treeUri, currentDocId, entry, entries.mapTo(HashSet()) { it.name }) {
                        copyProgress = it
                    }
                    copyProgress = -1f
                    refreshNonce++
                }
            },
            onDelete = { entry ->
                scope.launch { if (repository.deleteEntry(Uri.parse(entry.documentUri))) refreshNonce++ }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FileManagerControls(
    copyProgress: Float,
    newFolderName: String,
    onFolderNameChange: (String) -> Unit,
    onCreateFolder: () -> Unit,
) {
    if (copyProgress in 0f..0.99f) {
        LinearProgressIndicator(
            progress = { copyProgress },
            color = VelaTheme.spec.ink.accent,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    InlineNameEditor(
        value = newFolderName,
        placeholder = stringResource(R.string.files_new_folder_hint),
        confirmLabel = stringResource(R.string.category_add),
        onValueChange = onFolderNameChange,
        onConfirm = onCreateFolder,
    )
}

@Composable
private fun FileManagerTopBar(
    canGoUp: Boolean,
    onGoUp: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (canGoUp) {
                TransportButton(label = "↑", onClick = onGoUp)
            }
            Text(
                text = stringResource(R.string.files_title),
                color = VelaTheme.spec.ink.textPrimary,
                style = VelaTheme.typography.titleLarge,
            )
        }
        TransportButton(label = stringResource(R.string.media_close), onClick = onDismiss)
    }
}

@Composable
private fun FileManagerList(
    entries: List<SafFileEntry>,
    onOpenFolder: (SafFileEntry) -> Unit,
    onDuplicate: (SafFileEntry) -> Unit,
    onDelete: (SafFileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.files_empty),
                color = VelaTheme.spec.ink.textSecondary,
                style = VelaTheme.typography.body,
            )
        }
        return
    }
    LazyColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(entries, key = { it.documentId }) { entry ->
            FileEntryRow(
                entry = entry,
                onClick = { if (entry.isDirectory) onOpenFolder(entry) },
                onDuplicate = { onDuplicate(entry) },
                onDelete = { onDelete(entry) },
            )
        }
    }
}

@Composable
private fun FileEntryRow(
    entry: SafFileEntry,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surface.panel)
            .border(1.dp, theme.surface.border, shape)
            .clickable(enabled = entry.isDirectory, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (entry.isDirectory) "📁" else "📄",
            style = VelaTheme.typography.titleMedium,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                color = theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!entry.isDirectory) {
                Text(
                    text = SafConflictResolver.formatBytes(entry.sizeBytes),
                    color = theme.ink.textSecondary,
                    style = VelaTheme.typography.label,
                )
            }
        }
        if (!entry.isDirectory) {
            TransportButton(label = stringResource(R.string.files_copy), onClick = onDuplicate)
        }
        TransportButton(label = stringResource(R.string.category_delete), onClick = onDelete)
    }
}
