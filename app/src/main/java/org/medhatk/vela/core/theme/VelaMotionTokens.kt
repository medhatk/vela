package org.medhatk.vela.core.theme

import kotlin.math.exp

/**
 * Motion constants and easing functions calibrated from docs/porting-notes.md Section 4.
 */
object VelaMotionTokens {
    const val INTRO_DURATION_MS = 455
    const val TAB_SWITCH_DURATION_MS = 250
    const val LABEL_REVEAL_DURATION_MS = 200
    const val MENU_DURATION_MS = 143
    const val DRAWER_OPEN_DURATION_MS = 182
    const val DRAWER_CLOSE_DURATION_MS = 125
    const val BACKDROP_DELAY_MS = 180
    const val BACKDROP_FADE_MS = 286
    const val LAUNCH_DURATION_MS = 450

    const val ROW_SCROLL_SPEED = 11.5f
    const val GRID_SCROLL_SPEED = 14.0f
    const val DRAWER_CURSOR_SPEED = 18.0f
    const val ACCENT_BLEND_SPEED = 5.0f

    fun smoothstep(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return clamped * clamped * (3f - 2f * clamped)
    }

    fun cubicEaseOut(t: Float): Float {
        val inv = 1f - t.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    fun approach(
        current: Float,
        target: Float,
        speed: Float,
        dtSeconds: Float,
        reduceMotion: Boolean = false,
    ): Float {
        if (reduceMotion || dtSeconds <= 0f) return target
        val factor = 1f - exp((-speed * dtSeconds).toDouble()).toFloat()
        return current + (target - current) * factor
    }

    fun durationMillis(baseMs: Int, reduceMotion: Boolean): Int {
        return if (reduceMotion) (baseMs / 4).coerceAtLeast(1) else baseMs
    }
}
