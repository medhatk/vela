package org.medhatk.vela.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.core.theme.VelaThemeSpec

@Composable
internal fun ThemeSwatchStrip(
    selectedThemeId: VelaThemeId,
    onSelectTheme: (VelaThemeId) -> Unit,
) {
    val stripState = rememberLazyListState()
    val themes = VelaThemeRegistry.all
    val selectedIndex = themes.indexOfFirst { it.id == selectedThemeId }.coerceAtLeast(0)

    LaunchedEffect(selectedIndex) {
        stripState.animateScrollToItem(selectedIndex)
    }

    LazyRow(
        state = stripState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = themes, key = { it.id.code }) { spec ->
            ThemeSwatchChip(
                spec = spec,
                selected = spec.id == selectedThemeId,
                onClick = { onSelectTheme(spec.id) },
            )
        }
    }
}

@Composable
private fun ThemeSwatchChip(
    spec: VelaThemeSpec,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val activeTheme = VelaTheme.spec
    val shape = RoundedCornerShape(10.dp)
    val borderColor = if (selected) activeTheme.ink.selectionEdge else activeTheme.surface.border
    val borderWidth = if (selected) 2.dp else 1.dp

    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) activeTheme.ink.selectionFill else activeTheme.surface.panel)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 22.dp, height = 14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.verticalGradient(listOf(spec.backdrop.top, spec.backdrop.bottom)))
                .border(1.dp, spec.ink.accent, RoundedCornerShape(4.dp)),
        )
        Text(
            text = spec.displayName,
            color = if (selected) activeTheme.ink.selectionInk else activeTheme.ink.textPrimary,
            style = VelaTheme.typography.label,
        )
    }
}
