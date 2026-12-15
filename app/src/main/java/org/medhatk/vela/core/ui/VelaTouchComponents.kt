package org.medhatk.vela.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.core.theme.VelaTheme

private const val PRESS_DOWN_DURATION_MS = 75

/**
 * iOS-style two-phase GPU tactile press feedback: instantaneous press-down (`75 ms` to `0.96`)
 * paired with a snappy spring rebound on release, respecting Reduce Motion.
 */
fun Modifier.velaPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = VelaTheme.reduceMotion
    val spec = if (pressed || reduceMotion) {
        tween(
            durationMillis = VelaMotionTokens.durationMillis(PRESS_DOWN_DURATION_MS, reduceMotion),
            easing = VelaMotionTokens.EaseOut,
        )
    } else {
        VelaMotionTokens.iosPressSpring()
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spec,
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
    val reduceMotion = VelaTheme.reduceMotion
    val haloColor = if (theme.isDark) Color.White else theme.ink.selectionEdge
    val intensity by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = VelaMotionTokens.durationMillis(140, true), easing = VelaMotionTokens.EaseOut)
        } else {
            VelaMotionTokens.fluidSpring(stiffness = 460f)
        },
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

private data class TouchPillDimensions(
    val corner: Dp,
    val minW: Dp,
    val minH: Dp,
    val hPad: Dp,
    val vPad: Dp,
    val gap: Dp,
    val glyphSize: Dp,
)

private fun touchPillDimensions(compact: Boolean): TouchPillDimensions = if (compact) {
    TouchPillDimensions(17.dp, 40.dp, 34.dp, 12.dp, 6.dp, 6.dp, 16.dp)
} else {
    TouchPillDimensions(22.dp, 48.dp, 46.dp, 16.dp, 10.dp, 8.dp, 19.dp)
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
    compact: Boolean = false,
) {
    val theme = VelaTheme.spec
    val dims = touchPillDimensions(compact)
    val shape = RoundedCornerShape(dims.corner)
    val interaction = remember { MutableInteractionSource() }
    val bg = if (primary) theme.ink.pillFill else theme.surface.panel.copy(alpha = 0.68f)
    val fg = if (primary) theme.ink.pillInk else theme.ink.textPrimary

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = dims.minW, minHeight = dims.minH)
            .velaPressScale(interaction)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
            }
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = dims.hPad, vertical = dims.vPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dims.gap),
    ) {
        if (glyph != null) {
            VelaGlyphBadge(glyph = glyph, size = dims.glyphSize, tint = fg)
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
    compact: Boolean = false,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = if (compact) 36.dp else 48.dp, minHeight = if (compact) 34.dp else 46.dp)
            .velaPressScale(interaction)
            .semantics(mergeDescendants = true) {
                contentDescription = contentDesc
                role = Role.Button
            }
            .clip(shape)
            .background(theme.surface.panel.copy(alpha = 0.65f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 6.dp else 10.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        VelaGlyphBadge(glyph = glyph, size = if (compact) 17.dp else 21.dp, tint = theme.ink.textPrimary)
    }
}

/**
 * RTL-safe compact horizontal slider for volume and brightness controls.
 */
@Composable
fun VelaControlSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    trackColor: Color,
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(valueRange, isRtl) {
                detectTapGestures { offset ->
                    val raw = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val f = if (isRtl) 1f - raw else raw
                    onValueChange(valueRange.start + f * span)
                }
            }
            .pointerInput(valueRange, isRtl) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val raw = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val f = if (isRtl) 1f - raw else raw
                    onValueChange(valueRange.start + f * span)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackHeight = 6.dp
        val thumbSize = 16.dp
        val usableWidth = (maxWidth - thumbSize).coerceAtLeast(1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(trackColor),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = fraction.coerceAtLeast(0.02f))
                .height(trackHeight)
                .clip(CircleShape)
                .background(activeColor),
        )
        Box(
            modifier = Modifier
                .padding(start = usableWidth * fraction)
                .size(thumbSize)
                .clip(CircleShape)
                .background(activeColor),
        )
    }
}
