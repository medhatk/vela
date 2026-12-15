package org.medhatk.vela.ui.emulator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTransitions
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaTouchPill
import org.medhatk.vela.emulation.ControllerLayoutType
import org.medhatk.vela.ui.startup.GameLaunchSplash
import org.medhatk.vela.ui.startup.GameLaunchTarget

internal data class EmulatorPlayerContent(
    val controllerLayout: ControllerLayoutType,
    val preparedData: GLRetroViewData?,
    val errorMessage: String?,
    val isPausedMenuOpen: Boolean,
    val bootSplashTarget: GameLaunchTarget,
    val showBootSplash: Boolean,
    val reduceMotion: Boolean,
    val editState: TouchOverlayEditState,
    val pauseState: EmulatorPauseState,
)

internal data class EmulatorBootSplashCallbacks(
    val loadCardArtwork: (String) -> ImageBitmap?,
    val onPlayLaunchSound: () -> Unit,
    val onFinished: () -> Unit,
)

@Suppress("LongParameterList")
@Composable
internal fun EmulatorPlayerHost(
    state: EmulatorPlayerContent,
    onAttachRetroView: (GLRetroView) -> Unit,
    touchInput: TouchGamepadInput,
    onOpenMenu: () -> Unit,
    pauseCallbacks: EmulatorPauseCallbacks,
    bootSplashCallbacks: EmulatorBootSplashCallbacks,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (state.errorMessage != null) {
            EmulatorErrorView(
                message = state.errorMessage,
                onExit = pauseCallbacks.onExit,
            )
        } else {
            if (state.preparedData != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx -> GLRetroView(ctx, state.preparedData).also(onAttachRetroView) },
                )
                TouchGamepadOverlay(
                    layout = state.controllerLayout,
                    showControls = state.pauseState.showTouchControls &&
                        !state.isPausedMenuOpen &&
                        !state.showBootSplash,
                    input = touchInput,
                    editState = state.editState,
                    onOpenMenu = onOpenMenu,
                )
                AnimatedVisibility(
                    visible = state.isPausedMenuOpen && !state.editState.isEditMode && !state.showBootSplash,
                    enter = VelaTransitions.modalEnter(state.reduceMotion),
                    exit = VelaTransitions.modalExit(state.reduceMotion),
                ) {
                    EmulatorPauseOverlay(state = state.pauseState, callbacks = pauseCallbacks)
                }
            }
            if (state.showBootSplash) {
                GameLaunchSplash(
                    target = state.bootSplashTarget,
                    isContentReady = state.preparedData != null,
                    reduceMotion = state.reduceMotion,
                    loadCardArtwork = bootSplashCallbacks.loadCardArtwork,
                    onPlayLaunchSound = bootSplashCallbacks.onPlayLaunchSound,
                    onFinished = bootSplashCallbacks.onFinished,
                )
            }
        }
    }
}

@Composable
private fun EmulatorErrorView(message: String, onExit: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(text = message, color = Color.White, textAlign = TextAlign.Center)
        VelaTouchPill(
            label = stringResource(R.string.emu_exit),
            glyph = VelaActionGlyph.BACK,
            primary = true,
            onClick = onExit,
        )
    }
}
