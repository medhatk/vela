package org.medhatk.vela.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme

@Composable
internal fun CategoryAssignSheet(
    state: CategoryAssignState,
    onToggleCategory: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        CategoryAssignCard(
            state = state,
            onToggleCategory = onToggleCategory,
            onCreateAndAssign = onCreateAndAssign,
            modifier = Modifier
                .padding(20.dp)
                .widthIn(min = 280.dp, max = 400.dp)
                .clip(shape)
                .background(theme.surface.panelDeep.copy(alpha = 0.97f))
                .border(1.dp, theme.surface.borderHighlight, shape)
                .clickable(enabled = false) {}
                .padding(16.dp),
        )
    }
}

@Composable
private fun CategoryAssignCard(
    state: CategoryAssignState,
    onToggleCategory: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    var newCategoryName by remember { mutableStateOf("") }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.category_assign_title, state.targetApp.label),
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (state.categories.isEmpty()) {
            Text(
                text = stringResource(R.string.categories_empty_hint),
                color = theme.ink.textSecondary,
                style = VelaTheme.typography.body,
            )
        } else {
            LazyColumn(
                modifier = Modifier.heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(items = state.categories, key = { it.id }) { category ->
                    AssignRow(
                        name = category.name,
                        assigned = category.id in state.assignedCategoryIds,
                        onToggle = { onToggleCategory(category.id) },
                    )
                }
            }
        }
        InlineNameEditor(
            value = newCategoryName,
            placeholder = stringResource(R.string.category_new_hint),
            confirmLabel = stringResource(R.string.category_add),
            onValueChange = { newCategoryName = it },
            onConfirm = {
                if (newCategoryName.isNotBlank()) {
                    onCreateAndAssign(newCategoryName)
                    newCategoryName = ""
                }
            },
        )
    }
}

@Composable
private fun AssignRow(
    name: String,
    assigned: Boolean,
    onToggle: () -> Unit,
) {
    val theme = VelaTheme.spec
    val rowShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (assigned) theme.ink.selectionFill else theme.surface.panel)
            .border(1.dp, if (assigned) theme.ink.selectionEdge else theme.surface.border, rowShape)
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            color = if (assigned) theme.ink.selectionInk else theme.ink.textPrimary,
            style = VelaTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (assigned) "✓" else "+",
            color = if (assigned) theme.ink.ok else theme.ink.textSecondary,
            style = VelaTheme.typography.titleMedium,
        )
    }
}
