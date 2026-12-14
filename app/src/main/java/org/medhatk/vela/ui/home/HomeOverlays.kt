package org.medhatk.vela.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.ui.controlcenter.ControlCenterCapabilities
import org.medhatk.vela.ui.controlcenter.ControlCenterSheet
import org.medhatk.vela.ui.controlcenter.ControlCenterState
import org.medhatk.vela.ui.library.CategoryAssignSheet
import org.medhatk.vela.ui.library.CategoryPickerSheet
import org.medhatk.vela.ui.media.MediaHubIntent
import org.medhatk.vela.ui.media.MediaHubUiState
import org.medhatk.vela.ui.media.PictureViewerOverlay
import org.medhatk.vela.ui.media.VideoPlayerOverlay
import org.medhatk.vela.ui.search.SearchScreen
import org.medhatk.vela.ui.settings.SettingsScreen
import org.medhatk.vela.ui.standby.StandbyScreen
import org.medhatk.vela.ui.standby.StandbyUiState

@Composable
internal fun HomeOverlays(
    uiState: HomeUiState,
    mediaState: MediaHubUiState,
    controlSnapshot: SystemControlSnapshot,
    callbacks: HomeCallbacks,
) {
    uiState.optionsSheet?.let { sheetState ->
        ItemOptionsSheet(sheetState, callbacks.onSelectOption, callbacks.onDismissOptions)
    }
    uiState.categoryPicker?.let { pickerState ->
        CategoryPickerSheet(pickerState, callbacks.categoryPicker)
    }
    uiState.categoryAssign?.let { assignState ->
        CategoryAssignSheet(
            state = assignState,
            onToggleCategory = callbacks.onToggleAssignCategory,
            onCreateAndAssign = callbacks.onCreateAndAssignCategory,
            onDismiss = callbacks.onDismissCategoryAssign,
        )
    }
    uiState.searchState?.let { searchState ->
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            SearchScreen(searchState, callbacks.search)
        }
    }
    HomeSystemOverlays(uiState, mediaState, controlSnapshot, callbacks)
    MediaFullscreenOverlays(mediaState = mediaState, callbacks = callbacks)
}

@Composable
private fun HomeSystemOverlays(
    uiState: HomeUiState,
    mediaState: MediaHubUiState,
    controlSnapshot: SystemControlSnapshot,
    callbacks: HomeCallbacks,
) {
    if (uiState.isControlCenterOpen) {
        ControlCenterSheet(
            state = ControlCenterState(
                snapshot = controlSnapshot,
                nowPlaying = mediaState.nowPlaying,
                capabilities = ControlCenterCapabilities(showStandby = true, showLauncherSettings = true),
            ),
            callbacks = callbacks.controlCenter,
        )
    }
    if (uiState.isSettingsOpen) {
        SettingsScreen(
            settings = uiState.settings,
            onIntent = callbacks.onSettingsIntent,
            onDismiss = callbacks.onDismissSettings,
        )
    }
    if (uiState.isStandbyOpen) {
        StandbyScreen(
            state = StandbyUiState(
                status = uiState.systemStatus,
                nowPlaying = mediaState.nowPlaying,
                clockFormatMode = uiState.settings.clockFormatMode,
                lowPowerMode = uiState.settings.standbyLowPower,
            ),
            callbacks = callbacks.standby,
        )
    }
}

@Composable
private fun MediaFullscreenOverlays(
    mediaState: MediaHubUiState,
    callbacks: HomeCallbacks,
) {
    mediaState.activePictureIndex?.let { index ->
        PictureViewerOverlay(
            pictures = mediaState.pictures,
            activeIndex = index,
            launcherWallpaperUri = mediaState.launcherWallpaperUri,
            loadFullPicture = callbacks.mediaArt.loadFullPicture,
            onIntent = callbacks.onMediaIntent,
        )
    }
    mediaState.activeVideo?.let { video ->
        VideoPlayerOverlay(
            video = video,
            resumePositionMs = mediaState.activeVideoResumeMs,
            onSaveProgress = { uri, pos, dur ->
                callbacks.onMediaIntent(MediaHubIntent.SaveVideoProgress(uri, pos, dur))
            },
            onClose = { callbacks.onMediaIntent(MediaHubIntent.CloseVideo) },
        )
    }
}
