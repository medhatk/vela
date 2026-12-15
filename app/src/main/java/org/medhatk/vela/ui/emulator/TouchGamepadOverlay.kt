package org.medhatk.vela.ui.emulator

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medhatk.vela.R
import org.medhatk.vela.emulation.ControllerLayoutType
import org.medhatk.vela.emulation.TouchControlSlot
import kotlin.math.abs

private const val DPAD_DEADZONE = 0.24f

internal data class TouchGamepadInput(
    val onKeyEvent: (action: Int, keyCode: Int) -> Unit,
    val onDpadAxis: (x: Float, y: Float) -> Unit,
    val onAnalogLeft: (x: Float, y: Float) -> Unit,
    val onAnalogRight: (x: Float, y: Float) -> Unit,
)

@Composable
internal fun TouchGamepadOverlay(
    layout: ControllerLayoutType,
    showControls: Boolean,
    input: TouchGamepadInput,
    editState: TouchOverlayEditState,
    onOpenMenu: () -> Unit,
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val resolvedEdit = editState.copy(containerSizePx = containerSize)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        if (resolvedEdit.isEditMode) {
            TouchLayoutEditorBar(
                editState = resolvedEdit,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        } else {
            MenuPillButton(
                onClick = onOpenMenu,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
        if (showControls || resolvedEdit.isEditMode) {
            when (layout) {
                ControllerLayoutType.DUAL_SHOULDER_4FACE -> Ps1TouchControls(input = input, editState = resolvedEdit)
                ControllerLayoutType.N64_ANALOG_C_CLUSTER -> N64TouchControls(input = input, editState = resolvedEdit)
                ControllerLayoutType.GBA_SHOULDER_2FACE -> GbaTouchControls(input = input, editState = resolvedEdit)
                ControllerLayoutType.PSP_ANALOG_DPAD_4FACE -> PspTouchControls(input = input, editState = resolvedEdit)
                ControllerLayoutType.SNES_SHOULDER_4FACE -> SnesTouchControls(input = input, editState = resolvedEdit)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Ps1TouchControls(
    input: TouchGamepadInput,
    editState: TouchOverlayEditState,
) {
    EditableControlSlot(TouchControlSlot.LEFT_TRIGGER, editState, Modifier.align(Alignment.TopStart)) {
        ShoulderCluster("L2", KeyEvent.KEYCODE_BUTTON_L2, "L1", KeyEvent.KEYCODE_BUTTON_L1, input.onKeyEvent)
    }
    EditableControlSlot(TouchControlSlot.RIGHT_TRIGGER, editState, Modifier.align(Alignment.TopEnd)) {
        ShoulderCluster("R2", KeyEvent.KEYCODE_BUTTON_R2, "R1", KeyEvent.KEYCODE_BUTTON_R1, input.onKeyEvent)
    }
    EditableControlSlot(
        TouchControlSlot.DPAD,
        editState,
        Modifier.align(Alignment.BottomStart).padding(bottom = 14.dp),
    ) {
        TouchDpad(onAxisChange = input.onDpadAxis)
    }
    EditableControlSlot(
        TouchControlSlot.FACE_BUTTONS,
        editState,
        Modifier.align(Alignment.BottomEnd).padding(bottom = 14.dp),
    ) {
        FaceButtonsCluster(onKeyEvent = input.onKeyEvent)
    }
    EditableControlSlot(
        TouchControlSlot.META_BAR,
        editState,
        Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
    ) {
        CenterMetaButtons(onKeyEvent = input.onKeyEvent)
    }
}

@Composable
private fun MenuPillButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 84.dp, minHeight = 42.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = if (pressed) 0.72f else 0.44f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .pointerInput(onClick) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                    pressed = false
                    onClick()
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.emu_menu_button),
            color = Color.White.copy(alpha = 0.90f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ShoulderCluster(
    topLabel: String,
    topKey: Int,
    bottomLabel: String,
    bottomKey: Int,
    onKeyEvent: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HoldPillButton(label = topLabel, keyCode = topKey, width = 78.dp, onKeyEvent = onKeyEvent)
        HoldPillButton(label = bottomLabel, keyCode = bottomKey, width = 78.dp, onKeyEvent = onKeyEvent)
    }
}

@Composable
internal fun TouchDpad(
    onAxisChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 156.dp,
) {
    var activeDir by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.34f))
            .border(1.5.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (size.width / 2f).coerceAtLeast(1f)
                    activeDir = computeDpadVector(down.position, center, radius)
                    onAxisChange(activeDir.x, activeDir.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active == null) break
                        active.consume()
                        activeDir = computeDpadVector(active.position, center, radius)
                        onAxisChange(activeDir.x, activeDir.y)
                    }
                    activeDir = Offset.Zero
                    onAxisChange(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        DpadVisualCross(activeDir = activeDir, crossSize = sizeDp * 0.84f)
    }
}

@Composable
private fun DpadVisualCross(activeDir: Offset, crossSize: Dp) {
    val activeBg = Color.White.copy(alpha = 0.42f)
    val idleBg = Color.White.copy(alpha = 0.14f)
    val armSize = (crossSize * 0.32f).coerceAtLeast(32.dp)
    val arms = listOf(
        Triple("▲", activeDir.y < -0.5f, Alignment.TopCenter),
        Triple("▼", activeDir.y > 0.5f, Alignment.BottomCenter),
        Triple("◀", activeDir.x < -0.5f, Alignment.CenterStart),
        Triple("▶", activeDir.x > 0.5f, Alignment.CenterEnd),
    )
    Box(modifier = Modifier.size(crossSize)) {
        arms.forEach { (label, lit, alignment) ->
            Box(
                modifier = Modifier
                    .align(alignment)
                    .size(armSize)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (lit) activeBg else idleBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = label, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            }
        }
    }
}

@Composable
internal fun FaceButtonsCluster(
    onKeyEvent: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // LibretroDroid maps Android KEYCODE_BUTTON_{X,Y,A,B} directly to RetroPad {X(North),Y(West),A(East),B(South)}.
    Box(modifier = modifier.size(164.dp)) {
        HoldCircleButton("X", KeyEvent.KEYCODE_BUTTON_X, onKeyEvent, Modifier.align(Alignment.TopCenter))
        HoldCircleButton("Y", KeyEvent.KEYCODE_BUTTON_Y, onKeyEvent, Modifier.align(Alignment.CenterStart))
        HoldCircleButton("A", KeyEvent.KEYCODE_BUTTON_A, onKeyEvent, Modifier.align(Alignment.CenterEnd))
        HoldCircleButton("B", KeyEvent.KEYCODE_BUTTON_B, onKeyEvent, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun CenterMetaButtons(
    onKeyEvent: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HoldPillButton("SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, width = 84.dp, onKeyEvent = onKeyEvent)
        HoldPillButton("START", KeyEvent.KEYCODE_BUTTON_START, width = 84.dp, onKeyEvent = onKeyEvent)
    }
}

@Composable
internal fun HoldCircleButton(
    label: String,
    keyCode: Int,
    onKeyEvent: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (pressed) Color.White.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.42f))
            .border(1.5.dp, Color.White.copy(alpha = if (pressed) 0.85f else 0.34f), CircleShape)
            .pointerInput(keyCode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onKeyEvent(KeyEvent.ACTION_DOWN, keyCode)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    pressed = false
                    onKeyEvent(KeyEvent.ACTION_UP, keyCode)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun HoldPillButton(
    label: String,
    keyCode: Int,
    width: Dp,
    onKeyEvent: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = width, minHeight = 44.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = if (pressed) 0.85f else 0.30f), RoundedCornerShape(18.dp))
            .pointerInput(keyCode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onKeyEvent(KeyEvent.ACTION_DOWN, keyCode)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    pressed = false
                    onKeyEvent(KeyEvent.ACTION_UP, keyCode)
                }
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun computeDpadVector(pos: Offset, center: Offset, radius: Float): Offset {
    val nx = ((pos.x - center.x) / radius).coerceIn(-1f, 1f)
    val ny = ((pos.y - center.y) / radius).coerceIn(-1f, 1f)
    val x = when {
        abs(nx) < DPAD_DEADZONE -> 0f
        nx > 0f -> 1f
        else -> -1f
    }
    val y = when {
        abs(ny) < DPAD_DEADZONE -> 0f
        ny > 0f -> 1f
        else -> -1f
    }
    return Offset(x, y)
}
