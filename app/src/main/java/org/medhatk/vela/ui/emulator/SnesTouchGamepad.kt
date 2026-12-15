package org.medhatk.vela.ui.emulator

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.medhatk.vela.emulation.TouchControlSlot

/**
 * Classic SNES multi-touch controller layout:
 * single L/R shoulder triggers, D-Pad, 4-button X/Y/A/B diamond, and Select/Start bar.
 * Every control cluster is wrapped in [EditableControlSlot] for custom layout editing.
 */
@Composable
internal fun BoxScope.SnesTouchControls(
    input: TouchGamepadInput,
    editState: TouchOverlayEditState,
) {
    EditableControlSlot(
        TouchControlSlot.LEFT_TRIGGER,
        editState,
        Modifier.align(Alignment.TopStart).padding(top = 6.dp),
    ) {
        HoldPillButton("L", KeyEvent.KEYCODE_BUTTON_L1, width = 88.dp, onKeyEvent = input.onKeyEvent)
    }
    EditableControlSlot(
        TouchControlSlot.RIGHT_TRIGGER,
        editState,
        Modifier.align(Alignment.TopEnd).padding(top = 6.dp),
    ) {
        HoldPillButton("R", KeyEvent.KEYCODE_BUTTON_R1, width = 88.dp, onKeyEvent = input.onKeyEvent)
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HoldPillButton("SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, width = 84.dp, onKeyEvent = input.onKeyEvent)
            HoldPillButton("START", KeyEvent.KEYCODE_BUTTON_START, width = 84.dp, onKeyEvent = input.onKeyEvent)
        }
    }
}
