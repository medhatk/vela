package org.medhatk.vela.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import org.medhatk.vela.R
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.ui.VelaActionGlyph
import org.medhatk.vela.core.ui.VelaTouchPill
import org.medhatk.vela.emulation.ControllerLayoutType

internal data class EmulatorPlayerContent(
    val controllerLayout: ControllerLayoutType,
    val preparedData: GLRetroViewData?,
    val errorMessage: String?,
    val isPausedMenuOpen: Boolean,
    val pauseState: EmulatorPauseState,
)

@Suppress("LongParameterList")
@Composable
internal fun EmulatorPlayerHost(
    state: EmulatorPlayerContent,
    onAttachRetroView: (GLRetroView) -> Unit,
    onDetachRetroView: () -> Unit,
    touchInput: TouchGamepadInput,
    onOpenMenu: () -> Unit,
    pauseCallbacks: EmulatorPauseCallbacks,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when {
            state.errorMessage != null -> EmulatorErrorView(
                message = state.errorMessage,
                onExit = pauseCallbacks.onExit,
            )
            state.preparedData == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VelaTheme.spec.ink.accent)
            }

            else -> {
                DisposableEffect(state.preparedData) {
                    onDispose { onDetachRetroView() }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx -> GLRetroView(ctx, state.preparedData).also(onAttachRetroView) },
                )
                TouchGamepadOverlay(
                    layout = state.controllerLayout,
                    showControls = state.pauseState.showTouchControls && !state.isPausedMenuOpen,
                    input = touchInput,
                    onOpenMenu = onOpenMenu,
                )
                if (state.isPausedMenuOpen) {
                    EmulatorPauseOverlay(state = state.pauseState, callbacks = pauseCallbacks)
                }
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
