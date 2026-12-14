package org.medhatk.vela

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.medhatk.vela.core.AppLocaleHelper
import org.medhatk.vela.core.audio.VelaSoundId
import org.medhatk.vela.core.input.KeyEventMapper
import org.medhatk.vela.core.input.RepeatDirectionController
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.MediaSection
import org.medhatk.vela.extras.NowPlayingMerger
import org.medhatk.vela.extras.VelaAccessibilityService
import org.medhatk.vela.ui.home.CategoryIntent
import org.medhatk.vela.ui.home.HomeExternalEvent
import org.medhatk.vela.ui.home.HomeExtraOverlaysState
import org.medhatk.vela.ui.home.HomeScreen
import org.medhatk.vela.ui.home.HomeViewModel
import org.medhatk.vela.ui.media.MediaHubViewModel
import org.medhatk.vela.ui.media.MediaPermissionStatus
import org.medhatk.vela.ui.settings.ExtrasStatus

class MainActivity : ComponentActivity() {

    private lateinit var homeViewModel: HomeViewModel
    private lateinit var mediaHubViewModel: MediaHubViewModel
    private val stickRepeater = RepeatDirectionController()
    private var lastMotionTimeMs: Long = 0L
    private var pendingBgCategoryId: String? = null
    private var pendingArtworkItemKey: String? = null
    private var pendingLauncherWallpaper = false
    private val controlSnapshotState = mutableStateOf(SystemControlSnapshot())
    private val startupVisibleState = mutableStateOf(true)
    private val extrasStatusState = mutableStateOf(ExtrasStatus())
    private val safTreeUriState = mutableStateOf<Uri?>(null)
    private var lastChargingState: Boolean? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleHelper.wrapContext(newBase))
    }

    private val safFolderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                contentResolver.takePersistableUriPermission(uri, flags)
            }.onFailure { Log.w(TAG, "Persistable tree URI unavailable for $uri", it) }
            safTreeUriState.value = uri
        }
    }

    private val imageDocumentPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val categoryId = pendingBgCategoryId
        val artworkItemKey = pendingArtworkItemKey
        val forLauncherWallpaper = pendingLauncherWallpaper
        pendingBgCategoryId = null
        pendingArtworkItemKey = null
        pendingLauncherWallpaper = false
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.onFailure { Log.w(TAG, "Persistable URI permission unavailable for $uri", it) }
            when {
                categoryId != null -> homeViewModel.onCategoryIntent(
                    CategoryIntent.SetBackground(categoryId, uri.toString()),
                )

                artworkItemKey != null -> homeViewModel.setCustomArtwork(artworkItemKey, uri.toString())

                forLauncherWallpaper -> mediaHubViewModel.onIntent(
                    org.medhatk.vela.ui.media.MediaHubIntent.SetLauncherWallpaper(uri.toString()),
                )
            }
        }
    }

    private val mediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        syncMediaPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBars(isDarkTheme = true)

        val velaApp = application as VelaApplication
        val (home, media) = createViewModels(this, velaApp)
        homeViewModel = home
        mediaHubViewModel = media
        syncMediaPermissions()
        controlSnapshotState.value = velaApp.systemControlRepository.readSnapshot(window.attributes.screenBrightness)

        setContent {
            val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val mediaState by mediaHubViewModel.uiState.collectAsStateWithLifecycle()
            val externalNowPlaying by velaApp.externalMediaMonitor.externalNowPlaying.collectAsStateWithLifecycle()
            val themeSpec = VelaThemeRegistry.byId(uiState.settings.themeId)

            LaunchedEffect(themeSpec.isDark) { applySystemBars(isDarkTheme = themeSpec.isDark) }
            LaunchedEffect(uiState.settings.soundVolumeLevel) {
                velaApp.soundEngine.setVolumeLevel(uiState.settings.soundVolumeLevel)
            }
            LaunchedEffect(uiState.systemStatus.isCharging) {
                val prev = lastChargingState
                val nowCharging = uiState.systemStatus.isCharging
                lastChargingState = nowCharging
                if (prev == false && nowCharging) velaApp.soundEngine.play(VelaSoundId.CHARGE)
            }
            LaunchedEffect(homeViewModel) { homeViewModel.externalEvents.collect(::handleExternalEvent) }
            LaunchedEffect(mediaHubViewModel) {
                mediaHubViewModel.permissionRequests.collect(::requestMediaPermissions)
            }
            BackHandler(enabled = true) {
                when {
                    startupVisibleState.value -> startupVisibleState.value = false
                    safTreeUriState.value != null -> safTreeUriState.value = null
                    !mediaHubViewModel.handleBackAction() -> homeViewModel.onAction(VelaAction.Back)
                }
            }
            val callbacks = remember(velaApp, homeViewModel, mediaHubViewModel) {
                val handlers = buildControlHandlers(this, velaApp, homeViewModel, controlSnapshotState)
                createHomeCallbacks(this, velaApp, homeViewModel, mediaHubViewModel, handlers)
            }
            val extrasOverlayState = HomeExtraOverlaysState(
                mergedNowPlaying = NowPlayingMerger.merge(mediaState.nowPlaying, externalNowPlaying),
                extrasStatus = extrasStatusState.value,
                activeSafTreeUri = safTreeUriState.value,
                safRepository = velaApp.safFileRepository,
                onDismissFileManager = { safTreeUriState.value = null },
            )
            VelaTheme(themeId = uiState.settings.themeId, reduceMotion = uiState.settings.reduceMotion) {
                HomeScreen(
                    uiState = uiState,
                    mediaState = mediaState,
                    controlSnapshot = controlSnapshotState.value,
                    extrasState = extrasOverlayState,
                    showStartupOverlay = startupVisibleState.value,
                    onStartupFinished = { startupVisibleState.value = false },
                    callbacks = callbacks,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::mediaHubViewModel.isInitialized) syncMediaPermissions()
        val velaApp = application as VelaApplication
        controlSnapshotState.value = velaApp.systemControlRepository.readSnapshot(window.attributes.screenBrightness)
        velaApp.externalMediaMonitor.refresh()
        extrasStatusState.value = ExtrasStatus(
            accessibilityActive = VelaAccessibilityService.isSupportedAndActive,
            notificationListenerActive = velaApp.externalMediaMonitor.isNotificationAccessGranted(),
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            mediaHubViewModel.handleBackAction()
            homeViewModel.onHomePressed()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val state = homeViewModel.uiState.value
        val textOverlayOpen = state.searchState != null ||
            state.categoryPicker != null ||
            state.categoryAssign != null
        return when {
            state.isStandbyOpen -> {
                homeViewModel.onAction(VelaAction.Back)
                true
            }

            textOverlayOpen && keyCode !in TEXT_OVERLAY_NAV_KEYS -> super.onKeyDown(keyCode, event)
            else -> {
                val mapped = KeyEventMapper.mapKeyCode(
                    keyCode = keyCode,
                    confirmSwapped = state.focusState.confirmSwapped,
                    isRepeat = event.repeatCount > 0,
                )
                if (mapped != null) {
                    dispatchMappedAction(mapped)
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }
        }
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!isJoystick || event.action != MotionEvent.ACTION_MOVE) {
            return super.onGenericMotionEvent(event)
        }
        val now = SystemClock.uptimeMillis()
        val dt = if (lastMotionTimeMs == 0L) 16L else (now - lastMotionTimeMs).coerceAtLeast(0L)
        lastMotionTimeMs = now

        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val axisX = if (hatX != 0f) hatX else event.getAxisValue(MotionEvent.AXIS_X)
        val axisY = if (hatY != 0f) hatY else event.getAxisValue(MotionEvent.AXIS_Y)
        stickRepeater.update(KeyEventMapper.mapAnalogAxis(axisX, axisY), dt)?.let(::dispatchMappedAction)
        return true
    }

    private fun dispatchMappedAction(action: VelaAction) {
        val consumedByMedia = when (action) {
            VelaAction.Back -> mediaHubViewModel.handleBackAction()
            is VelaAction.Move -> mediaHubViewModel.handleDirectionAction(action.direction)
            else -> false
        }
        if (!consumedByMedia) homeViewModel.onAction(action)
    }

    private fun syncMediaPermissions() {
        val granted: (MediaSection) -> Boolean = { section ->
            val perm = MediaHelpers.requiredPermission(section)
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }
        mediaHubViewModel.updatePermissions(
            MediaPermissionStatus(
                musicGranted = granted(MediaSection.MUSIC),
                picturesGranted = granted(MediaSection.PICTURES),
                videosGranted = granted(MediaSection.VIDEOS),
            ),
        )
    }

    private fun requestMediaPermissions(section: MediaSection) {
        val requested = buildList {
            add(MediaHelpers.requiredPermission(section))
            if (section == MediaSection.MUSIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        mediaPermissionLauncher.launch(requested.toTypedArray())
    }

    private fun handleExternalEvent(event: HomeExternalEvent) {
        when (event) {
            is HomeExternalEvent.PickCategoryBackground -> {
                pendingBgCategoryId = event.categoryId
                pendingArtworkItemKey = null
                pendingLauncherWallpaper = false
                runCatching { imageDocumentPicker.launch(arrayOf("image/*")) }
            }

            is HomeExternalEvent.PickAppArtwork -> {
                pendingBgCategoryId = null
                pendingArtworkItemKey = event.itemKey
                pendingLauncherWallpaper = false
                runCatching { imageDocumentPicker.launch(arrayOf("image/*")) }
            }

            HomeExternalEvent.PickLauncherWallpaper -> {
                pendingBgCategoryId = null
                pendingArtworkItemKey = null
                pendingLauncherWallpaper = true
                runCatching { imageDocumentPicker.launch(arrayOf("image/*")) }
            }

            is HomeExternalEvent.ApplyLanguage -> {
                AppLocaleHelper.saveAndApply(this, event.languageTag)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) recreate()
            }

            HomeExternalEvent.OpenSafFileManager -> runCatching { safFolderPicker.launch(null) }
            else -> resolveExternalActivityIntent(event)?.let { target ->
                runCatching { startActivity(target) }.onFailure { Log.w(TAG, "No activity for $target", it) }
            }
        }
    }

    private fun applySystemBars(isDarkTheme: Boolean) {
        val style = if (isDarkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    private companion object {
        const val TAG = "MainActivity"

        val TEXT_OVERLAY_NAV_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_ESCAPE,
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
        )
    }
}

private fun resolveExternalActivityIntent(event: HomeExternalEvent): Intent? = when (event) {
    HomeExternalEvent.OpenAccessibilitySettings -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    HomeExternalEvent.OpenNotificationListenerSettings -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    is HomeExternalEvent.OpenAppInfo -> Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", event.packageName, null),
    )

    is HomeExternalEvent.RequestUninstall -> Intent(
        Intent.ACTION_DELETE,
        Uri.fromParts("package", event.packageName, null),
    )

    else -> null
}
