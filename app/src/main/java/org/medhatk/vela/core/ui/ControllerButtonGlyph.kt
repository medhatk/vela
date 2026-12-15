@file:Suppress("MatchingDeclarationName")

package org.medhatk.vela.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medhatk.vela.core.input.ConnectedController
import org.medhatk.vela.core.input.ControllerFamily
import org.medhatk.vela.core.theme.VelaTheme

data class ControllerPromptContext(
    val controller: ConnectedController = ConnectedController(),
    val confirmSwapped: Boolean = false,
)

val LocalVelaController = compositionLocalOf { ControllerPromptContext() }

private enum class PlayStationSymbol { CROSS, CIRCLE, SQUARE, TRIANGLE }

/**
 * Renders the authentic hardware controller prompt glyph for [glyph] when a controller
 * (PlayStation, Xbox, Nintendo, or Generic BT/OTG/built-in handheld) is connected.
 * Returns `false` when touch-only or when the glyph has no controller button equivalent.
 */
@Composable
internal fun ControllerPromptGlyph(
    glyph: VelaActionGlyph,
    size: Dp,
    modifier: Modifier = Modifier,
): Boolean {
    val ctx = LocalVelaController.current
    val family = ctx.controller.family
    if (family == ControllerFamily.NONE || glyph == VelaActionGlyph.VELA_MARK || glyph == VelaActionGlyph.THEMES) {
        return false
    }
    if (family == ControllerFamily.PLAYSTATION) {
        PlayStationPrompt(glyph, ctx.confirmSwapped, size, modifier)
    } else {
        LabeledControllerPrompt(family, glyph, ctx.confirmSwapped, size, modifier)
    }
    return true
}

@Composable
private fun PlayStationPrompt(
    glyph: VelaActionGlyph,
    confirmSwapped: Boolean,
    size: Dp,
    modifier: Modifier,
) {
    val symbol = when (glyph) {
        VelaActionGlyph.CONFIRM -> if (confirmSwapped) PlayStationSymbol.CIRCLE else PlayStationSymbol.CROSS
        VelaActionGlyph.BACK, VelaActionGlyph.CLOSE ->
            if (confirmSwapped) PlayStationSymbol.CROSS else PlayStationSymbol.CIRCLE

        VelaActionGlyph.OPTIONS -> PlayStationSymbol.SQUARE
        VelaActionGlyph.SEARCH -> PlayStationSymbol.TRIANGLE
        else -> null
    }
    if (symbol != null) {
        PlayStationFaceBadge(symbol = symbol, size = size, modifier = modifier)
    } else {
        val label = if (glyph == VelaActionGlyph.CATEGORIES) "SHARE" else "OPT"
        ControllerPillCap(label = label, modifier = modifier)
    }
}

@Composable
private fun LabeledControllerPrompt(
    family: ControllerFamily,
    glyph: VelaActionGlyph,
    confirmSwapped: Boolean,
    size: Dp,
    modifier: Modifier,
) {
    val spec = promptBadgeSpec(family, glyph, confirmSwapped)
    if (spec.isPill) {
        ControllerPillCap(label = spec.label, modifier = modifier)
    } else {
        ControllerCircleCap(label = spec.label, accent = spec.accent, size = size, modifier = modifier)
    }
}

private data class PromptBadgeSpec(
    val label: String,
    val accent: Color,
    val isPill: Boolean = false,
)

private fun promptBadgeSpec(
    family: ControllerFamily,
    glyph: VelaActionGlyph,
    confirmSwapped: Boolean,
): PromptBadgeSpec = when (glyph) {
    VelaActionGlyph.CONFIRM -> if (confirmSwapped) PromptBadgeSpec("B", XBOX_RED) else PromptBadgeSpec("A", XBOX_GREEN)
    VelaActionGlyph.BACK, VelaActionGlyph.CLOSE ->
        if (confirmSwapped) PromptBadgeSpec("A", XBOX_GREEN) else PromptBadgeSpec("B", XBOX_RED)

    VelaActionGlyph.OPTIONS ->
        PromptBadgeSpec(if (family == ControllerFamily.NINTENDO) "Y" else "X", XBOX_BLUE)

    VelaActionGlyph.SEARCH ->
        PromptBadgeSpec(if (family == ControllerFamily.NINTENDO) "X" else "Y", XBOX_AMBER)

    else -> metaPromptSpec(family, glyph)
}

private fun metaPromptSpec(family: ControllerFamily, glyph: VelaActionGlyph): PromptBadgeSpec {
    val label = if (glyph == VelaActionGlyph.CATEGORIES) {
        when (family) {
            ControllerFamily.NINTENDO -> "−"
            ControllerFamily.XBOX -> "VIEW"
            else -> "SEL"
        }
    } else {
        when (family) {
            ControllerFamily.NINTENDO -> "+"
            ControllerFamily.XBOX -> "MENU"
            else -> "START"
        }
    }
    return PromptBadgeSpec(label, Color.White, isPill = true)
}

@Composable
private fun PlayStationFaceBadge(
    symbol: PlayStationSymbol,
    size: Dp,
    modifier: Modifier,
) {
    val badgeSize = size.coerceAtLeast(20.dp)
    val accent = when (symbol) {
        PlayStationSymbol.CROSS -> PS_CROSS_BLUE
        PlayStationSymbol.CIRCLE -> PS_CIRCLE_CORAL
        PlayStationSymbol.SQUARE -> PS_SQUARE_PINK
        PlayStationSymbol.TRIANGLE -> PS_TRIANGLE_TEAL
    }
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(badgeSize * 0.56f)) {
            drawPlayStationSymbol(symbol, accent)
        }
    }
}

@Composable
private fun ControllerCircleCap(
    label: String,
    accent: Color,
    size: Dp,
    modifier: Modifier,
) {
    val badgeSize = size.coerceAtLeast(20.dp)
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 12.sp,
        )
    }
}

@Composable
internal fun ControllerPillCap(
    label: String,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(theme.ink.accent.copy(alpha = 0.22f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = theme.ink.textPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
        )
    }
}

private fun DrawScope.drawPlayStationSymbol(symbol: PlayStationSymbol, color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.19f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val inset = size.minDimension * 0.12f
    when (symbol) {
        PlayStationSymbol.CROSS -> {
            drawLine(
                color = color,
                start = Offset(inset, inset),
                end = Offset(size.width - inset, size.height - inset),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = color,
                start = Offset(size.width - inset, inset),
                end = Offset(inset, size.height - inset),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }

        PlayStationSymbol.CIRCLE -> drawCircle(
            color = color,
            radius = (size.minDimension - inset * 2f) / 2f,
            style = stroke,
        )

        PlayStationSymbol.SQUARE -> drawRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            style = stroke,
        )

        PlayStationSymbol.TRIANGLE -> {
            val path = Path().apply {
                moveTo(size.width / 2f, inset)
                lineTo(size.width - inset, size.height - inset)
                lineTo(inset, size.height - inset)
                close()
            }
            drawPath(path = path, color = color, style = stroke)
        }
    }
}

private val PS_CROSS_BLUE = Color(0xFF7EB6FF)
private val PS_CIRCLE_CORAL = Color(0xFFFF7A8A)
private val PS_SQUARE_PINK = Color(0xFFE98BFF)
private val PS_TRIANGLE_TEAL = Color(0xFF4BE2B8)
private val XBOX_GREEN = Color(0xFF34D07C)
private val XBOX_RED = Color(0xFFFF6673)
private val XBOX_BLUE = Color(0xFF4CA3FF)
private val XBOX_AMBER = Color(0xFFFFC145)
