package org.medhatk.vela.ui.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.medhatk.vela.core.input.VelaAction
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.AppMetadataRepository
import org.medhatk.vela.domain.AppRepository
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.TabOverride

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_partitionsGamesAndAppsAndUpdatesLive() = runTest {
        val repo = FakeAppRepository()
        val viewModel = createViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val racer = sampleItem("org.example.racer", "Racer", isGame = true)
        val notes = sampleItem("org.example.notes", "Notes", isGame = false)

        repo.emitApps(listOf(racer, notes))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(VelaTab.GAMES, viewModel.uiState.value.focusState.tab)
        assertEquals(listOf(racer.key, HomeRowCard.LIBRARY_CARD_KEY), viewModel.uiState.value.cards.map { it.cardKey })

        viewModel.onAction(VelaAction.TabNext)
        advanceUntilIdle()
        assertEquals(VelaTab.APPS, viewModel.uiState.value.focusState.tab)
        assertEquals(listOf(notes.key), viewModel.uiState.value.cards.map { it.cardKey })

        collectJob.cancel()
    }

    @Test
    fun optionsSheet_pinsOverridesTabAndEmitsExternalEvents() = runTest {
        val repo = FakeAppRepository()
        val meta = FakeMetadataRepository()
        val viewModel = createViewModel(repo, meta)
        val events = mutableListOf<HomeExternalEvent>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.externalEvents.collect { events.add(it) }
        }

        val game = sampleItem("org.example.game", "Arcade", isGame = true)
        repo.emitApps(listOf(game))
        advanceUntilIdle()

        viewModel.onAction(VelaAction.Options)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.optionsSheet)

        viewModel.executeOption(ItemOptionAction.TOGGLE_PIN)
        advanceUntilIdle()
        assertTrue(meta.current()[game.key]?.isPinned == true)

        viewModel.onAction(VelaAction.Options)
        advanceUntilIdle()
        viewModel.executeOption(ItemOptionAction.APP_INFO)
        advanceUntilIdle()
        assertEquals(listOf(HomeExternalEvent.OpenAppInfo(game.packageName)), events)

        viewModel.onAction(VelaAction.Options)
        advanceUntilIdle()
        viewModel.executeOption(ItemOptionAction.TOGGLE_GAME_OVERRIDE)
        advanceUntilIdle()
        assertEquals(TabOverride.APPS, meta.current()[game.key]?.tabOverride)

        collectJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun launchFailure_setsAndClearsErrorWhileTrailingLibraryCardSwitchesTab() = runTest {
        val repo = FakeAppRepository(launchSucceeds = false)
        val viewModel = createViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val game = sampleItem("org.example.broken", "Broken Game", isGame = true)
        repo.emitApps(listOf(game))
        advanceUntilIdle()

        viewModel.onAction(VelaAction.Confirm)
        advanceUntilIdle()
        assertEquals("Broken Game", viewModel.uiState.value.failedLaunchLabel)

        viewModel.clearLaunchError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.failedLaunchLabel)

        // Move right onto trailing LibraryShortcutCard and confirm -> jumps to LIBRARY tab
        viewModel.onAction(VelaAction.Move(VelaAction.Direction.RIGHT))
        advanceUntilIdle()
        viewModel.onAction(VelaAction.Confirm)
        advanceUntilIdle()
        assertEquals(VelaTab.LIBRARY, viewModel.uiState.value.focusState.tab)

        viewModel.onHomePressed()
        advanceUntilIdle()
        assertEquals(VelaTab.GAMES, viewModel.uiState.value.focusState.tab)
        assertEquals(1L, viewModel.uiState.value.homeResetCount)

        collectJob.cancel()
    }

    private fun createViewModel(
        repo: FakeAppRepository,
        meta: FakeMetadataRepository = FakeMetadataRepository(),
        settings: FakeSettingsRepository = FakeSettingsRepository(),
    ): HomeViewModel = HomeViewModel(
        appRepository = repo,
        metadataRepository = meta,
        settingsRepository = settings,
        systemStatusFlow = flowOf(SystemStatusSnapshot(clockText = "12:00", batteryPercent = 85)),
    )

    private fun sampleItem(
        packageName: String,
        label: String,
        isGame: Boolean = false,
    ): LaunchItem = LaunchItem(
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        label = label,
        userSerialNumber = 0L,
        isWorkProfile = false,
        isSystemGame = isGame,
        firstInstallTimeMillis = 1_000L,
    )

    private class FakeAppRepository(
        var launchSucceeds: Boolean = true,
    ) : AppRepository {
        private val _apps = MutableStateFlow<List<LaunchItem>>(emptyList())
        private val _isLoading = MutableStateFlow(true)

        override val apps: StateFlow<List<LaunchItem>> = _apps
        override val isLoading: StateFlow<Boolean> = _isLoading

        fun emitApps(items: List<LaunchItem>) {
            _apps.value = items
            _isLoading.value = false
        }

        override fun refresh() = Unit
        override fun launch(item: LaunchItem): Boolean = launchSucceeds
    }

    private class FakeMetadataRepository : AppMetadataRepository {
        private val state = MutableStateFlow<Map<String, AppMetadata>>(emptyMap())
        override val metadataByKey: Flow<Map<String, AppMetadata>> = state

        fun current(): Map<String, AppMetadata> = state.value

        override suspend fun setPinned(itemKey: String, pinned: Boolean) {
            state.update { map ->
                val cur = map[itemKey] ?: AppMetadata(itemKey)
                map + (itemKey to cur.copy(isPinned = pinned, pinOrder = if (pinned) 0 else Int.MAX_VALUE))
            }
        }

        override suspend fun updatePinOrders(orderedKeys: List<String>) {
            state.update { map ->
                val mutable = map.toMutableMap()
                orderedKeys.forEachIndexed { idx, key ->
                    val cur = mutable[key] ?: AppMetadata(key)
                    mutable[key] = cur.copy(pinOrder = idx)
                }
                mutable
            }
        }

        override suspend fun setTabOverride(itemKey: String, override: TabOverride) {
            state.update { map ->
                val cur = map[itemKey] ?: AppMetadata(itemKey)
                map + (itemKey to cur.copy(tabOverride = override))
            }
        }

        override suspend fun recordLaunch(itemKey: String, timestampMillis: Long) {
            state.update { map ->
                val cur = map[itemKey] ?: AppMetadata(itemKey)
                map + (itemKey to cur.copy(lastLaunchedAtMillis = timestampMillis))
            }
        }
    }

    private class FakeSettingsRepository : LauncherSettingsRepository {
        private val state = MutableStateFlow(LauncherSettings())
        override val settings: Flow<LauncherSettings> = state

        override suspend fun setThemeId(themeId: VelaThemeId) {
            state.update { it.copy(themeId = themeId) }
        }

        override suspend fun setReduceMotion(enabled: Boolean) {
            state.update { it.copy(reduceMotion = enabled) }
        }

        override suspend fun setConfirmSwapped(swapped: Boolean) {
            state.update { it.copy(confirmSwapped = swapped) }
        }

        override suspend fun setShowAllGamesOnHome(showAll: Boolean) {
            state.update { it.copy(showAllGamesOnHome = showAll) }
        }
    }
}
