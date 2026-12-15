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
 * Multi-touch PSP layout featuring independently customizable D-Pad and left analog nub,
 * L/R triggers, 4-button face cluster (mapped to RetroPad X/Y/A/B), and SELECT/START.
 */
@Composable
internal fun BoxScope.PspTouchControls(
    input: TouchGamepadInput,
    editState: TouchOverlayEditState,
) {
    EditableControlSlot(
        TouchControlSlot.LEFT_TRIGGER,
        editState,
        Modifier.align(Alignment.TopStart).padding(top = 6.dp),
    ) {
        HoldPillButton("L", KeyEvent.KEYCODE_BUTTON_L1, width = 86.dp, onKeyEvent = input.onKeyEvent)
    }
    EditableControlSlot(
        TouchControlSlot.RIGHT_TRIGGER,
        editState,
        Modifier.align(Alignment.TopEnd).padding(top = 6.dp),
    ) {
        HoldPillButton("R", KeyEvent.KEYCODE_BUTTON_R1, width = 86.dp, onKeyEvent = input.onKeyEvent)
    }
    EditableControlSlot(
        TouchControlSlot.DPAD,
        editState,
        Modifier.align(Alignment.BottomStart).padding(bottom = 138.dp),
    ) {
        TouchDpad(onAxisChange = input.onDpadAxis, sizeDp = 118.dp)
    }
    EditableControlSlot(
        TouchControlSlot.ANALOG,
        editState,
        Modifier.align(Alignment.BottomStart).padding(bottom = 10.dp),
    ) {
        VirtualAnalogStick(onAxisChange = input.onAnalogLeft, ringSize = 118.dp)
    }
    EditableControlSlot(
        TouchControlSlot.FACE_BUTTONS,
        editState,
        Modifier.align(Alignment.BottomEnd).padding(bottom = 18.dp),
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
