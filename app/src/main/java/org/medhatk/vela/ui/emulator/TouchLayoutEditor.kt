package org.medhatk.vela.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaTouchPill
import org.medhatk.vela.emulation.ConsoleTouchLayout
import org.medhatk.vela.emulation.TouchControlSlot
import org.medhatk.vela.ui.media.TransportButton
import kotlin.math.roundToInt

internal data class TouchOverlayEditState(
    val layout: ConsoleTouchLayout = ConsoleTouchLayout(),
    val isEditMode: Boolean = false,
    val selectedSlot: TouchControlSlot = TouchControlSlot.DPAD,
    val containerSizePx: IntSize = IntSize.Zero,
    val onSelectSlot: (TouchControlSlot) -> Unit = {},
    val onDragSlot: (TouchControlSlot, Float, Float) -> Unit = { _, _, _ -> },
    val onAdjustScale: (Float) -> Unit = {},
    val onAdjustOpacity: (Float) -> Unit = {},
    val onResetLayout: () -> Unit = {},
    val onSaveLayout: () -> Unit = {},
)

/**
 * Wraps any touch control cluster so it applies its saved position, scale, and opacity
 * during gameplay, and becomes smoothly 1:1 draggable/selectable when layout edit mode is active.
 */
@Composable
internal fun EditableControlSlot(
    slot: TouchControlSlot,
    editState: TouchOverlayEditState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val placement = editState.layout.placementFor(slot)
    val isSelected = editState.isEditMode && editState.selectedSlot == slot
    val widthPx = editState.containerSizePx.width.coerceAtLeast(1).toFloat()
    val heightPx = editState.containerSizePx.height.coerceAtLeast(1).toFloat()
    val accent = VelaTheme.spec.ink.accent
    val frameShape = RoundedCornerShape(22.dp)

    val transformModifier = modifier.graphicsLayer {
        translationX = placement.offsetXFrac * widthPx
        translationY = placement.offsetYFrac * heightPx
        scaleX = placement.scale
        scaleY = placement.scale
        alpha = if (editState.isEditMode) editState.layout.opacity.coerceAtLeast(0.55f) else editState.layout.opacity
    }

    Box(modifier = transformModifier) {
        content()
        if (editState.isEditMode) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(frameShape)
                    .background(if (isSelected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                    .border(
                        width = if (isSelected) 2.5.dp else 1.2.dp,
                        color = if (isSelected) accent else Color.White.copy(alpha = 0.55f),
                        shape = frameShape,
                    )
                    .pointerInput(slot, widthPx, heightPx, placement.scale) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            editState.onSelectSlot(slot)
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.firstOrNull { it.pressed } ?: break
                                val delta = active.position - active.previousPosition
                                if (delta.x != 0f || delta.y != 0f) {
                                    active.consume()
                                    val dx = (delta.x * placement.scale) / widthPx
                                    val dy = (delta.y * placement.scale) / heightPx
                                    editState.onDragSlot(slot, dx, dy)
                                }
                            }
                        }
                    },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TouchLayoutEditorBar(
    editState: TouchOverlayEditState,
    modifier: Modifier = Modifier,
) {
    val theme = VelaTheme.spec
    val shape = RoundedCornerShape(18.dp)
    val selectedPlacement = editState.layout.placementFor(editState.selectedSlot)
    val scalePct = (selectedPlacement.scale * 100f).roundToInt()
    val opacityPct = (editState.layout.opacity * 100f).roundToInt()

    Column(
        modifier = modifier
            .clip(shape)
            .background(theme.surface.panelDeep.copy(alpha = 0.94f))
            .border(1.dp, theme.surface.borderHighlight, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(
                R.string.emu_layout_editor_status,
                editState.selectedSlot.displayLabel,
                scalePct,
                opacityPct,
            ),
            color = theme.ink.textPrimary,
            style = VelaTheme.typography.label,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransportButton(
                label = stringResource(R.string.emu_layout_size_down),
                onClick = { editState.onAdjustScale(-SCALE_STEP) },
            )
            TransportButton(
                label = stringResource(R.string.emu_layout_size_up),
                onClick = { editState.onAdjustScale(SCALE_STEP) },
            )
            TransportButton(
                label = stringResource(R.string.emu_layout_opacity_down),
                onClick = { editState.onAdjustOpacity(-OPACITY_STEP) },
            )
            TransportButton(
                label = stringResource(R.string.emu_layout_opacity_up),
                onClick = { editState.onAdjustOpacity(OPACITY_STEP) },
            )
            TransportButton(
                label = stringResource(R.string.emu_reset),
                onClick = editState.onResetLayout,
            )
            VelaTouchPill(
                label = stringResource(R.string.home_hint_done),
                glyph = VelaActionGlyph.CONFIRM,
                primary = true,
                onClick = editState.onSaveLayout,
            )
        }
    }
}

private const val SCALE_STEP = 0.10f
private const val OPACITY_STEP = 0.10f
