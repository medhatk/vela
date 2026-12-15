package org.medhatk.vela.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaMotionTokens
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.emulation.PspGameMedia

@Composable
internal fun rememberSelectedGameMedia(
    uiState: HomeUiState,
    selectedCard: HomeRowCard.AppCard?,
    loadGameMedia: (EmulatedGame) -> PspGameMedia,
): PspGameMedia {
    val isRowTab = uiState.focusState.tab != VelaTab.MEDIA && uiState.focusState.tab != VelaTab.LIBRARY
    val emuGame = if (isRowTab) selectedCard?.item?.emulatedGame else null
    val media by produceState(initialValue = PspGameMedia(), key1 = emuGame?.id) {
        if (emuGame == null) {
            value = PspGameMedia()
            return@produceState
        }
        delay(VelaMotionTokens.BACKDROP_DELAY_MS.toLong())
        value = withContext(Dispatchers.IO) { loadGameMedia(emuGame) }
    }
    return media
}
