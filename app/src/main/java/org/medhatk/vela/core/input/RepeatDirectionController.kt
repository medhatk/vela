package org.medhatk.vela.core.input

/**
 * Hold-to-repeat direction timer matching PSP5-REMAKE step_input() timings:
 * - Immediate emit on new direction press (isRepeat = false)
 * - 320 ms initial delay
 * - 85 ms interval during first 1.2 s held
 * - 45 ms accelerated interval after 1.2 s held
 */
class RepeatDirectionController {

    private var activeDirection: VelaAction.Direction? = null
    private var heldMillis: Long = 0L
    private var timerMillis: Long = 0L

    fun update(direction: VelaAction.Direction?, dtMillis: Long): VelaAction.Move? = when {
        direction == null -> {
            reset()
            null
        }

        direction != activeDirection -> {
            activeDirection = direction
            heldMillis = 0L
            timerMillis = INITIAL_DELAY_MS
            VelaAction.Move(direction = direction, isRepeat = false)
        }

        else -> advanceHeld(direction, dtMillis.coerceAtLeast(0L))
    }

    fun reset() {
        activeDirection = null
        heldMillis = 0L
        timerMillis = 0L
    }

    private fun advanceHeld(direction: VelaAction.Direction, dtMillis: Long): VelaAction.Move? {
        heldMillis += dtMillis
        timerMillis -= dtMillis
        if (timerMillis > 0L) return null

        val interval = if (heldMillis > FAST_THRESHOLD_MS) FAST_INTERVAL_MS else NORMAL_INTERVAL_MS
        timerMillis += interval
        return VelaAction.Move(direction = direction, isRepeat = true)
    }

    companion object {
        const val INITIAL_DELAY_MS = 320L
        const val NORMAL_INTERVAL_MS = 85L
        const val FAST_INTERVAL_MS = 45L
        const val FAST_THRESHOLD_MS = 1_200L
    }
}
