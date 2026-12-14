package org.medhatk.vela.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.domain.Category
import org.medhatk.vela.ui.media.TransportButton

@Composable
internal fun CategoryPickerSheet(
    state: CategoryPickerState,
    callbacks: CategoryPickerCallbacks,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(16.dp)
    var newName by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = callbacks.onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(min = 320.dp, max = 480.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.97f))
                .border(1.dp, theme.surface.borderHighlight, shape)
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.categories_title),
                    color = theme.ink.textPrimary,
                    style = VelaTheme.typography.titleLarge,
                )
                TransportButton(label = stringResource(R.string.media_close), onClick = callbacks.onDismiss)
            }
            CategoryPickerList(state = state, callbacks = callbacks)
            Spacer(modifier = Modifier.height(2.dp))
            InlineNameEditor(
                value = newName,
                placeholder = stringResource(R.string.category_new_hint),
                confirmLabel = stringResource(R.string.category_add),
                onValueChange = { newName = it },
                onConfirm = {
                    if (newName.isNotBlank()) {
                        callbacks.onCreateCategory(newName)
                        newName = ""
                    }
                },
            )
        }
    }
}

@Composable
private fun CategoryPickerList(
    state: CategoryPickerState,
    callbacks: CategoryPickerCallbacks,
) {
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.heightIn(max = 260.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "all") {
            CategoryRow(
                name = stringResource(R.string.category_all),
                count = state.totalCount,
                selected = state.activeCategoryId == null,
                onSelect = { callbacks.onSelectCategory(null) },
            )
        }
        items(items = state.categories, key = { it.id }) { category ->
            if (renamingId == category.id) {
                InlineNameEditor(
                    value = renameDraft,
                    placeholder = stringResource(R.string.category_rename_hint),
                    confirmLabel = stringResource(R.string.category_save),
                    onValueChange = { renameDraft = it },
                    onConfirm = {
                        callbacks.onRenameCategory(category.id, renameDraft)
                        renamingId = null
                    },
                )
            } else {
                ManageableCategoryRow(
                    category = category,
                    count = state.countsByCategoryId[category.id] ?: 0,
                    selected = state.activeCategoryId == category.id,
                    onSelect = { callbacks.onSelectCategory(category.id) },
                    onStartRename = {
                        renamingId = category.id
                        renameDraft = category.name
                    },
                    onPickBackground = { callbacks.onPickBackground(category.id) },
                    onDelete = { callbacks.onDeleteCategory(category.id) },
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    name: String,
    count: Int,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val theme = VelaTheme.spec
    val rowShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (selected) theme.ink.selectionFill else theme.surface.panel)
            .border(1.dp, if (selected) theme.ink.selectionEdge else theme.surface.border, rowShape)
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            color = if (selected) theme.ink.selectionInk else theme.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            color = theme.ink.textSecondary,
            style = VelaTheme.typography.label,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun ManageableCategoryRow(
    category: Category,
    count: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    onStartRename: () -> Unit,
    onPickBackground: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = VelaTheme.spec
    val rowShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (selected) theme.ink.selectionFill else theme.surface.panel)
            .border(1.dp, if (selected) theme.ink.selectionEdge else theme.surface.border, rowShape)
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                color = if (selected) theme.ink.selectionInk else theme.ink.textPrimary,
                style = VelaTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = if (category.backgroundUri != null) "$count · BG" else count.toString()
            Text(text = sub, color = theme.ink.textSecondary, style = VelaTheme.typography.label)
        }
        SmallActionChip(label = stringResource(R.string.category_bg), onClick = onPickBackground)
        SmallActionChip(label = stringResource(R.string.category_rename), onClick = onStartRename)
        SmallActionChip(label = stringResource(R.string.category_delete), isDanger = true, onClick = onDelete)
    }
}

@Composable
internal fun InlineNameEditor(
    value: String,
    placeholder: String,
    confirmLabel: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
) {
    val theme = VelaTheme.spec
    val fieldShape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(fieldShape)
                .background(theme.surface.panel)
                .border(1.dp, theme.surface.border, fieldShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (value.isEmpty()) {
                Text(text = placeholder, color = theme.ink.textMuted, style = VelaTheme.typography.body)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = VelaTheme.typography.body.copy(color = theme.ink.textPrimary),
                cursorBrush = SolidColor(theme.ink.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = confirmLabel,
            color = theme.ink.pillInk,
            style = VelaTheme.typography.label,
            modifier = Modifier
                .clip(fieldShape)
                .background(theme.ink.pillFill)
                .clickable(onClick = onConfirm)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    isDanger: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(6.dp)
    Text(
        text = label,
        color = if (isDanger) theme.ink.danger else theme.ink.textSecondary,
        style = VelaTheme.typography.badge,
        modifier = Modifier
            .clip(shape)
            .background(theme.surface.panelAlt)
            .border(1.dp, theme.surface.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    )
}
