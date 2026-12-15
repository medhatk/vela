package org.medhatk.vela.ui.emulator

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.Variable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medhatk.vela.ActivityImageLoader
import org.medhatk.vela.R
import org.medhatk.vela.VelaApplication
import org.medhatk.vela.core.audio.VelaSoundId
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.core.ui.ControllerPromptContext
import org.medhatk.vela.core.ui.LocalVelaController
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.emulation.ConsoleTouchLayout
import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.emulation.EmulatorCoreRegistry
import org.medhatk.vela.emulation.EmulatorCoreSpec
import org.medhatk.vela.emulation.EmulatorGraphicsQuality
import org.medhatk.vela.emulation.EmulatorGraphicsResolver
import org.medhatk.vela.emulation.EmulatorShaderPreset
import org.medhatk.vela.emulation.TouchControlSlot
import org.medhatk.vela.ui.startup.GameLaunchTarget
import java.io.File

private const val TAG = "EmulatorActivity"

/**
 * Full-screen LibretroDroid player activity supporting any core registered in [EmulatorCoreRegistry].
 */
class EmulatorActivity : ComponentActivity() {

    private var retroView: GLRetroView? = null
    private var preparedData by mutableStateOf<GLRetroViewData?>(null)
    private var errorMessage by mutableStateOf<String?>(null)
    private var isPausedMenuOpen by mutableStateOf(false)
    private var isEditingLayout by mutableStateOf(false)
    private var selectedLayoutSlot by mutableStateOf(TouchControlSlot.DPAD)
    private var touchLayout by mutableStateOf(ConsoleTouchLayout())
    private var fastForward by mutableStateOf(false)
    private var showTouchControls by mutableStateOf(true)
    private var touchControlsManuallyOverridden by mutableStateOf(false)
    private var graphicsQuality by mutableStateOf(EmulatorGraphicsQuality.BALANCED)
    private var shaderPreset by mutableStateOf(EmulatorShaderPreset.DEFAULT)
    private var themeId by mutableStateOf(VelaThemeId.VELA_DEEP)
    private var reduceMotion by mutableStateOf(false)
    private var isBootSplashVisible by mutableStateOf(true)
    private var artworkUri: String? = null
    private var populatedSlots by mutableStateOf<Set<Int>>(emptySet())
    private var statusNotice by mutableStateOf<String?>(null)
    private lateinit var game: EmulatedGame
    private lateinit var coreSpec: EmulatorCoreSpec

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val parsed = parseLaunchGame(intent)
        if (parsed == null) {
            finish()
            return
        }
        game = parsed
        artworkUri = intent.getStringExtra(EXTRA_ARTWORK_URI) ?: parsed.coverArtworkUri
        coreSpec = EmulatorCoreRegistry.bySystem(game.systemId)
        configureImmersiveWindow(this)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    errorMessage != null || preparedData == null || isBootSplashVisible -> finish()
                    isEditingLayout -> togglePauseMenu(exitEditMode = true)
                    else -> togglePauseMenu()
                }
            }
        })
        prepareSession()
        val velaApp = application as VelaApplication
        setContent {
            val activeController by velaApp.controllerMonitor.activeController.collectAsStateWithLifecycle()
            val effectiveShowTouch = if (touchControlsManuallyOverridden) {
                showTouchControls
            } else {
                showTouchControls && !activeController.isConnected
            }
            CompositionLocalProvider(LocalVelaController provides ControllerPromptContext(activeController)) {
                VelaTheme(themeId = themeId, reduceMotion = reduceMotion) {
                    EmulatorPlayerHost(
                        state = buildPlayerContent(effectiveShowTouch),
                        onAttachRetroView = ::attachRetroView,
                        touchInput = buildTouchInput { retroView },
                        onOpenMenu = { togglePauseMenu() },
                        pauseCallbacks = buildPauseCallbacks(),
                        bootSplashCallbacks = EmulatorBootSplashCallbacks(
                            loadCardArtwork = { uri -> ActivityImageLoader.loadCardArtwork(this, uri) },
                            onPlayLaunchSound = { velaApp.soundEngine.play(VelaSoundId.LAUNCH) },
                            onFinished = {
                                isBootSplashVisible = false
                                retroView?.audioEnabled = !isPausedMenuOpen && !isEditingLayout
                            },
                        ),
                    )
                }
            }
        }
    }

    override fun onPause() {
        if (errorMessage == null && preparedData != null) {
            persistSramSafely(application as VelaApplication, game.id, retroView)
        }
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        retroView = null
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        (application as VelaApplication).controllerMonitor.onInputDeviceSeen(event?.device)
        if (isBootSplashVisible) return super.onKeyDown(keyCode, event)
        val handled = when {
            isMenuToggleKey(keyCode) -> {
                togglePauseMenu(exitEditMode = isEditingLayout)
                true
            }

            !isPausedMenuOpen && !isEditingLayout && event != null -> retroView?.onKeyDown(keyCode, event) == true
            else -> false
        }
        return handled || super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean =
        (!isPausedMenuOpen && !isEditingLayout && !isBootSplashVisible &&
            event != null && retroView?.onKeyUp(keyCode, event) == true) ||
            super.onKeyUp(keyCode, event)

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
        (application as VelaApplication).controllerMonitor.onInputDeviceSeen(event?.device)
        return (!isPausedMenuOpen && !isEditingLayout && !isBootSplashVisible &&
            event != null && retroView?.onGenericMotionEvent(event) == true) ||
            super.onGenericMotionEvent(event)
    }

    private fun buildPlayerContent(effectiveShowTouch: Boolean): EmulatorPlayerContent = EmulatorPlayerContent(
        controllerLayout = coreSpec.controllerLayout,
        preparedData = preparedData,
        errorMessage = errorMessage,
        isPausedMenuOpen = isPausedMenuOpen,
        bootSplashTarget = GameLaunchTarget(
            title = game.title,
            systemBadge = coreSpec.shortBadge,
            systemId = game.systemId,
            artworkUri = artworkUri,
        ),
        showBootSplash = isBootSplashVisible,
        reduceMotion = reduceMotion,
        editState = TouchOverlayEditState(
            layout = touchLayout,
            isEditMode = isEditingLayout,
            selectedSlot = selectedLayoutSlot,
            onSelectSlot = { selectedLayoutSlot = it },
            onDragSlot = { slot, dx, dy -> touchLayout = touchLayout.withDelta(slot, dx, dy) },
            onAdjustScale = { delta -> touchLayout = touchLayout.withScaleDelta(selectedLayoutSlot, delta) },
            onAdjustOpacity = { delta -> touchLayout = touchLayout.withOpacityDelta(delta) },
            onResetLayout = {
                touchLayout = ConsoleTouchLayout()
                (application as VelaApplication).touchLayoutStorage.reset(game.systemId)
            },
            onSaveLayout = { togglePauseMenu(exitEditMode = true) },
        ),
        pauseState = EmulatorPauseState(
            gameTitle = game.title,
            coreSubtitle = "${coreSpec.shortBadge} · ${coreSpec.coreDisplayName}",
            fastForward = fastForward,
            showTouchControls = effectiveShowTouch,
            graphicsQuality = graphicsQuality,
            resolutionHint = EmulatorGraphicsResolver.resolutionHint(game.systemId, graphicsQuality),
            shaderPreset = shaderPreset,
            populatedSlots = populatedSlots,
            statusNotice = statusNotice,
        ),
    )

    private fun attachRetroView(view: GLRetroView) {
        retroView = view
        if (isBootSplashVisible) view.audioEnabled = false
        lifecycle.addObserver(view)
        lifecycleScope.launch {
            view.getGLRetroErrors().collect { code ->
                Log.e(TAG, "LibretroDroid error code=$code")
                isBootSplashVisible = false
                errorMessage = getString(R.string.emu_error_core_failed, code)
            }
        }
    }

    private fun prepareSession() {
        val velaApp = application as VelaApplication
        lifecycleScope.launch {
            val settings = velaApp.settingsRepository.settings.first()
            themeId = settings.themeId
            reduceMotion = settings.reduceMotion
            showTouchControls = settings.showTouchControls
            graphicsQuality = settings.emulatorGraphicsQuality
            shaderPreset = settings.emulatorShaderPreset
            populatedSlots = listOf(1, 2, 3).filter { velaApp.emulatorSaveStorage.hasState(game.id, it) }.toSet()
            val data = withContext(Dispatchers.IO) {
                touchLayout = velaApp.touchLayoutStorage.load(game.systemId)
                velaApp.biosSyncManager.ensureBundledCoreAssets(game.systemId)
                velaApp.biosSyncManager.syncFromSafFolder(settings.biosFolderUri)
                val vfs = velaApp.romLibraryScanner.openVirtualFiles(game)
                if (vfs.isEmpty()) return@withContext null
                val nativeFile = File(applicationInfo.nativeLibraryDir, coreSpec.coreLibraryName)
                val resolvedVars = EmulatorGraphicsResolver.resolveVariables(coreSpec, settings.emulatorGraphicsQuality)
                GLRetroViewData(this@EmulatorActivity).apply {
                    coreFilePath = if (nativeFile.isFile) nativeFile.absolutePath else coreSpec.coreLibraryName
                    gameVirtualFiles = vfs
                    systemDirectory = velaApp.biosSyncManager.systemDirectory.absolutePath
                    savesDirectory = velaApp.emulatorSaveStorage.savesDirectory.absolutePath
                    saveRAMState = velaApp.emulatorSaveStorage.loadSram(game.id)
                    variables = resolvedVars.map { (k, v) -> Variable(k, v) }.toTypedArray()
                    shader = settings.emulatorShaderPreset.toShaderConfig()
                    preferLowLatencyAudio = true
                }
            }
            if (data == null) {
                isBootSplashVisible = false
                errorMessage = getString(R.string.emu_error_open_rom)
            } else {
                preparedData = data
            }
        }
    }

    private fun buildPauseCallbacks(): EmulatorPauseCallbacks {
        val velaApp = application as VelaApplication
        val settings = velaApp.settingsRepository
        return EmulatorPauseCallbacks(
            onResume = { togglePauseMenu() },
            onSaveSlot = { slot ->
                lifecycleScope.launch {
                    val ok = performStateSlotIo(velaApp, retroView, game.id, slot, save = true)
                    populatedSlots = scanPopulatedSlots(velaApp, game.id)
                    statusNotice = getString(if (ok) R.string.emu_state_saved else R.string.emu_state_failed, slot)
                }
            },
            onLoadSlot = { slot ->
                lifecycleScope.launch {
                    val ok = performStateSlotIo(velaApp, retroView, game.id, slot, save = false)
                    statusNotice = getString(if (ok) R.string.emu_state_loaded else R.string.emu_state_empty, slot)
                    if (ok) togglePauseMenu()
                }
            },
            onSelectQuality = { quality ->
                graphicsQuality = quality
                applyQualityVariables(retroView, coreSpec, quality)
                val hint = EmulatorGraphicsResolver.resolutionHint(game.systemId, quality)
                statusNotice = getString(R.string.emu_graphics_applied, hint)
                lifecycleScope.launch { settings.update { it.copy(emulatorGraphicsQuality = quality) } }
            },
            onSelectShader = { preset ->
                shaderPreset = preset
                runCatching { retroView?.shader = preset.toShaderConfig() }
                lifecycleScope.launch { settings.update { it.copy(emulatorShaderPreset = preset) } }
            },
            onToggleFastForward = {
                fastForward = !fastForward
                if (!isPausedMenuOpen && !isEditingLayout) retroView?.frameSpeed = if (fastForward) 2 else 1
            },
            onToggleTouchControls = {
                touchControlsManuallyOverridden = true
                showTouchControls = !showTouchControls
                lifecycleScope.launch { settings.update { it.copy(showTouchControls = showTouchControls) } }
            },
            onEditLayout = {
                isPausedMenuOpen = false
                isEditingLayout = true
                showTouchControls = true
                selectedLayoutSlot = TouchControlSlot.DPAD
            },
            onReset = { retroView?.reset(); togglePauseMenu() },
            onExit = {
                if (errorMessage == null && preparedData != null) persistSramSafely(velaApp, game.id, retroView)
                finish()
            },
        )
    }

    private fun togglePauseMenu(exitEditMode: Boolean = false) {
        if (exitEditMode) {
            isEditingLayout = false
            isPausedMenuOpen = false
            val velaApp = application as VelaApplication
            lifecycleScope.launch(Dispatchers.IO) { velaApp.touchLayoutStorage.save(game.systemId, touchLayout) }
        } else {
            isPausedMenuOpen = !isPausedMenuOpen
        }
        statusNotice = null
        val paused = isPausedMenuOpen || isEditingLayout
        retroView?.audioEnabled = !paused
        retroView?.frameSpeed = if (paused) 0 else if (fastForward) 2 else 1
    }

    companion object {
        private const val EXTRA_GAME_ID = "vela.emu.id"
        private const val EXTRA_SYSTEM_CODE = "vela.emu.system"
        private const val EXTRA_TITLE = "vela.emu.title"
        private const val EXTRA_CONTENT_URI = "vela.emu.uri"
        private const val EXTRA_FILE_NAME = "vela.emu.file"
        private const val EXTRA_FOLDER_URI = "vela.emu.folder"
        private const val EXTRA_ARTWORK_URI = "vela.emu.artwork"

        fun createIntent(context: Context, game: EmulatedGame, artworkUri: String? = null): Intent =
            Intent(context, EmulatorActivity::class.java).apply {
                putExtra(EXTRA_GAME_ID, game.id)
                putExtra(EXTRA_SYSTEM_CODE, game.systemId.code)
                putExtra(EXTRA_TITLE, game.title)
                putExtra(EXTRA_CONTENT_URI, game.contentUri)
                putExtra(EXTRA_FILE_NAME, game.fileName)
                putExtra(EXTRA_FOLDER_URI, game.folderUri)
                putExtra(EXTRA_ARTWORK_URI, artworkUri ?: game.coverArtworkUri)
            }

        private fun parseLaunchGame(intent: Intent): EmulatedGame? {
            val id = intent.getStringExtra(EXTRA_GAME_ID)
            val sys = EmulatedSystemId.fromCode(intent.getStringExtra(EXTRA_SYSTEM_CODE).orEmpty())
            val title = intent.getStringExtra(EXTRA_TITLE)
            val uri = intent.getStringExtra(EXTRA_CONTENT_URI)
            val file = intent.getStringExtra(EXTRA_FILE_NAME)
            val folder = intent.getStringExtra(EXTRA_FOLDER_URI)
            val valid = listOf(id, sys, title, uri, file).all { it != null }
            return if (valid) EmulatedGame(id!!, sys!!, title!!, uri!!, file!!, folder, 0L) else null
        }
    }
}

private fun configureImmersiveWindow(activity: ComponentActivity) {
    activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    WindowCompat.setDecorFitsSystemWindows(activity.window, false)
    WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
        hide(WindowInsetsCompat.Type.systemBars())
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

private fun buildTouchInput(retroViewProvider: () -> GLRetroView?): TouchGamepadInput = TouchGamepadInput(
    onKeyEvent = { action, keyCode -> retroViewProvider()?.sendKeyEvent(action, keyCode, 0) },
    onDpadAxis = { x, y -> retroViewProvider()?.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y, 0) },
    onAnalogLeft = { x, y -> retroViewProvider()?.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, x, y, 0) },
    onAnalogRight = { x, y -> retroViewProvider()?.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, x, y, 0) },
)

private fun applyQualityVariables(
    view: GLRetroView?,
    coreSpec: EmulatorCoreSpec,
    quality: EmulatorGraphicsQuality,
) {
    val vars = EmulatorGraphicsResolver.resolveVariables(coreSpec, quality)
        .map { (k, v) -> Variable(k, v) }.toTypedArray()
    runCatching { view?.updateVariables(*vars) }
}

private fun isMenuToggleKey(keyCode: Int): Boolean =
    keyCode == KeyEvent.KEYCODE_BUTTON_MODE ||
        keyCode == KeyEvent.KEYCODE_MENU ||
        keyCode == KeyEvent.KEYCODE_ESCAPE

private fun scanPopulatedSlots(velaApp: VelaApplication, gameId: String): Set<Int> =
    listOf(1, 2, 3).filter { velaApp.emulatorSaveStorage.hasState(gameId, it) }.toSet()

private suspend fun performStateSlotIo(
    velaApp: VelaApplication,
    view: GLRetroView?,
    gameId: String,
    slot: Int,
    save: Boolean,
): Boolean {
    if (view == null) return false
    return withContext(Dispatchers.IO) {
        if (save) {
            runCatching { velaApp.emulatorSaveStorage.writeState(gameId, slot, view.serializeState()) }
                .getOrDefault(false)
        } else {
            val bytes = velaApp.emulatorSaveStorage.loadState(gameId, slot)
            bytes != null && runCatching { view.unserializeState(bytes) }.getOrDefault(false)
        }
    }
}

private fun persistSramSafely(velaApp: VelaApplication, gameId: String, view: GLRetroView?) {
    if (view == null) return
    runCatching {
        val sram = view.serializeSRAM()
        if (sram.isNotEmpty()) velaApp.emulatorSaveStorage.writeSram(gameId, sram)
    }.onFailure { Log.w(TAG, "Failed saving SRAM", it) }
}
