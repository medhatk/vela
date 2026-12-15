package org.medhatk.vela.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme

private const val PRESS_SCALE_DURATION_MS = 95

/**
 * Instant GPU-only tactile press feedback (`scale(0.97)` on pointer-down),
 * skipping layout/recomposition and respecting Reduce Motion.
 */
fun Modifier.velaPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = VelaTheme.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = PRESS_SCALE_DURATION_MS, easing = VelaMotionTokens.EaseOut),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Soft, frameless white luminous halo drawn behind cards for a calm floating aesthetic.
 * Focused cards receive a gentle multi-ring aura; unfocused cards keep a whisper-soft edge glow.
 */
fun Modifier.velaCardHalo(
    focused: Boolean,
    cornerRadius: Dp = 16.dp,
): Modifier = composed {
    val theme = VelaTheme.spec
    val haloColor = if (theme.isDark) Color.White else theme.ink.selectionEdge
    val intensity by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(
            durationMillis = VelaMotionTokens.durationMillis(180, VelaTheme.reduceMotion),
            easing = VelaMotionTokens.EaseOut,
        ),
        label = "cardHalo",
    )
    this.drawBehind {
        val baseRadius = cornerRadius.toPx()
        val rings = listOf(
            Triple(7.dp.toPx(), 0.055f, 0.015f),
            Triple(3.5.dp.toPx(), 0.105f, 0.030f),
            Triple(1.2.dp.toPx(), 0.19f, 0.060f),
        )
        rings.forEach { (spread, focusedAlpha, idleAlpha) ->
            val alpha = idleAlpha + (focusedAlpha - idleAlpha) * intensity
            val expand = spread * (0.45f + 0.55f * intensity)
            drawRoundRect(
                color = haloColor.copy(alpha = alpha),
                topLeft = Offset(-expand, -expand),
                size = Size(size.width + expand * 2f, size.height + expand * 2f),
                cornerRadius = CornerRadius(baseRadius + expand),
            )
        }
    }
}

/**
 * Generous >=46dp touch-friendly action pill that works equally well for thumbs and gamepad hints.
 */
@Composable
fun VelaTouchPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: VelaActionGlyph? = null,
    primary: Boolean = false,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val bg = if (primary) theme.ink.pillFill else theme.surface.panel.copy(alpha = 0.68f)
    val fg = if (primary) theme.ink.pillInk else theme.ink.textPrimary

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 46.dp)
            .velaPressScale(interaction)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
            }
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (glyph != null) {
            VelaGlyphBadge(glyph = glyph, size = 19.dp, tint = fg)
        }
        Text(
            text = label,
            color = fg,
            style = VelaTheme.typography.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Square/rounded >=48x46dp icon button for top-bar utilities (Search, Settings, Back).
 */
@Composable
fun VelaIconPillButton(
    glyph: VelaActionGlyph,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 46.dp)
            .velaPressScale(interaction)
            .semantics(mergeDescendants = true) {
                contentDescription = contentDesc
                role = Role.Button
            }
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.65f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        VelaGlyphBadge(glyph = glyph, size = 21.dp, tint = theme.ink.textPrimary)
    }
}
