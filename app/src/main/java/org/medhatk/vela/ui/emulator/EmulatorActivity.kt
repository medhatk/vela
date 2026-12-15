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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.Variable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medhatk.vela.R
import org.medhatk.vela.VelaApplication
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.domain.EmulatedGame
import org.medhatk.vela.emulation.EmulatedSystemId
import org.medhatk.vela.emulation.EmulatorCoreRegistry
import org.medhatk.vela.emulation.EmulatorCoreSpec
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
    private var fastForward by mutableStateOf(false)
    private var showTouchControls by mutableStateOf(true)
    private var themeId by mutableStateOf(VelaThemeId.VELA_DEEP)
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
        coreSpec = EmulatorCoreRegistry.bySystem(game.systemId)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (errorMessage != null || preparedData == null) {
                    finish()
                } else {
                    togglePauseMenu()
                }
            }
        })
        prepareSession()
        setContent {
            VelaTheme(themeId = themeId, reduceMotion = false) {
                EmulatorPlayerHost(
                    state = EmulatorPlayerContent(
                        controllerLayout = coreSpec.controllerLayout,
                        preparedData = preparedData,
                        errorMessage = errorMessage,
                        isPausedMenuOpen = isPausedMenuOpen,
                        pauseState = EmulatorPauseState(
                            gameTitle = game.title,
                            coreSubtitle = "${coreSpec.shortBadge} · ${coreSpec.coreDisplayName}",
                            fastForward = fastForward,
                            showTouchControls = showTouchControls,
                            populatedSlots = populatedSlots,
                            statusNotice = statusNotice,
                        ),
                    ),
                    onAttachRetroView = ::attachRetroView,
                    touchInput = TouchGamepadInput(
                        onKeyEvent = { action, keyCode -> retroView?.sendKeyEvent(action, keyCode, 0) },
                        onDpadAxis = { x, y -> retroView?.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y, 0) },
                        onAnalogLeft = { x, y ->
                            retroView?.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, x, y, 0)
                        },
                        onAnalogRight = { x, y ->
                            retroView?.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, x, y, 0)
                        },
                    ),
                    onOpenMenu = ::togglePauseMenu,
                    pauseCallbacks = buildPauseCallbacks(),
                )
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
        val handled = when {
            keyCode == KeyEvent.KEYCODE_BUTTON_MODE || keyCode == KeyEvent.KEYCODE_ESCAPE -> {
                togglePauseMenu()
                true
            }

            !isPausedMenuOpen && event != null -> retroView?.onKeyDown(keyCode, event) == true
            else -> false
        }
        return handled || super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean =
        (!isPausedMenuOpen && event != null && retroView?.onKeyUp(keyCode, event) == true) ||
            super.onKeyUp(keyCode, event)

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean =
        (!isPausedMenuOpen && event != null && retroView?.onGenericMotionEvent(event) == true) ||
            super.onGenericMotionEvent(event)

    private fun attachRetroView(view: GLRetroView) {
        retroView = view
        lifecycle.addObserver(view)
        lifecycleScope.launch {
            view.getGLRetroErrors().collect { code ->
                Log.e(TAG, "LibretroDroid error code=$code")
                errorMessage = getString(R.string.emu_error_core_failed, code)
            }
        }
    }

    private fun prepareSession() {
        val velaApp = application as VelaApplication
        lifecycleScope.launch {
            val settings = velaApp.settingsRepository.settings.first()
            themeId = settings.themeId
            showTouchControls = settings.showTouchControls
            populatedSlots = listOf(1, 2, 3).filter { velaApp.emulatorSaveStorage.hasState(game.id, it) }.toSet()
            val data = withContext(Dispatchers.IO) {
                velaApp.biosSyncManager.ensureBundledCoreAssets(game.systemId)
                velaApp.biosSyncManager.syncFromSafFolder(settings.biosFolderUri)
                val vfs = velaApp.romLibraryScanner.openVirtualFiles(game)
                if (vfs.isEmpty()) return@withContext null
                val nativeFile = File(applicationInfo.nativeLibraryDir, coreSpec.coreLibraryName)
                GLRetroViewData(this@EmulatorActivity).apply {
                    coreFilePath = if (nativeFile.isFile) nativeFile.absolutePath else coreSpec.coreLibraryName
                    gameVirtualFiles = vfs
                    systemDirectory = velaApp.biosSyncManager.systemDirectory.absolutePath
                    savesDirectory = velaApp.emulatorSaveStorage.savesDirectory.absolutePath
                    saveRAMState = velaApp.emulatorSaveStorage.loadSram(game.id)
                    variables = coreSpec.defaultVariables.map { (k, v) -> Variable(k, v) }.toTypedArray()
                    preferLowLatencyAudio = true
                }
            }
            if (data == null) errorMessage = getString(R.string.emu_error_open_rom) else preparedData = data
        }
    }

    private fun buildPauseCallbacks() = EmulatorPauseCallbacks(
        onResume = ::togglePauseMenu,
        onSaveSlot = { slot -> handleStateSlot(slot, save = true) },
        onLoadSlot = { slot -> handleStateSlot(slot, save = false) },
        onToggleFastForward = {
            fastForward = !fastForward
            if (!isPausedMenuOpen) retroView?.frameSpeed = if (fastForward) 2 else 1
        },
        onToggleTouchControls = {
            showTouchControls = !showTouchControls
            val velaApp = application as VelaApplication
            lifecycleScope.launch {
                velaApp.settingsRepository.update { it.copy(showTouchControls = showTouchControls) }
            }
        },
        onReset = {
            retroView?.reset()
            togglePauseMenu()
        },
        onExit = {
            if (errorMessage == null && preparedData != null) {
                persistSramSafely(application as VelaApplication, game.id, retroView)
            }
            finish()
        },
    )

    private fun togglePauseMenu() {
        isPausedMenuOpen = !isPausedMenuOpen
        statusNotice = null
        retroView?.audioEnabled = !isPausedMenuOpen
        retroView?.frameSpeed = if (isPausedMenuOpen) 0 else if (fastForward) 2 else 1
    }

    private fun handleStateSlot(slot: Int, save: Boolean) {
        val view = retroView ?: return
        val velaApp = application as VelaApplication
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                if (save) {
                    runCatching { velaApp.emulatorSaveStorage.writeState(game.id, slot, view.serializeState()) }
                        .getOrDefault(false)
                } else {
                    val bytes = velaApp.emulatorSaveStorage.loadState(game.id, slot) ?: return@withContext false
                    runCatching { view.unserializeState(bytes) }.getOrDefault(false)
                }
            }
            if (save) {
                populatedSlots = listOf(1, 2, 3).filter { velaApp.emulatorSaveStorage.hasState(game.id, it) }.toSet()
                statusNotice = getString(if (ok) R.string.emu_state_saved else R.string.emu_state_failed, slot)
            } else {
                statusNotice = getString(if (ok) R.string.emu_state_loaded else R.string.emu_state_empty, slot)
                if (ok) togglePauseMenu()
            }
        }
    }

    companion object {
        private const val EXTRA_GAME_ID = "vela.emu.id"
        private const val EXTRA_SYSTEM_CODE = "vela.emu.system"
        private const val EXTRA_TITLE = "vela.emu.title"
        private const val EXTRA_CONTENT_URI = "vela.emu.uri"
        private const val EXTRA_FILE_NAME = "vela.emu.file"
        private const val EXTRA_FOLDER_URI = "vela.emu.folder"

        fun createIntent(context: Context, game: EmulatedGame): Intent =
            Intent(context, EmulatorActivity::class.java).apply {
                putExtra(EXTRA_GAME_ID, game.id)
                putExtra(EXTRA_SYSTEM_CODE, game.systemId.code)
                putExtra(EXTRA_TITLE, game.title)
                putExtra(EXTRA_CONTENT_URI, game.contentUri)
                putExtra(EXTRA_FILE_NAME, game.fileName)
                putExtra(EXTRA_FOLDER_URI, game.folderUri)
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

private fun persistSramSafely(velaApp: VelaApplication, gameId: String, view: GLRetroView?) {
    if (view == null) return
    runCatching {
        val sram = view.serializeSRAM()
        if (sram.isNotEmpty()) velaApp.emulatorSaveStorage.writeSram(gameId, sram)
    }.onFailure { Log.w(TAG, "Failed saving SRAM", it) }
}
