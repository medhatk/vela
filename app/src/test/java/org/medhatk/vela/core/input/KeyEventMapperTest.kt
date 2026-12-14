package org.medhatk.vela.core.input

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyEventMapperTest {

    @Test
    fun confirmSwap_invertsGamepadAAndBWithoutAffectingDpadCenter() {
        assertEquals(VelaAction.Confirm, KeyEventMapper.mapKeyCode(KeyEvent.KEYCODE_BUTTON_A, confirmSwapped = false))
        assertEquals(VelaAction.Back, KeyEventMapper.mapKeyCode(KeyEvent.KEYCODE_BUTTON_B, confirmSwapped = false))

        assertEquals(VelaAction.Back, KeyEventMapper.mapKeyCode(KeyEvent.KEYCODE_BUTTON_A, confirmSwapped = true))
        assertEquals(VelaAction.Confirm, KeyEventMapper.mapKeyCode(KeyEvent.KEYCODE_BUTTON_B, confirmSwapped = true))
        assertEquals(
            VelaAction.Confirm,
            KeyEventMapper.mapKeyCode(KeyEvent.KEYCODE_DPAD_CENTER, confirmSwapped = true),
        )
    }

    @Test
    fun analogAxis_respectsDeadzoneAndDominantAxis() {
        assertNull(KeyEventMapper.mapAnalogAxis(0.5f, -0.5f))
        assertEquals(VelaAction.Direction.LEFT, KeyEventMapper.mapAnalogAxis(-0.85f, 0.2f))
        assertEquals(VelaAction.Direction.DOWN, KeyEventMapper.mapAnalogAxis(0.1f, 0.9f))
    }
}
