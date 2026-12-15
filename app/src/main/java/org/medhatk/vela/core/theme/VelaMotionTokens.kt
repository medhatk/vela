package org.medhatk.vela.core.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.exp

/**
 * Unified iOS-grade fluid spring & deceleration motion system for Vela.
 *
 * Calibrated around Apple's modern SwiftUI `.snappy` / `.smooth` spring physics:
 * immediate velocity response off touch, gentle critically-damped or subtle micro-bounce
 * settle, and silky long deceleration tails (`EaseDrawer`), with full Reduce Motion support.
 */
object VelaMotionTokens {
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    /** SwiftUI `.smooth` equivalent: zero overshoot, velvety deceleration for sheets & overlays. */
    fun <T> fluidSpring(stiffness: Float = 440f): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)

    /** SwiftUI `.snappy` equivalent: crisp, alive micro-rebound for cards, tabs & interactive drag. */
    fun <T> iosSnappySpring(stiffness: Float = 560f): SpringSpec<T> =
        spring(dampingRatio = 0.86f, stiffness = stiffness)

    /** Tactile iOS release spring for buttons, tiles, and cards. */
    fun iosPressSpring(): SpringSpec<Float> =
        spring(dampingRatio = 0.78f, stiffness = 680f)

    /** Snappy Dp spring for Hero card focus/expansion morphs. */
    fun dpSpring(stiffness: Float = 560f): SpringSpec<Dp> =
        spring(dampingRatio = 0.86f, stiffness = stiffness)

    /** Fluid IntOffset spring for drawers, sheets, and Control Center slide-ins. */
    fun iosOffsetSpring(stiffness: Float = 460f): SpringSpec<IntOffset> =
        spring(dampingRatio = 0.88f, stiffness = stiffness)

    const val INTRO_DURATION_MS = 420
    const val TAB_SWITCH_DURATION_MS = 210
    const val LABEL_REVEAL_DURATION_MS = 180
    const val MENU_DURATION_MS = 240
    const val MENU_EXIT_DURATION_MS = 175
    const val DRAWER_OPEN_DURATION_MS = 250
    const val DRAWER_CLOSE_DURATION_MS = 185
    const val BACKDROP_DELAY_MS = 150
    const val BACKDROP_FADE_MS = 260
    const val LAUNCH_DURATION_MS = 420

    const val ROW_SCROLL_SPEED = 13.0f
    const val GRID_SCROLL_SPEED = 15.0f
    const val DRAWER_CURSOR_SPEED = 19.0f
    const val ACCENT_BLEND_SPEED = 6.0f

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
