package org.medhatk.vela.ui.home

import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import org.medhatk.vela.core.audio.VelaSoundId
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.NowPlayingState
import org.medhatk.vela.emulation.RomAboutInfo
import org.medhatk.vela.extras.SafFileRepository
import org.medhatk.vela.ui.controlcenter.ControlCenterCallbacks
import org.medhatk.vela.ui.library.CategoryPickerCallbacks
import org.medhatk.vela.ui.media.MediaArtCallbacks
import org.medhatk.vela.ui.media.MediaHubIntent
import org.medhatk.vela.ui.search.SearchCallbacks
import org.medhatk.vela.ui.settings.ExtrasStatus
import org.medhatk.vela.ui.settings.SettingsIntent
import org.medhatk.vela.ui.standby.StandbyCallbacks

data class HomeExtraOverlaysState(
    val mergedNowPlaying: NowPlayingState = NowPlayingState(),
    val extrasStatus: ExtrasStatus = ExtrasStatus(),
    val activeSafTreeUri: Uri? = null,
    val safRepository: SafFileRepository? = null,
    val onDismissFileManager: () -> Unit = {},
)

data class HomeCallbacks(
    val loadIcon: (LaunchItem) -> ImageBitmap?,
    val loadCardArtwork: (String) -> ImageBitmap? = { null },
    val loadGameAbout: (EmulatedGame) -> RomAboutInfo? = { null },
    val loadAccent: (LaunchItem) -> Color?,
    val loadBackgroundBitmap: (String) -> ImageBitmap?,
    val onSelectTab: (VelaTab) -> Unit,
    val onSelectIndex: (Int) -> Unit,
    val onActivateCard: (HomeRowCard) -> Unit,
    val onOpenOptions: () -> Unit,
    val onSelectOption: (ItemOptionAction) -> Unit,
    val onDismissOptions: () -> Unit,
    val onDismissGameAbout: () -> Unit = {},
    val onExitMoveMode: () -> Unit,
    val onSelectTheme: (VelaThemeId) -> Unit,
    val onToggleThemeStrip: () -> Unit,
    val onDismissError: () -> Unit,
    val onOpenCategories: () -> Unit,
    val onToggleLibrarySort: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onOpenControlCenter: () -> Unit,
    val onOpenSettings: () -> Unit = {},
    val onMoveLeft: () -> Unit = {},
    val onMoveRight: () -> Unit = {},
    val categoryPicker: CategoryPickerCallbacks,
    val onToggleAssignCategory: (String) -> Unit,
    val onCreateAndAssignCategory: (String) -> Unit,
    val onDismissCategoryAssign: () -> Unit,
    val search: SearchCallbacks,
    val mediaArt: MediaArtCallbacks,
    val onMediaIntent: (MediaHubIntent) -> Unit,
    val onClickNowPlaying: () -> Unit,
    val controlCenter: ControlCenterCallbacks,
    val standby: StandbyCallbacks,
    val onSettingsIntent: (SettingsIntent) -> Unit,
    val onDismissSettings: () -> Unit,
    val onPlaySound: (VelaSoundId) -> Unit,
)
