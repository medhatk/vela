package org.medhatk.vela.ui.emulator

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medhatk.vela.emulation.TouchControlSlot
import kotlin.math.hypot

/**
 * Multi-touch N64 gamepad overlay featuring a smooth GPU-translated analog stick
 * (with optional D-pad mode toggle), L/Z/R triggers, C-button cluster, A/B, and START.
 */
@Composable
internal fun BoxScope.N64TouchControls(
    input: TouchGamepadInput,
    editState: TouchOverlayEditState,
) {
    var dpadMode by remember { mutableStateOf(false) }

    EditableControlSlot(TouchControlSlot.LEFT_TRIGGER, editState, Modifier.align(Alignment.TopStart)) {
        N64LeftTriggers(onKeyEvent = input.onKeyEvent)
    }
    EditableControlSlot(
        TouchControlSlot.RIGHT_TRIGGER,
        editState,
        Modifier.align(Alignment.TopEnd).padding(top = 6.dp),
    ) {
        HoldPillButton("R", KeyEvent.KEYCODE_BUTTON_R1, width = 82.dp, onKeyEvent = input.onKeyEvent)
    }
    EditableControlSlot(
        if (dpadMode) TouchControlSlot.DPAD else TouchControlSlot.ANALOG,
        editState,
        Modifier.align(Alignment.BottomStart).padding(bottom = 14.dp),
    ) {
        if (dpadMode) {
            TouchDpad(onAxisChange = input.onDpadAxis)
        } else {
            VirtualAnalogStick(onAxisChange = input.onAnalogLeft)
        }
    }
    EditableControlSlot(
        TouchControlSlot.C_BUTTONS,
        editState,
        Modifier.align(Alignment.BottomEnd).padding(bottom = 92.dp, end = 6.dp),
    ) {
        N64CButtonsPad(onAnalogRight = input.onAnalogRight)
    }
    EditableControlSlot(
        TouchControlSlot.FACE_BUTTONS,
        editState,
        Modifier.align(Alignment.BottomEnd).padding(bottom = 14.dp),
    ) {
        // Mupen64Plus-Next maps N64 B -> RetroPad Y (KEYCODE_BUTTON_Y) and N64 A -> RetroPad B (KEYCODE_BUTTON_B).
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HoldCircleButton("B", KeyEvent.KEYCODE_BUTTON_Y, input.onKeyEvent)
            HoldCircleButton("A", KeyEvent.KEYCODE_BUTTON_B, input.onKeyEvent)
        }
    }
    EditableControlSlot(
        TouchControlSlot.META_BAR,
        editState,
        Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
    ) {
        N64BottomCenterBar(
            dpadMode = dpadMode,
            onToggleDpadMode = {
                input.onAnalogLeft(0f, 0f)
                input.onDpadAxis(0f, 0f)
                dpadMode = !dpadMode
            },
            onKeyEvent = input.onKeyEvent,
        )
    }
}

@Composable
private fun N64LeftTriggers(onKeyEvent: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HoldPillButton("Z", KeyEvent.KEYCODE_BUTTON_L2, width = 82.dp, onKeyEvent = onKeyEvent)
        HoldPillButton("L", KeyEvent.KEYCODE_BUTTON_L1, width = 82.dp, onKeyEvent = onKeyEvent)
    }
}

@Composable
internal fun VirtualAnalogStick(
    onAxisChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    ringSize: Dp = 156.dp,
) {
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }
    val knobSize = (ringSize * 0.37f).coerceAtLeast(44.dp)

    Box(
        modifier = modifier
            .size(ringSize)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.36f))
            .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.width * 0.34f).coerceAtLeast(1f)
                    val initial = clampAnalogOffset(down.position - center, maxRadius)
                    thumbOffset = initial
                    onAxisChange(initial.x / maxRadius, initial.y / maxRadius)
                    while (true) {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.pressed } ?: break
                        active.consume()
                        val clamped = clampAnalogOffset(active.position - center, maxRadius)
                        thumbOffset = clamped
                        onAxisChange(clamped.x / maxRadius, clamped.y / maxRadius)
                    }
                    thumbOffset = Offset.Zero
                    onAxisChange(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .graphicsLayer {
                    translationX = thumbOffset.x
                    translationY = thumbOffset.y
                }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.32f))
                .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape),
        )
    }
}

@Composable
private fun N64CButtonsPad(onAnalogRight: (Float, Float) -> Unit) {
    Box(modifier = Modifier.size(126.dp)) {
        HoldAxisButton("C▲", 0f, -1f, onAnalogRight, Modifier.align(Alignment.TopCenter))
        HoldAxisButton("C◀", -1f, 0f, onAnalogRight, Modifier.align(Alignment.CenterStart))
        HoldAxisButton("C▶", 1f, 0f, onAnalogRight, Modifier.align(Alignment.CenterEnd))
        HoldAxisButton("C▼", 0f, 1f, onAnalogRight, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun HoldAxisButton(
    label: String,
    axisX: Float,
    axisY: Float,
    onAxis: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (pressed) Color(0xFFE8B931).copy(alpha = 0.72f) else Color(0xFFE8B931).copy(alpha = 0.34f))
            .border(1.dp, Color(0xFFFFD866).copy(alpha = 0.70f), CircleShape)
            .pointerInput(axisX, axisY) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onAxis(axisX, axisY)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    pressed = false
                    onAxis(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun N64BottomCenterBar(
    dpadMode: Boolean,
    onToggleDpadMode: () -> Unit,
    onKeyEvent: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 76.dp, minHeight = 44.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                .clickable(onClick = onToggleDpadMode)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (dpadMode) "D-PAD" else "STICK",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        HoldPillButton("START", KeyEvent.KEYCODE_BUTTON_START, width = 88.dp, onKeyEvent = onKeyEvent)
    }
}

private fun clampAnalogOffset(delta: Offset, maxRadius: Float): Offset {
    val dist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
    return if (dist <= maxRadius || dist == 0f) {
        delta
    } else {
        val scale = maxRadius / dist
        Offset(delta.x * scale, delta.y * scale)
    }
}
