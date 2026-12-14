package org.medhatk.vela

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.medhatk.vela.core.input.KeyEventMapper
import org.medhatk.vela.core.input.RepeatDirectionController
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.ui.home.HomeCallbacks
import org.medhatk.vela.ui.home.HomeExternalEvent
import org.medhatk.vela.ui.home.HomeScreen
import org.medhatk.vela.ui.home.HomeViewModel

class MainActivity : ComponentActivity() {

    private lateinit var homeViewModel: HomeViewModel
    private val stickRepeater = RepeatDirectionController()
    private var lastMotionTimeMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBars(isDarkTheme = true)

        val velaApp = application as VelaApplication
        homeViewModel = ViewModelProvider(
            this,
            HomeViewModel.factory(
                appRepository = velaApp.appRepository,
                metadataRepository = velaApp.metadataRepository,
                settingsRepository = velaApp.settingsRepository,
                systemStatusFlow = velaApp.systemStatusRepository.observeStatus(),
            ),
        )[HomeViewModel::class.java]

        setContent {
            val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val themeSpec = VelaThemeRegistry.byId(uiState.settings.themeId)

            LaunchedEffect(themeSpec.isDark) {
                applySystemBars(isDarkTheme = themeSpec.isDark)
            }

            LaunchedEffect(homeViewModel) {
                homeViewModel.externalEvents.collect(::handleExternalEvent)
            }

            // A launcher root must absorb system Back so it never finishes to an empty stack.
            BackHandler(enabled = true) {
                homeViewModel.onAction(VelaAction.Back)
            }

            val callbacks = remember(velaApp, homeViewModel) {
                HomeCallbacks(
                    loadIcon = { item ->
                        velaApp.iconProvider.loadIcon(item)
                            ?.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
                            ?.asImageBitmap()
                    },
                    loadAccent = velaApp.accentExtractor::extractAccent,
                    onSelectTab = homeViewModel::selectTab,
                    onSelectIndex = homeViewModel::selectIndex,
                    onActivateCard = homeViewModel::activateCard,
                    onOpenOptions = { homeViewModel.onAction(VelaAction.Options) },
                    onSelectOption = homeViewModel::executeOption,
                    onDismissOptions = { homeViewModel.onAction(VelaAction.Back) },
                    onExitMoveMode = { homeViewModel.onAction(VelaAction.Back) },
                    onSelectTheme = homeViewModel::selectTheme,
                    onToggleThemeStrip = { homeViewModel.onAction(VelaAction.QuickSettings) },
                    onDismissError = homeViewModel::clearLaunchError,
                )
            }

            VelaTheme(
                themeId = uiState.settings.themeId,
                reduceMotion = uiState.settings.reduceMotion,
            ) {
                HomeScreen(uiState = uiState, callbacks = callbacks)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeViewModel.onHomePressed()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val swapped = homeViewModel.uiState.value.focusState.confirmSwapped
        val mapped = KeyEventMapper.mapKeyCode(
            keyCode = keyCode,
            confirmSwapped = swapped,
            isRepeat = event.repeatCount > 0,
        )
        return if (mapped != null) {
            homeViewModel.onAction(mapped)
            true
        } else {
            super.onKeyDown(keyCode, event)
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
        val direction = KeyEventMapper.mapAnalogAxis(axisX, axisY)
        stickRepeater.update(direction, dt)?.let(homeViewModel::onAction)
        return true
    }

    private fun handleExternalEvent(event: HomeExternalEvent) {
        val intent = when (event) {
            is HomeExternalEvent.OpenAppInfo -> Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", event.packageName, null),
            )

            is HomeExternalEvent.RequestUninstall -> Intent(
                Intent.ACTION_DELETE,
                Uri.fromParts("package", event.packageName, null),
            )
        }
        try {
            startActivity(intent)
        } catch (ex: ActivityNotFoundException) {
            Log.w(TAG, "No activity available for $event", ex)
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
        const val ICON_SIZE_PX = 144
    }
}
