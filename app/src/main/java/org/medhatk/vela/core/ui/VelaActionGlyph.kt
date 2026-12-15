package org.medhatk.vela.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.medhatk.vela.core.theme.VelaTheme

enum class VelaActionGlyph {
    CONFIRM,
    BACK,
    CLOSE,
    OPTIONS,
    CATEGORIES,
    SEARCH,
    SETTINGS,
    THEMES,
    VELA_MARK,
}

/**
 * Clean Material Rounded icon matching Vela's soft geometric typography and frameless aesthetic.
 * [VelaActionGlyph.VELA_MARK] renders Vela's bespoke geometric sail emblem.
 */
@Composable
fun VelaGlyphBadge(
    glyph: VelaActionGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = VelaTheme.spec.ink.textPrimary,
) {
    if (glyph == VelaActionGlyph.VELA_MARK) {
        VelaBrandMark(modifier = modifier, size = size, tint = tint)
    } else if (!ControllerPromptGlyph(glyph = glyph, size = size, modifier = modifier)) {
        Icon(
            imageVector = glyph.toRoundedVector(),
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}

@Composable
private fun VelaBrandMark(
    modifier: Modifier,
    size: Dp,
    tint: Color,
) {
    val theme = VelaTheme.spec
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(theme.ink.accent.copy(alpha = if (theme.isDark) 0.22f else 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.58f)) {
            drawVelaSail(tint)
        }
    }
}

@Composable
fun VelaKeyCap(
    label: String,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(theme.surface.panel.copy(alpha = 0.78f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.badge,
        )
    }
}

@Composable
fun VelaActionHint(
    glyph: VelaActionGlyph,
    label: String,
    modifier: Modifier = Modifier,
) {
    val tint = VelaTheme.spec.ink.textSecondary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        VelaGlyphBadge(glyph = glyph, size = 18.dp, tint = tint)
        Text(
            text = label,
            color = tint,
            style = VelaTheme.typography.label,
        )
    }
}

private fun VelaActionGlyph.toRoundedVector(): ImageVector = when (this) {
    VelaActionGlyph.CONFIRM -> Icons.Rounded.Check
    VelaActionGlyph.BACK -> Icons.AutoMirrored.Rounded.ArrowBack
    VelaActionGlyph.CLOSE -> Icons.Rounded.Close
    VelaActionGlyph.OPTIONS -> Icons.Rounded.MoreHoriz
    VelaActionGlyph.CATEGORIES -> Icons.Rounded.FolderOpen
    VelaActionGlyph.SEARCH -> Icons.Rounded.Search
    VelaActionGlyph.SETTINGS -> Icons.Rounded.Settings
    VelaActionGlyph.THEMES, VelaActionGlyph.VELA_MARK -> Icons.Rounded.Palette
}

internal fun DrawScope.drawVelaSail(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.18f, size.height * 0.16f)
        lineTo(size.width * 0.36f, size.height * 0.16f)
        lineTo(size.width * 0.50f, size.height * 0.66f)
        lineTo(size.width * 0.64f, size.height * 0.16f)
        lineTo(size.width * 0.82f, size.height * 0.16f)
        lineTo(size.width * 0.56f, size.height * 0.86f)
        lineTo(size.width * 0.44f, size.height * 0.86f)
        close()
    }
    drawPath(path = path, color = color)
}
