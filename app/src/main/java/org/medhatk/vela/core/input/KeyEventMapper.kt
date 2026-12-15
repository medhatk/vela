package org.medhatk.vela.core.input

import android.view.KeyEvent
import kotlin.math.abs

/**
 * Maps Android keycodes (D-pad, keyboard, gamepad, TV remote) and analog axes to [VelaAction].
 * Honors confirm/back swap (Cross/Circle style A/B inversion).
 */
object KeyEventMapper {

    /** Matches PSP5-REMAKE analog deadzone (<40 or >215 out of 0..255). */
    const val ANALOG_DEADZONE = 0.6875f

    private val DIRECTION_KEYS: Map<Int, VelaAction.Direction> = mapOf(
        KeyEvent.KEYCODE_DPAD_LEFT to VelaAction.Direction.LEFT,
        KeyEvent.KEYCODE_A to VelaAction.Direction.LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT to VelaAction.Direction.RIGHT,
        KeyEvent.KEYCODE_D to VelaAction.Direction.RIGHT,
        KeyEvent.KEYCODE_DPAD_UP to VelaAction.Direction.UP,
        KeyEvent.KEYCODE_W to VelaAction.Direction.UP,
        KeyEvent.KEYCODE_DPAD_DOWN to VelaAction.Direction.DOWN,
        KeyEvent.KEYCODE_S to VelaAction.Direction.DOWN,
    )

    private val STATIC_ACTIONS: Map<Int, VelaAction> = mapOf(
        KeyEvent.KEYCODE_DPAD_CENTER to VelaAction.Confirm,
        KeyEvent.KEYCODE_ENTER to VelaAction.Confirm,
        KeyEvent.KEYCODE_NUMPAD_ENTER to VelaAction.Confirm,
        KeyEvent.KEYCODE_BACK to VelaAction.Back,
        KeyEvent.KEYCODE_ESCAPE to VelaAction.Back,
        KeyEvent.KEYCODE_BUTTON_X to VelaAction.Options,
        KeyEvent.KEYCODE_MENU to VelaAction.Options,
        KeyEvent.KEYCODE_BUTTON_Y to VelaAction.Search,
        KeyEvent.KEYCODE_SEARCH to VelaAction.Search,
        KeyEvent.KEYCODE_BUTTON_L1 to VelaAction.TabPrev,
        KeyEvent.KEYCODE_LEFT_BRACKET to VelaAction.TabPrev,
        KeyEvent.KEYCODE_BUTTON_R1 to VelaAction.TabNext,
        KeyEvent.KEYCODE_RIGHT_BRACKET to VelaAction.TabNext,
        KeyEvent.KEYCODE_BUTTON_SELECT to VelaAction.Categories,
        KeyEvent.KEYCODE_BUTTON_START to VelaAction.QuickSettings,
        KeyEvent.KEYCODE_BUTTON_MODE to VelaAction.ControlCenter,
    )

    fun mapKeyCode(
        keyCode: Int,
        confirmSwapped: Boolean = false,
        isRepeat: Boolean = false,
    ): VelaAction? {
        DIRECTION_KEYS[keyCode]?.let { return VelaAction.Move(it, isRepeat) }
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> if (confirmSwapped) VelaAction.Back else VelaAction.Confirm
            KeyEvent.KEYCODE_BUTTON_B -> if (confirmSwapped) VelaAction.Confirm else VelaAction.Back
            else -> STATIC_ACTIONS[keyCode]
        }
    }

    fun mapAnalogAxis(axisX: Float, axisY: Float): VelaAction.Direction? {
        val absX = abs(axisX)
        val absY = abs(axisY)
        return when {
            absX < ANALOG_DEADZONE && absY < ANALOG_DEADZONE -> null
            absX >= absY -> if (axisX < 0f) VelaAction.Direction.LEFT else VelaAction.Direction.RIGHT
            else -> if (axisY < 0f) VelaAction.Direction.UP else VelaAction.Direction.DOWN
        }
    }
}
