package org.medhatk.vela

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.medhatk.vela.core.input.FocusState
import org.medhatk.vela.core.input.VelaTab
import org.medhatk.vela.core.theme.VelaTheme
import org.medhatk.vela.core.theme.VelaThemeId
import org.medhatk.vela.data.SystemControlSnapshot
import org.medhatk.vela.data.SystemStatusSnapshot
import org.medhatk.vela.domain.AppMetadata
import org.medhatk.vela.domain.HomeRowCard
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.ui.controlcenter.ControlCenterCallbacks
import org.medhatk.vela.ui.home.HomeCallbacks
import org.medhatk.vela.ui.home.HomeExtraOverlaysState
import org.medhatk.vela.ui.home.HomeScreen
import org.medhatk.vela.ui.home.HomeUiState
import org.medhatk.vela.ui.library.CategoryPickerCallbacks
import org.medhatk.vela.ui.media.MediaArtCallbacks
import org.medhatk.vela.ui.media.MediaHubUiState
import org.medhatk.vela.ui.search.SearchCallbacks
import org.medhatk.vela.ui.standby.StandbyCallbacks

@RunWith(AndroidJUnit4::class)
class HomeNavigationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_rendersAccessibleTabPillsCardsAndControlCenterButton() {
        var controlCenterOpened = false
        var selectedTab: VelaTab? = null
        val game = LaunchItem("org.vela.demo", "org.vela.demo.Main", "Sky Drift", 0L, false, true, 1_000L)
        val uiState = HomeUiState(
            cards = listOf(
                HomeRowCard.AppCard(game, AppMetadata(game.key), isGameEffective = true),
                HomeRowCard.LibraryShortcutCard(totalCount = 1),
            ),
            isLoading = false,
            systemStatus = SystemStatusSnapshot(clockText = "10:15", batteryPercent = 92),
            focusState = FocusState(tab = VelaTab.GAMES, selectedIndex = 0),
        )

        composeRule.setContent {
            VelaTheme(themeId = VelaThemeId.VELA_DEEP, reduceMotion = true) {
                HomeScreen(
                    uiState = uiState,
                    mediaState = MediaHubUiState(),
                    controlSnapshot = SystemControlSnapshot(),
                    extrasState = HomeExtraOverlaysState(),
                    showStartupOverlay = false,
                    onStartupFinished = {},
                    callbacks = testCallbacks(
                        onSelectTab = { selectedTab = it },
                        onOpenControlCenter = { controlCenterOpened = true },
                    ),
                )
            }
        }

        composeRule.onNodeWithText("Sky Drift").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Apps").performClick()
        assertTrue(selectedTab == VelaTab.APPS)

        composeRule.onNodeWithContentDescription("Open Control Center").performClick()
        assertTrue(controlCenterOpened)
    }

    private fun testCallbacks(
        onSelectTab: (VelaTab) -> Unit,
        onOpenControlCenter: () -> Unit,
    ): HomeCallbacks = HomeCallbacks(
        loadIcon = { null },
        loadAccent = { null },
        loadBackgroundBitmap = { null },
        onSelectTab = onSelectTab,
        onSelectIndex = {},
        onActivateCard = {},
        onOpenOptions = {},
        onSelectOption = {},
        onDismissOptions = {},
        onExitMoveMode = {},
        onSelectTheme = {},
        onToggleThemeStrip = {},
        onDismissError = {},
        onOpenCategories = {},
        onToggleLibrarySort = {},
        onOpenSearch = {},
        onOpenControlCenter = onOpenControlCenter,
        categoryPicker = CategoryPickerCallbacks({}, {}, { _, _ -> }, {}, {}, {}),
        onToggleAssignCategory = {},
        onCreateAndAssignCategory = {},
        onDismissCategoryAssign = {},
        search = SearchCallbacks({ null }, {}, {}, {}),
        mediaArt = MediaArtCallbacks({ null }, { null }, { null }, { null }),
        onMediaIntent = {},
        onClickNowPlaying = {},
        controlCenter = ControlCenterCallbacks({}, {}, {}, {}, {}, {}, {}, {}, {}),
        standby = StandbyCallbacks({}, {}, {}, {}, {}),
        onSettingsIntent = {},
        onDismissSettings = {},
        onPlaySound = {},
    )
}
