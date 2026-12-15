package org.medhatk.vela

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.MutableState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import org.medhatk.vela.core.audio.VelaSoundId
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.data.SystemControlMath
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.data.SystemPanelTarget
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.MediaSection
import org.medhatk.vela.extras.NowPlayingMerger
import org.medhatk.vela.extras.VelaAccessibilityService
import org.medhatk.vela.ui.controlcenter.ControlCenterCallbacks
import org.medhatk.vela.ui.home.CategoryIntent
import org.medhatk.vela.ui.home.HomeCallbacks
import org.medhatk.vela.ui.home.HomeViewModel
import org.medhatk.vela.ui.library.CategoryPickerCallbacks
import org.medhatk.vela.ui.media.MediaHubIntent
import org.medhatk.vela.ui.media.MediaHubViewModel
import org.medhatk.vela.ui.search.SearchCallbacks
import org.medhatk.vela.ui.settings.SettingsIntent
import org.medhatk.vela.ui.standby.StandbyCallbacks

private const val TAG = "MainActivityBridge"
private const val ICON_SIZE_PX = 144

internal data class ActivityControlHandlers(
    val onOpenControlCenter: () -> Unit,
    val onSetVolume: (Float) -> Unit,
    val onSetBrightness: (Float) -> Unit,
    val onOpenSystemPanel: (SystemPanelTarget) -> Unit,
)

internal fun createViewModels(
    owner: ViewModelStoreOwner,
    velaApp: VelaApplication,
): Pair<HomeViewModel, MediaHubViewModel> {
    val home = ViewModelProvider(
        owner,
        HomeViewModel.factory(
            appRepository = velaApp.appRepository,
            metadataRepository = velaApp.metadataRepository,
            settingsRepository = velaApp.settingsRepository,
            categoryRepository = velaApp.categoryRepository,
            systemStatusFlow = velaApp.systemStatusRepository.observeStatus(),
            emulatedGameRepository = velaApp.emulatedGameRepository,
        ),
    )[HomeViewModel::class.java]
    val media = ViewModelProvider(
        owner,
        MediaHubViewModel.factory(
            mediaRepository = velaApp.mediaLibraryRepository,
            videoProgressRepository = velaApp.videoProgressRepository,
            settingsRepository = velaApp.settingsRepository,
            musicController = velaApp.musicController,
        ),
    )[MediaHubViewModel::class.java]
    return home to media
}

internal fun buildControlHandlers(
    activity: Activity,
    velaApp: VelaApplication,
    homeViewModel: HomeViewModel,
    snapshotState: MutableState<SystemControlSnapshot>,
): ActivityControlHandlers = ActivityControlHandlers(
    onOpenControlCenter = {
        snapshotState.value = velaApp.systemControlRepository.readSnapshot(activity.window.attributes.screenBrightness)
        homeViewModel.onAction(VelaAction.ControlCenter)
    },
    onSetVolume = { fraction ->
        snapshotState.value = velaApp.systemControlRepository.setMediaVolume(
            fraction = fraction,
            windowBrightness = activity.window.attributes.screenBrightness,
        )
    },
    onSetBrightness = { fraction ->
        snapshotState.value = velaApp.systemControlRepository.setBrightness(
            fraction = fraction,
            applyWindowBrightness = { level ->
                activity.window.attributes = activity.window.attributes.apply { screenBrightness = level }
            },
        )
    },
    onOpenSystemPanel = { target -> launchSystemPanel(activity, velaApp, target) },
)

internal fun createHomeCallbacks(
    context: Context,
    velaApp: VelaApplication,
    homeViewModel: HomeViewModel,
    mediaHubViewModel: MediaHubViewModel,
    controls: ActivityControlHandlers,
): HomeCallbacks {
    val loadIcon: (LaunchItem) -> ImageBitmap? = { item ->
        velaApp.iconProvider.loadIcon(item)
            ?.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
            ?.asImageBitmap()
    }
    val openMusic: () -> Unit = {
        homeViewModel.selectTab(VelaTab.MEDIA)
        mediaHubViewModel.onIntent(MediaHubIntent.SelectSection(MediaSection.MUSIC))
    }
    val loadCardArtwork: (String) -> ImageBitmap? = { uri -> ActivityImageLoader.loadCardArtwork(context, uri) }
    val sound = velaApp.soundEngine
    return HomeCallbacks(
        loadIcon = loadIcon,
        loadCardArtwork = loadCardArtwork,
        loadGameAbout = velaApp.romMetadataReader::readAboutInfo,
        loadAccent = velaApp.accentExtractor::extractAccent,
        loadBackgroundBitmap = { uri -> ActivityImageLoader.loadBackdrop(context, uri) },
        onSelectTab = { sound.play(VelaSoundId.SWIPE); homeViewModel.selectTab(it) },
        onSelectIndex = { sound.play(VelaSoundId.TILE); homeViewModel.selectIndex(it) },
        onActivateCard = { card ->
            val playsBootSplash = card is HomeRowCard.AppCard &&
                (card.item.emulatedGame != null || card.isGameEffective)
            val cue = when {
                card !is HomeRowCard.AppCard -> VelaSoundId.SELECT
                playsBootSplash -> VelaSoundId.SELECT
                else -> VelaSoundId.LAUNCH
            }
            sound.play(cue)
            homeViewModel.activateCard(card)
        },
        onOpenOptions = { sound.play(VelaSoundId.OPEN); homeViewModel.onAction(VelaAction.Options) },
        onSelectOption = { sound.play(VelaSoundId.SELECT); homeViewModel.executeOption(it) },
        onDismissOptions = { sound.play(VelaSoundId.CLOSE); homeViewModel.onAction(VelaAction.Back) },
        onDismissGameAbout = { sound.play(VelaSoundId.CLOSE); homeViewModel.onAction(VelaAction.Back) },
        onExitMoveMode = { homeViewModel.onAction(VelaAction.Back) },
        onSelectTheme = { themeId ->
            sound.play(VelaSoundId.TOGGLE)
            homeViewModel.onSettingsIntent(SettingsIntent.SelectTheme(themeId))
        },
        onToggleThemeStrip = { homeViewModel.onAction(VelaAction.QuickSettings) },
        onDismissError = homeViewModel::clearLaunchError,
        onOpenCategories = { sound.play(VelaSoundId.OPEN); homeViewModel.onAction(VelaAction.Categories) },
        onToggleLibrarySort = {
            sound.play(VelaSoundId.TOGGLE)
            homeViewModel.onCategoryIntent(CategoryIntent.ToggleLibrarySort)
        },
        onOpenSearch = { sound.play(VelaSoundId.OPEN); homeViewModel.onAction(VelaAction.Search) },
        onOpenControlCenter = { sound.play(VelaSoundId.SIDE_IN); controls.onOpenControlCenter() },
        onOpenSettings = { sound.play(VelaSoundId.SIDE_IN); homeViewModel.onAction(VelaAction.Settings) },
        onMoveLeft = { dispatchMoveStep(sound, homeViewModel, VelaAction.Direction.LEFT) },
        onMoveRight = { dispatchMoveStep(sound, homeViewModel, VelaAction.Direction.RIGHT) },
        categoryPicker = buildCategoryPickerCallbacks(homeViewModel),
        onToggleAssignCategory = { homeViewModel.onCategoryIntent(CategoryIntent.ToggleAssign(it)) },
        onCreateAndAssignCategory = { homeViewModel.onCategoryIntent(CategoryIntent.CreateAndAssign(it)) },
        onDismissCategoryAssign = { homeViewModel.onAction(VelaAction.Back) },
        search = buildSearchCallbacks(loadIcon, loadCardArtwork, homeViewModel),
        mediaArt = ActivityImageLoader.mediaArtCallbacks(velaApp),
        onMediaIntent = mediaHubViewModel::onIntent,
        onClickNowPlaying = openMusic,
        controlCenter = buildControlCenterCallbacks(velaApp, homeViewModel, mediaHubViewModel, controls, openMusic),
        standby = buildStandbyCallbacks(velaApp, homeViewModel, mediaHubViewModel),
        onSettingsIntent = { intent -> handleSettingsIntentWithAudio(velaApp, homeViewModel, intent) },
        onDismissSettings = { sound.play(VelaSoundId.SIDE_OUT); homeViewModel.onAction(VelaAction.Back) },
        onPlaySound = sound::play,
    )
}

private fun dispatchMoveStep(
    sound: org.medhatk.vela.core.audio.VelaSoundEngine,
    homeViewModel: HomeViewModel,
    direction: VelaAction.Direction,
) {
    sound.play(VelaSoundId.TILE)
    homeViewModel.onAction(VelaAction.Move(direction))
}

private fun buildStandbyCallbacks(
    velaApp: VelaApplication,
    homeViewModel: HomeViewModel,
    mediaHubViewModel: MediaHubViewModel,
) = StandbyCallbacks(
    onWake = { homeViewModel.onAction(VelaAction.Back) },
    onToggleLowPower = { homeViewModel.onAction(VelaAction.ToggleStandbyLowPower) },
    onTogglePlayPause = { dispatchPlaybackTransport(velaApp, mediaHubViewModel, MediaHubIntent.TogglePlayPause) },
    onSkipPrevious = { dispatchPlaybackTransport(velaApp, mediaHubViewModel, MediaHubIntent.SkipPrevious) },
    onSkipNext = { dispatchPlaybackTransport(velaApp, mediaHubViewModel, MediaHubIntent.SkipNext) },
    onLockScreen = { VelaAccessibilityService.lockScreen() },
)

private fun dispatchPlaybackTransport(
    velaApp: VelaApplication,
    mediaHubViewModel: MediaHubViewModel,
    intent: MediaHubIntent,
) {
    val useExternal = NowPlayingMerger.isExternalSourceActive(
        internal = mediaHubViewModel.uiState.value.nowPlaying,
        external = velaApp.externalMediaMonitor.externalNowPlaying.value,
    )
    if (useExternal) {
        when (intent) {
            MediaHubIntent.TogglePlayPause -> velaApp.externalMediaMonitor.togglePlayPause()
            MediaHubIntent.SkipNext -> velaApp.externalMediaMonitor.skipNext()
            MediaHubIntent.SkipPrevious -> velaApp.externalMediaMonitor.skipPrevious()
            else -> Unit
        }
    } else {
        mediaHubViewModel.onIntent(intent)
    }
}

private fun handleSettingsIntentWithAudio(
    velaApp: VelaApplication,
    homeViewModel: HomeViewModel,
    intent: SettingsIntent,
) {
    if (intent is SettingsIntent.SetSoundVolume) {
        velaApp.soundEngine.setVolumeLevel(intent.level)
        velaApp.soundEngine.play(VelaSoundId.VOLUME)
    } else {
        velaApp.soundEngine.play(VelaSoundId.TOGGLE)
    }
    homeViewModel.onSettingsIntent(intent)
}

private fun buildCategoryPickerCallbacks(homeViewModel: HomeViewModel) = CategoryPickerCallbacks(
    onSelectCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Select(it)) },
    onCreateCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Create(it)) },
    onRenameCategory = { id, name -> homeViewModel.onCategoryIntent(CategoryIntent.Rename(id, name)) },
    onDeleteCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Delete(it)) },
    onPickBackground = { homeViewModel.onCategoryIntent(CategoryIntent.RequestPickBackground(it)) },
    onDismiss = { homeViewModel.onAction(VelaAction.Back) },
)

private fun buildSearchCallbacks(
    loadIcon: (LaunchItem) -> ImageBitmap?,
    loadCardArtwork: (String) -> ImageBitmap?,
    homeViewModel: HomeViewModel,
) = SearchCallbacks(
    loadIcon = loadIcon,
    onQueryChange = homeViewModel::onSearchQueryChange,
    onLaunch = { item ->
        homeViewModel.activateCard(HomeRowCard.AppCard(item, AppMetadata(item.key), item.isSystemGame))
    },
    onClose = { homeViewModel.onAction(VelaAction.Back) },
    loadCardArtwork = loadCardArtwork,
)

private fun buildControlCenterCallbacks(
    velaApp: VelaApplication,
    homeViewModel: HomeViewModel,
    mediaHubViewModel: MediaHubViewModel,
    controls: ActivityControlHandlers,
    openMusic: () -> Unit,
) = ControlCenterCallbacks(
    onDismiss = { homeViewModel.onAction(VelaAction.Back) },
    onSetVolume = controls.onSetVolume,
    onSetBrightness = controls.onSetBrightness,
    onOpenSystemPanel = controls.onOpenSystemPanel,
    onOpenThemes = {
        homeViewModel.onAction(VelaAction.Back)
        homeViewModel.onAction(VelaAction.QuickSettings)
    },
    onOpenMusic = {
        homeViewModel.onAction(VelaAction.Back)
        openMusic()
    },
    onTogglePlayPause = { dispatchPlaybackTransport(velaApp, mediaHubViewModel, MediaHubIntent.TogglePlayPause) },
    onSkipPrevious = { dispatchPlaybackTransport(velaApp, mediaHubViewModel, MediaHubIntent.SkipPrevious) },
    onSkipNext = { dispatchPlaybackTransport(velaApp, mediaHubViewModel, MediaHubIntent.SkipNext) },
    onOpenStandby = { homeViewModel.onAction(VelaAction.Standby) },
    onOpenLauncherSettings = { homeViewModel.onAction(VelaAction.Settings) },
    onLockScreen = {
        homeViewModel.onAction(VelaAction.Back)
        VelaAccessibilityService.lockScreen()
    },
    onTakeScreenshot = {
        homeViewModel.onAction(VelaAction.Back)
        VelaAccessibilityService.takeScreenshot()
    },
)

internal fun launchSystemPanel(context: Context, velaApp: VelaApplication, target: SystemPanelTarget) {
    val primary = velaApp.systemControlRepository.buildPanelIntent(target)
    try {
        context.startActivity(primary)
    } catch (ex: ActivityNotFoundException) {
        Log.w(TAG, "Primary panel unavailable for $target, falling back", ex)
        runCatching { context.startActivity(Intent(SystemControlMath.fallbackActionForTarget(target))) }
    }
}
