package org.medhatk.vela.ui.emulator

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Multi-touch PSP layout featuring simultaneous D-Pad and left analog nub, L/R triggers,
 * 4-button face cluster (mapped to RetroPad X/Y/A/B), and SELECT/START.
 */
@Composable
internal fun BoxScope.PspTouchControls(input: TouchGamepadInput) {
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
    Column(
        modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TouchDpad(onAxisChange = input.onDpadAxis, sizeDp = 118.dp)
        VirtualAnalogStick(onAxisChange = input.onAnalogLeft, ringSize = 118.dp)
    }
    FaceButtonsCluster(
        onKeyEvent = input.onKeyEvent,
        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 18.dp),
    )
    Row(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HoldPillButton("SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, width = 84.dp, onKeyEvent = input.onKeyEvent)
        HoldPillButton("START", KeyEvent.KEYCODE_BUTTON_START, width = 84.dp, onKeyEvent = input.onKeyEvent)
    }
}
