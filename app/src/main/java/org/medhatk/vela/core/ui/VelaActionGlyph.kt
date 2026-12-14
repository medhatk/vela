package org.medhatk.vela.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.medhatk.vela.core.theme.VelaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VelaActionGlyph {
    CONFIRM,
    BACK,
    OPTIONS,
    CATEGORIES,
    SEARCH,
    SETTINGS,
    VELA_MARK,
}

/**
 * Original Vela button badge drawn with pure vector strokes (no console-trademark shapes).
 */
@Composable
fun VelaGlyphBadge(
    glyph: VelaActionGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    val theme = VelaTheme.spec
    val plateColor = if (theme.isDark) theme.ink.textPrimary else theme.ink.pillFill
    val markColor = if (theme.isDark) theme.ink.textInverse else theme.ink.pillInk

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(plateColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            when (glyph) {
                VelaActionGlyph.CONFIRM -> drawConfirmCheck(markColor)
                VelaActionGlyph.BACK -> drawBackArrow(markColor)
                VelaActionGlyph.OPTIONS -> drawOptionsBars(markColor)
                VelaActionGlyph.CATEGORIES -> drawCategoriesFolder(markColor)
                VelaActionGlyph.SEARCH -> drawSearchLens(markColor)
                VelaActionGlyph.SETTINGS -> drawSettingsGear(markColor)
                VelaActionGlyph.VELA_MARK -> drawVelaSail(markColor)
            }
        }
    }
}

@Composable
fun VelaKeyCap(
    label: String,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val fill = if (theme.isDark) theme.ink.textPrimary else theme.surface.panel
    val textColor = if (theme.isDark) theme.ink.textInverse else theme.ink.textPrimary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(fill)
            .border(1.dp, theme.surface.border, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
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
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        VelaGlyphBadge(glyph = glyph)
        Text(
            text = label,
            color = VelaTheme.spec.ink.textSecondary,
            style = VelaTheme.typography.label,
        )
    }
}

private fun DrawScope.drawConfirmCheck(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(size.width * 0.16f, size.height * 0.54f)
        lineTo(size.width * 0.42f, size.height * 0.78f)
        lineTo(size.width * 0.86f, size.height * 0.26f)
    }
    drawPath(path = path, color = color, style = stroke)
}

private fun DrawScope.drawBackArrow(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(size.width * 0.42f, size.height * 0.24f)
        lineTo(size.width * 0.16f, size.height * 0.50f)
        lineTo(size.width * 0.42f, size.height * 0.76f)
        moveTo(size.width * 0.20f, size.height * 0.50f)
        lineTo(size.width * 0.84f, size.height * 0.50f)
    }
    drawPath(path = path, color = color, style = stroke)
}

private fun DrawScope.drawOptionsBars(color: Color) {
    val strokeW = size.minDimension * 0.16f
    val ys = listOf(0.26f, 0.50f, 0.74f)
    ys.forEach { frac ->
        drawLine(
            color = color,
            start = Offset(size.width * 0.16f, size.height * frac),
            end = Offset(size.width * 0.84f, size.height * frac),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSearchLens(color: Color) {
    val strokeW = size.minDimension * 0.17f
    val r = size.minDimension * 0.28f
    val c = Offset(size.width * 0.44f, size.height * 0.44f)
    drawCircle(color = color, radius = r, center = c, style = Stroke(width = strokeW))
    drawLine(
        color = color,
        start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
        end = Offset(size.width * 0.86f, size.height * 0.86f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawSettingsGear(color: Color) {
    val strokeW = size.minDimension * 0.14f
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val outer = size.minDimension * 0.44f
    val inner = size.minDimension * 0.26f
    drawCircle(color = color, radius = inner, center = center, style = Stroke(width = strokeW))
    repeat(6) { index ->
        val angle = (index * PI / 3.0).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner),
            end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCategoriesFolder(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(size.width * 0.14f, size.height * 0.28f)
        lineTo(size.width * 0.44f, size.height * 0.28f)
        lineTo(size.width * 0.54f, size.height * 0.38f)
        lineTo(size.width * 0.86f, size.height * 0.38f)
        lineTo(size.width * 0.86f, size.height * 0.78f)
        lineTo(size.width * 0.14f, size.height * 0.78f)
        close()
    }
    drawPath(path = path, color = color, style = stroke)
}

private fun DrawScope.drawVelaSail(color: Color) {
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
