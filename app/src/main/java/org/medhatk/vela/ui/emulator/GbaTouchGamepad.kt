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
 * Clean, authentic multi-touch GBA layout: L/R triggers, D-Pad, angled B & A buttons, SELECT & START.
 */
@Composable
internal fun BoxScope.GbaTouchControls(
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
        Modifier.align(Alignment.BottomStart).padding(bottom = 18.dp),
    ) {
        TouchDpad(onAxisChange = input.onDpadAxis)
    }
    EditableControlSlot(
        TouchControlSlot.FACE_BUTTONS,
        editState,
        Modifier.align(Alignment.BottomEnd).padding(bottom = 26.dp, end = 6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HoldCircleButton("B", KeyEvent.KEYCODE_BUTTON_B, input.onKeyEvent, Modifier.padding(top = 24.dp))
            HoldCircleButton("A", KeyEvent.KEYCODE_BUTTON_A, input.onKeyEvent, Modifier.padding(bottom = 24.dp))
        }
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
