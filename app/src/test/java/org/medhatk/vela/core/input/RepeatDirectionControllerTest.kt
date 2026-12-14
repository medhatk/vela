package org.medhatk.vela.core.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatDirectionControllerTest {

    @Test
    fun holdRepeat_firesImmediatelyThenDelays320msThenAcceleratesAfter1200ms() {
        val controller = RepeatDirectionController()

        val initial = controller.update(VelaAction.Direction.RIGHT, dtMillis = 16L)
        assertEquals(VelaAction.Direction.RIGHT, initial?.direction)
        assertFalse(initial!!.isRepeat)

        assertNull(controller.update(VelaAction.Direction.RIGHT, dtMillis = 300L))

        val firstRepeat = controller.update(VelaAction.Direction.RIGHT, dtMillis = 25L)
        assertTrue(firstRepeat!!.isRepeat)

        // Advance past 1.2s total held time so fast repeat (45ms) activates.
        repeat(12) {
            controller.update(VelaAction.Direction.RIGHT, dtMillis = 85L)
        }
        val fastRepeat = controller.update(VelaAction.Direction.RIGHT, dtMillis = 50L)
        assertTrue(fastRepeat!!.isRepeat)

        assertNull(controller.update(null, dtMillis = 16L))
        val freshAgain = controller.update(VelaAction.Direction.RIGHT, dtMillis = 16L)
        assertFalse(freshAgain!!.isRepeat)
    }
}
