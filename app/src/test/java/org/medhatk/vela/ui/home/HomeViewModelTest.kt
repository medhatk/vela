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
import org.medhatk.vela.domain.BatteryDisplayMode
import org.medhatk.vela.domain.Category
import org.medhatk.vela.domain.CategoryRepository
import org.medhatk.vela.domain.ClockFormatMode
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LauncherSettings
import org.medhatk.vela.domain.LauncherSettingsRepository
import org.medhatk.vela.domain.LibrarySortMode
import org.medhatk.vela.domain.TabOverride
import org.medhatk.vela.ui.settings.SettingsIntent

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
        assertEquals(
            VelaTab.System(org.medhatk.vela.emulation.EmulatedSystemId.PS1),
            viewModel.uiState.value.focusState.tab,
        )

        viewModel.selectTab(VelaTab.APPS)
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
    fun categories_filterIndependentlyPerTabAndFallBackOnDelete() = runTest {
        val repo = FakeAppRepository()
        val categories = FakeCategoryRepository()
        val settings = FakeSettingsRepository()
        val viewModel = createViewModel(repo, settings = settings, categories = categories)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val rpg = sampleItem("org.game.rpg", "Chrono", isGame = true)
        val racer = sampleItem("org.game.racer", "Drift", isGame = true)
        val calc = sampleItem("org.app.calc", "Calc", isGame = false)
        repo.emitApps(listOf(rpg, racer, calc))
        advanceUntilIdle()

        viewModel.onAction(VelaAction.Options)
        advanceUntilIdle()
        viewModel.executeOption(ItemOptionAction.ADD_TO_CATEGORY)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.categoryAssign)

        viewModel.onCategoryIntent(CategoryIntent.CreateAndAssign("RPG"))
        advanceUntilIdle()
        val rpgCatId = categories.currentCategories().first().id
        viewModel.onAction(VelaAction.Back)
        advanceUntilIdle()

        // Filter Games tab by RPG -> shows Chrono + Library card, activeCategoryName == "RPG"
        viewModel.onCategoryIntent(CategoryIntent.Select(rpgCatId))
        advanceUntilIdle()
        assertEquals("RPG", viewModel.uiState.value.activeCategoryName)
        assertEquals(listOf(rpg.key, HomeRowCard.LIBRARY_CARD_KEY), viewModel.uiState.value.cards.map { it.cardKey })

        // Library tab stays unfiltered ("All") independently of Games tab
        viewModel.selectTab(VelaTab.LIBRARY)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.activeCategoryName)
        assertEquals(3, viewModel.uiState.value.cards.size)

        // Toggle Library sort mode -> switches to RECENTLY_ADDED
        viewModel.onCategoryIntent(CategoryIntent.ToggleLibrarySort)
        advanceUntilIdle()
        assertEquals(LibrarySortMode.RECENTLY_ADDED, viewModel.uiState.value.libraryHeader.sortMode)

        // Deleting active Games category cleanly falls back to All
        viewModel.selectTab(VelaTab.GAMES)
        advanceUntilIdle()
        viewModel.onCategoryIntent(CategoryIntent.Delete(rpgCatId))
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.activeCategoryName)
        assertEquals(3, viewModel.uiState.value.cards.size)

        collectJob.cancel()
    }

    @Test
    fun search_filtersLiveAndLaunchesSelectedApp() = runTest {
        val repo = FakeAppRepository()
        val viewModel = createViewModel(repo)
        val events = mutableListOf<HomeExternalEvent>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.externalEvents.collect { events.add(it) }
        }

        val alpha = sampleItem("org.app.alpha", "Alpha Music", isGame = false)
        val beta = sampleItem("org.app.beta", "Beta Racer", isGame = true)
        repo.emitApps(listOf(alpha, beta))
        advanceUntilIdle()

        viewModel.onAction(VelaAction.Search)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.searchState)
        assertEquals(2, viewModel.uiState.value.searchState?.results?.size)

        viewModel.onSearchQueryChange("racer")
        advanceUntilIdle()
        assertEquals(listOf(beta.key), viewModel.uiState.value.searchState?.results?.map { it.key })

        viewModel.onAction(VelaAction.Confirm)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.searchState)
        assertEquals(listOf(HomeExternalEvent.LaunchAndroidGame(beta)), events)

        viewModel.activateCard(
            HomeRowCard.AppCard(beta, AppMetadata(beta.key), isGameEffective = true),
            bypassGameSplash = true,
        )
        advanceUntilIdle()
        assertEquals(beta.key, repo.lastLaunchedKey)

        eventJob.cancel()
        collectJob.cancel()
    }

    @Test
    fun resumePosition_restoresPersistedTabAndCardOnStartup() = runTest {
        val alpha = sampleItem("org.app.alpha", "Alpha", isGame = false)
        val zeta = sampleItem("org.app.zeta", "Zeta", isGame = false)
        val settings = FakeSettingsRepository(
            initial = LauncherSettings(lastTab = VelaTab.LIBRARY, lastSelectedKey = zeta.key),
        )
        val repo = FakeAppRepository()
        val viewModel = createViewModel(repo, settings = settings)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        repo.emitApps(listOf(alpha, zeta))
        advanceUntilIdle()

        assertEquals(VelaTab.LIBRARY, viewModel.uiState.value.focusState.tab)
        assertEquals(1, viewModel.uiState.value.focusState.selectedIndex)

        collectJob.cancel()
    }

    @Test
    fun launchFailure_setsAndClearsErrorWhileTrailingLibraryCardSwitchesTab() = runTest {
        val repo = FakeAppRepository(launchSucceeds = false)
        val viewModel = createViewModel(repo)
        val events = mutableListOf<HomeExternalEvent>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.externalEvents.collect { events.add(it) }
        }

        val game = sampleItem("org.example.broken", "Broken Game", isGame = true)
        repo.emitApps(listOf(game))
        advanceUntilIdle()

        viewModel.onAction(VelaAction.Confirm)
        advanceUntilIdle()
        assertEquals(listOf(HomeExternalEvent.LaunchAndroidGame(game)), events)

        viewModel.activateCard(
            HomeRowCard.AppCard(game, AppMetadata(game.key), isGameEffective = true),
            bypassGameSplash = true,
        )
        advanceUntilIdle()
        assertEquals("Broken Game", viewModel.uiState.value.failedLaunchLabel)

        viewModel.clearLaunchError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.failedLaunchLabel)

        viewModel.onAction(VelaAction.Move(VelaAction.Direction.RIGHT))
        advanceUntilIdle()
        viewModel.onAction(VelaAction.Confirm)
        advanceUntilIdle()
        eventJob.cancel()
        assertEquals(VelaTab.LIBRARY, viewModel.uiState.value.focusState.tab)

        viewModel.onHomePressed()
        advanceUntilIdle()
        assertEquals(VelaTab.GAMES, viewModel.uiState.value.focusState.tab)
        assertEquals(1L, viewModel.uiState.value.homeResetCount)

        collectJob.cancel()
    }

    @Test
    fun controlCenter_opensAndClosesCleanlyViaActions() = runTest {
        val repo = FakeAppRepository()
        val viewModel = createViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        repo.emitApps(listOf(sampleItem("org.example.app", "Sample", isGame = true)))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isControlCenterOpen)

        viewModel.onAction(VelaAction.ControlCenter)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isControlCenterOpen)

        viewModel.onAction(VelaAction.Back)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isControlCenterOpen)

        // Open Standby directly from Control Center, toggle low-power OLED, and wake with any key
        viewModel.onAction(VelaAction.ControlCenter)
        advanceUntilIdle()
        viewModel.onAction(VelaAction.Standby)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isControlCenterOpen)
        assertTrue(viewModel.uiState.value.isStandbyOpen)

        viewModel.onAction(VelaAction.ToggleStandbyLowPower)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.settings.standbyLowPower)
        assertTrue(viewModel.uiState.value.isStandbyOpen)

        viewModel.onAction(VelaAction.Confirm)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isStandbyOpen)

        collectJob.cancel()
    }

    @Test
    fun settings_updatesPreferencesDeduplicatesAppsAndEmitsLanguageEvent() = runTest {
        val repo = FakeAppRepository()
        val viewModel = createViewModel(repo)
        val events = mutableListOf<HomeExternalEvent>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.externalEvents.collect { events.add(it) }
        }

        val first = sampleItem("org.example.notes1", "Notes", isGame = false)
        val dup = sampleItem("org.example.notes2", "notes", isGame = false)
        repo.emitApps(listOf(first, dup))
        viewModel.selectTab(VelaTab.APPS)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.cards.size)

        viewModel.onAction(VelaAction.Settings)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSettingsOpen)

        viewModel.onSettingsIntent(SettingsIntent.SetHideDuplicateApps(true))
        viewModel.onSettingsIntent(SettingsIntent.SetSoundVolume(4))
        viewModel.onSettingsIntent(SettingsIntent.SelectLanguage("sv"))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.cards.size)
        assertEquals(4, viewModel.uiState.value.settings.soundVolumeLevel)
        assertEquals("sv", viewModel.uiState.value.settings.languageTag)
        assertEquals(listOf(HomeExternalEvent.ApplyLanguage("sv")), events)

        viewModel.onAction(VelaAction.Back)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSettingsOpen)

        collectJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun customCardArtwork_pickSaveAndResetFlowWorks() = runTest {
        val repo = FakeAppRepository()
        val meta = FakeMetadataRepository()
        val game = sampleItem("com.game.nova", "Nova", isGame = true)
        repo.emitApps(listOf(game))
        val vm = createViewModel(repo, meta = meta)
        val collectJob = launch { vm.uiState.collect {} }
        val events = mutableListOf<HomeExternalEvent>()
        val eventJob = launch { vm.externalEvents.collect { events.add(it) } }
        advanceUntilIdle()

        vm.onAction(VelaAction.Options)
        advanceUntilIdle()
        val initialOptions = vm.uiState.value.optionsSheet?.options.orEmpty()
        assertTrue(ItemOptionAction.CHANGE_CARD_IMAGE in initialOptions)
        assertFalse(ItemOptionAction.RESET_CARD_IMAGE in initialOptions)

        vm.executeOption(ItemOptionAction.CHANGE_CARD_IMAGE)
        advanceUntilIdle()
        assertEquals(HomeExternalEvent.PickAppArtwork(game.key), events.lastOrNull())

        vm.setCustomArtwork(game.key, "content://media/external/images/42")
        advanceUntilIdle()
        assertEquals("content://media/external/images/42", meta.current()[game.key]?.customArtworkUri)

        vm.onAction(VelaAction.Options)
        advanceUntilIdle()
        assertTrue(ItemOptionAction.RESET_CARD_IMAGE in vm.uiState.value.optionsSheet?.options.orEmpty())

        vm.executeOption(ItemOptionAction.RESET_CARD_IMAGE)
        advanceUntilIdle()
        assertEquals(null, meta.current()[game.key]?.customArtworkUri)

        collectJob.cancel()
        eventJob.cancel()
    }

    private fun createViewModel(
        repo: FakeAppRepository,
        meta: FakeMetadataRepository = FakeMetadataRepository(),
        settings: FakeSettingsRepository = FakeSettingsRepository(),
        categories: FakeCategoryRepository = FakeCategoryRepository(),
    ): HomeViewModel = HomeViewModel(
        appRepository = repo,
        metadataRepository = meta,
        settingsRepository = settings,
        categoryRepository = categories,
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
        var lastLaunchedKey: String? = null

        override val apps: StateFlow<List<LaunchItem>> = _apps
        override val isLoading: StateFlow<Boolean> = _isLoading

        fun emitApps(items: List<LaunchItem>) {
            _apps.value = items
            _isLoading.value = false
        }

        override fun refresh() = Unit
        override fun launch(item: LaunchItem): Boolean {
            lastLaunchedKey = item.key
            return launchSucceeds
        }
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

        override suspend fun setCustomArtwork(itemKey: String, artworkUri: String?) {
            state.update { map ->
                val cur = map[itemKey] ?: AppMetadata(itemKey)
                map + (itemKey to cur.copy(customArtworkUri = artworkUri))
            }
        }
    }

    private class FakeSettingsRepository(
        initial: LauncherSettings = LauncherSettings(),
    ) : LauncherSettingsRepository {
        private val state = MutableStateFlow(initial)
        override val settings: Flow<LauncherSettings> = state

        override suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
            state.update(transform)
        }
    }

    private class FakeCategoryRepository : CategoryRepository {
        private val _categories = MutableStateFlow<List<Category>>(emptyList())
        private val _memberships = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
        private var counter = 0

        override val categories: Flow<List<Category>> = _categories
        override val membershipsByCategory: Flow<Map<String, Set<String>>> = _memberships

        fun currentCategories(): List<Category> = _categories.value

        override suspend fun createCategory(name: String): Category? {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return null
            val cat = Category(id = "cat_${++counter}", name = trimmed, sortOrder = counter)
            _categories.update { it + cat }
            return cat
        }

        override suspend fun renameCategory(categoryId: String, newName: String) {
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) return
            _categories.update { list -> list.map { if (it.id == categoryId) it.copy(name = trimmed) else it } }
        }

        override suspend fun deleteCategory(categoryId: String) {
            _categories.update { list -> list.filterNot { it.id == categoryId } }
            _memberships.update { it - categoryId }
        }

        override suspend fun setCategoryBackground(categoryId: String, backgroundUri: String?) {
            _categories.update { list ->
                list.map { if (it.id == categoryId) it.copy(backgroundUri = backgroundUri) else it }
            }
        }

        override suspend fun toggleMembership(categoryId: String, itemKey: String) {
            _memberships.update { map ->
                val cur = map[categoryId].orEmpty()
                val next = if (itemKey in cur) cur - itemKey else cur + itemKey
                map + (categoryId to next)
            }
        }
    }
}
