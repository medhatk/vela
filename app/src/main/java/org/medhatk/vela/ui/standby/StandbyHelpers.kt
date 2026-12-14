package org.medhatk.vela.ui.standby

import org.medhatk.vela.domain.ClockFormatMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Standby Screen utilities for low-power clock/date formatting, minute-stepped
 * AMOLED burn-in protection drift, and in-app window brightness policy.
 */
object StandbyHelpers {

    const val MAX_SHIFT_X_DP = 22f
    const val MAX_SHIFT_Y_DP = 16f
    const val NORMAL_STANDBY_BRIGHTNESS = 0.18f
    const val LOW_POWER_STANDBY_BRIGHTNESS = 0.06f
    private const val MILLIS_PER_MINUTE = 60_000L
    private const val MINUTE_TICK_BUFFER_MS = 50L

    /**
     * Computes a smooth non-repeating drift offset (in dp) indexed by elapsed minutes
     * using irrational-ratio sinusoids so pixels never dwell in a fixed grid pattern.
     */
    fun burnInOffsetDp(minuteIndex: Long): Pair<Float, Float> {
        val m = minuteIndex.toDouble()
        val x = (sin(m * 2.0 * PI / 13.0) * MAX_SHIFT_X_DP).toFloat()
        val y = (cos(m * 2.0 * PI / 19.0) * MAX_SHIFT_Y_DP).toFloat()
        return x to y
    }

    fun targetWindowBrightness(lowPowerMode: Boolean): Float =
        if (lowPowerMode) LOW_POWER_STANDBY_BRIGHTNESS else NORMAL_STANDBY_BRIGHTNESS

    fun millisUntilNextMinute(nowMillis: Long): Long {
        val remainder = nowMillis % MILLIS_PER_MINUTE
        return (MILLIS_PER_MINUTE - remainder) + MINUTE_TICK_BUFFER_MS
    }

    fun formatClock(
        epochMillis: Long,
        mode: ClockFormatMode,
        systemIs24Hour: Boolean,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val use24Hour = when (mode) {
            ClockFormatMode.SYSTEM -> systemIs24Hour
            ClockFormatMode.HOUR_24 -> true
            ClockFormatMode.HOUR_12 -> false
        }
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, locale).apply { this.timeZone = timeZone }.format(Date(epochMillis))
    }

    fun formatDate(
        epochMillis: Long,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String = SimpleDateFormat("EEE, MMM d", locale).apply { this.timeZone = timeZone }.format(Date(epochMillis))
}
