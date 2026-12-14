package org.medhatk.vela.ui.standby

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medhatk.vela.domain.ClockFormatMode
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

class StandbyHelpersTest {

    @Test
    fun burnInOffset_staysBoundedAndMovesAcrossOneHour() {
        val distinctPositions = (0L until 60L).map { minute ->
            val (x, y) = StandbyHelpers.burnInOffsetDp(minute)
            assertTrue(abs(x) <= StandbyHelpers.MAX_SHIFT_X_DP + 0.01f)
            assertTrue(abs(y) <= StandbyHelpers.MAX_SHIFT_Y_DP + 0.01f)
            "${x.toInt()},${y.toInt()}"
        }.toSet()

        // Over 60 minutes on a charger, content visits dozens of distinct positions to prevent burn-in.
        assertTrue(distinctPositions.size >= 40)
    }

    @Test
    fun formatClock_respects12Hour24HourAndSystemModes() {
        // 2026-12-14 15:05:00 UTC
        val epochMs = 1_797_260_700_000L
        val utc = TimeZone.getTimeZone("UTC")

        assertEquals(
            "15:05",
            StandbyHelpers.formatClock(epochMs, ClockFormatMode.HOUR_24, systemIs24Hour = false, Locale.US, utc),
        )
        assertEquals(
            "3:05 PM",
            StandbyHelpers.formatClock(epochMs, ClockFormatMode.HOUR_12, systemIs24Hour = true, Locale.US, utc),
        )
        assertEquals(
            "15:05",
            StandbyHelpers.formatClock(epochMs, ClockFormatMode.SYSTEM, systemIs24Hour = true, Locale.US, utc),
        )
        assertEquals(
            "3:05 PM",
            StandbyHelpers.formatClock(epochMs, ClockFormatMode.SYSTEM, systemIs24Hour = false, Locale.US, utc),
        )
    }

    @Test
    fun brightnessPolicyAndMinuteTick_returnLowPowerValues() {
        assertTrue(
            StandbyHelpers.targetWindowBrightness(lowPowerMode = true) <
                StandbyHelpers.targetWindowBrightness(lowPowerMode = false),
        )
        assertEquals(45_050L, StandbyHelpers.millisUntilNextMinute(15_000L))
    }
}
