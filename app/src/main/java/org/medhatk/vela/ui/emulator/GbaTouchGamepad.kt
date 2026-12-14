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

/**
 * Clean, authentic multi-touch GBA layout: L/R triggers, D-Pad, angled B & A buttons, SELECT & START.
 */
@Composable
internal fun BoxScope.GbaTouchControls(input: TouchGamepadInput) {
    HoldPillButton(
        label = "L",
        keyCode = KeyEvent.KEYCODE_BUTTON_L1,
        width = 86.dp,
        onKeyEvent = input.onKeyEvent,
        modifier = Modifier.align(Alignment.TopStart).padding(top = 6.dp),
    )
    HoldPillButton(
        label = "R",
        keyCode = KeyEvent.KEYCODE_BUTTON_R1,
        width = 86.dp,
        onKeyEvent = input.onKeyEvent,
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp),
    )
    TouchDpad(
        onAxisChange = input.onDpadAxis,
        modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 18.dp),
    )
    Row(
        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 26.dp, end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HoldCircleButton(
            label = "B",
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            onKeyEvent = input.onKeyEvent,
            modifier = Modifier.padding(top = 24.dp),
        )
        HoldCircleButton(
            label = "A",
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            onKeyEvent = input.onKeyEvent,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
    Row(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HoldPillButton("SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, width = 84.dp, onKeyEvent = input.onKeyEvent)
        HoldPillButton("START", KeyEvent.KEYCODE_BUTTON_START, width = 84.dp, onKeyEvent = input.onKeyEvent)
    }
}
