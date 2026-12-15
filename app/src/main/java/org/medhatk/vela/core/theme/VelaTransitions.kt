package org.medhatk.vela.core.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Reusable iOS fluid spring transitions for modals, full-screen overlays, and tab switches.
 * Respects `reduceMotion` by dropping scale transforms and keeping fast, calm fades.
 */
object VelaTransitions {

    fun modalEnter(reduceMotion: Boolean): EnterTransition {
        val ms = VelaMotionTokens.durationMillis(VelaMotionTokens.MENU_DURATION_MS, reduceMotion)
        val fade = fadeIn(tween(ms, easing = VelaMotionTokens.EaseDrawer))
        return if (reduceMotion) {
            fade
        } else {
            fade + scaleIn(animationSpec = VelaMotionTokens.iosSnappySpring(stiffness = 500f), initialScale = 0.94f)
        }
    }

    fun modalExit(reduceMotion: Boolean): ExitTransition {
        val ms = VelaMotionTokens.durationMillis(VelaMotionTokens.MENU_EXIT_DURATION_MS, reduceMotion)
        val fade = fadeOut(tween(ms, easing = VelaMotionTokens.EaseOut))
        return if (reduceMotion) {
            fade
        } else {
            fade + scaleOut(animationSpec = tween(ms, easing = VelaMotionTokens.EaseOut), targetScale = 0.96f)
        }
    }

    fun screenEnter(reduceMotion: Boolean): EnterTransition {
        val ms = VelaMotionTokens.durationMillis(VelaMotionTokens.DRAWER_OPEN_DURATION_MS, reduceMotion)
        val fade = fadeIn(tween(ms, easing = VelaMotionTokens.EaseDrawer))
        return if (reduceMotion) {
            fade
        } else {
            fade + scaleIn(animationSpec = VelaMotionTokens.fluidSpring(stiffness = 440f), initialScale = 0.97f)
        }
    }

    fun screenExit(reduceMotion: Boolean): ExitTransition {
        val ms = VelaMotionTokens.durationMillis(VelaMotionTokens.DRAWER_CLOSE_DURATION_MS, reduceMotion)
        val fade = fadeOut(tween(ms, easing = VelaMotionTokens.EaseOut))
        return if (reduceMotion) {
            fade
        } else {
            fade + scaleOut(animationSpec = tween(ms, easing = VelaMotionTokens.EaseOut), targetScale = 0.97f)
        }
    }

    fun tabContentTransform(reduceMotion: Boolean): ContentTransform {
        val inMs = VelaMotionTokens.durationMillis(VelaMotionTokens.TAB_SWITCH_DURATION_MS, reduceMotion)
        val outMs = VelaMotionTokens.durationMillis(140, reduceMotion)
        val enter = if (reduceMotion) {
            fadeIn(tween(inMs, easing = VelaMotionTokens.EaseOut))
        } else {
            fadeIn(tween(inMs, easing = VelaMotionTokens.EaseDrawer)) +
                scaleIn(animationSpec = VelaMotionTokens.iosSnappySpring(stiffness = 580f), initialScale = 0.985f)
        }
        val exit = fadeOut(tween(outMs, easing = VelaMotionTokens.EaseOut))
        return enter togetherWith exit
    }
}

/**
 * Animates a nullable overlay state cleanly in and out using iOS fluid transitions,
 * retaining the last non-null snapshot during the exit animation so content never snaps away.
 */
@Composable
internal fun <T : Any> AnimatedOverlaySlot(
    state: T?,
    fullScreen: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    val reduceMotion = VelaTheme.reduceMotion
    var lastNonNull by remember { mutableStateOf(state) }
    if (state != null) lastNonNull = state
    LaunchedEffect(state) {
        if (state == null) {
            kotlinx.coroutines.delay(VelaMotionTokens.DRAWER_OPEN_DURATION_MS.toLong())
            lastNonNull = null
        }
    }
    AnimatedVisibility(
        visible = state != null,
        enter = if (fullScreen) VelaTransitions.screenEnter(reduceMotion) else VelaTransitions.modalEnter(reduceMotion),
        exit = if (fullScreen) VelaTransitions.screenExit(reduceMotion) else VelaTransitions.modalExit(reduceMotion),
    ) {
        lastNonNull?.let { snapshot -> content(snapshot) }
    }
}
