package org.medhatk.vela

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.medhatk.vela.core.input.KeyEventMapper
import org.medhatk.vela.core.input.RepeatDirectionController
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeRegistry
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.ui.home.CategoryIntent
import org.medhatk.vela.ui.home.HomeCallbacks
import org.medhatk.vela.ui.home.HomeExternalEvent
import org.medhatk.vela.ui.home.HomeScreen
import org.medhatk.vela.ui.home.HomeViewModel
import org.medhatk.vela.ui.library.CategoryPickerCallbacks
import org.medhatk.vela.ui.search.SearchCallbacks

class MainActivity : ComponentActivity() {

    private lateinit var homeViewModel: HomeViewModel
    private val stickRepeater = RepeatDirectionController()
    private var lastMotionTimeMs: Long = 0L
    private var pendingBgCategoryId: String? = null

    private val categoryBgPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val categoryId = pendingBgCategoryId
        pendingBgCategoryId = null
        if (categoryId != null && uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (ex: SecurityException) {
                Log.w(TAG, "Persistable URI permission unavailable for $uri", ex)
            }
            homeViewModel.onCategoryIntent(CategoryIntent.SetBackground(categoryId, uri.toString()))
        }
    }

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
                categoryRepository = velaApp.categoryRepository,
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

            val callbacks = remember(velaApp, homeViewModel) { buildHomeCallbacks(velaApp) }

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
        val state = homeViewModel.uiState.value
        val textOverlayOpen = state.searchState != null ||
            state.categoryPicker != null ||
            state.categoryAssign != null
        if (textOverlayOpen && keyCode !in TEXT_OVERLAY_NAV_KEYS) {
            return super.onKeyDown(keyCode, event)
        }
        val mapped = KeyEventMapper.mapKeyCode(
            keyCode = keyCode,
            confirmSwapped = state.focusState.confirmSwapped,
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

    private fun buildHomeCallbacks(velaApp: VelaApplication): HomeCallbacks {
        val loadIcon: (org.medhatk.vela.domain.LaunchItem) -> ImageBitmap? = { item ->
            velaApp.iconProvider.loadIcon(item)
                ?.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
                ?.asImageBitmap()
        }
        return HomeCallbacks(
            loadIcon = loadIcon,
            loadAccent = velaApp.accentExtractor::extractAccent,
            loadBackgroundBitmap = ::decodeBackgroundBitmap,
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
            onOpenCategories = { homeViewModel.onAction(VelaAction.Categories) },
            onToggleLibrarySort = { homeViewModel.onCategoryIntent(CategoryIntent.ToggleLibrarySort) },
            onOpenSearch = { homeViewModel.onAction(VelaAction.Search) },
            categoryPicker = CategoryPickerCallbacks(
                onSelectCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Select(it)) },
                onCreateCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Create(it)) },
                onRenameCategory = { id, name -> homeViewModel.onCategoryIntent(CategoryIntent.Rename(id, name)) },
                onDeleteCategory = { homeViewModel.onCategoryIntent(CategoryIntent.Delete(it)) },
                onPickBackground = { homeViewModel.onCategoryIntent(CategoryIntent.RequestPickBackground(it)) },
                onDismiss = { homeViewModel.onAction(VelaAction.Back) },
            ),
            onToggleAssignCategory = { homeViewModel.onCategoryIntent(CategoryIntent.ToggleAssign(it)) },
            onCreateAndAssignCategory = { homeViewModel.onCategoryIntent(CategoryIntent.CreateAndAssign(it)) },
            onDismissCategoryAssign = { homeViewModel.onAction(VelaAction.Back) },
            search = SearchCallbacks(
                loadIcon = loadIcon,
                onQueryChange = homeViewModel::onSearchQueryChange,
                onLaunch = { item ->
                    homeViewModel.activateCard(
                        HomeRowCard.AppCard(item, AppMetadata(item.key), item.isSystemGame),
                    )
                },
                onClose = { homeViewModel.onAction(VelaAction.Back) },
            ),
        )
    }

    private fun handleExternalEvent(event: HomeExternalEvent) {
        when (event) {
            is HomeExternalEvent.PickCategoryBackground -> {
                pendingBgCategoryId = event.categoryId
                try {
                    categoryBgPicker.launch(arrayOf("image/*"))
                } catch (ex: ActivityNotFoundException) {
                    Log.w(TAG, "No document picker available for category background", ex)
                }
            }

            is HomeExternalEvent.OpenAppInfo -> launchActivitySafely(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", event.packageName, null),
                ),
            )

            is HomeExternalEvent.RequestUninstall -> launchActivitySafely(
                Intent(Intent.ACTION_DELETE, Uri.fromParts("package", event.packageName, null)),
            )
        }
    }

    private fun launchActivitySafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (ex: ActivityNotFoundException) {
            Log.w(TAG, "No activity available for $intent", ex)
        }
    }

    private fun decodeBackgroundBitmap(uriString: String): ImageBitmap? = runCatching {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        val sample = (maxDim / MAX_BG_DIMENSION_PX).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
        }
    }.getOrNull()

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
        const val MAX_BG_DIMENSION_PX = 1280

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
