package org.medhatk.vela.domain

import org.medhatk.vela.core.input.VelaTab

sealed interface HomeRowCard {
    val cardKey: String

    data class AppCard(
        val item: LaunchItem,
        val metadata: AppMetadata,
        val isGameEffective: Boolean,
    ) : HomeRowCard {
        override val cardKey: String get() = item.key
    }

    data class LibraryShortcutCard(
        val totalCount: Int,
    ) : HomeRowCard {
        override val cardKey: String get() = LIBRARY_CARD_KEY
    }

    companion object {
        const val LIBRARY_CARD_KEY = "vela://library_shortcut"
    }
}

data class CatalogBuildRequest(
    val tab: VelaTab,
    val allApps: List<LaunchItem>,
    val metadataByKey: Map<String, AppMetadata>,
    val showAllGamesOnHome: Boolean,
    val activeCategoryItemKeys: Set<String>? = null,
    val librarySortMode: LibrarySortMode = LibrarySortMode.NAME,
)

/**
 * Pure domain builder implementing Games/Apps partitioning, category filtering,
 * Library sorting (Name / Recently added), pinned + recent-8 ordering, and Move reordering.
 *
 * Boundary cases covered:
 * - empty app list produces empty row
 * - manual TabOverride takes precedence over ApplicationInfo.CATEGORY_GAME
 * - active category on Games tab shows all matching games without the 8-item cap
 * - Library tab supports independent category filtering and Name / Recently Added sorting
 * - Move reordering stays within movable bounds and never swaps past LibraryShortcutCard
 */
object HomeCatalogBuilder {

    const val RECENT_GAMES_LIMIT = 8

    fun isEffectiveGame(item: LaunchItem, metadata: AppMetadata): Boolean = when (metadata.tabOverride) {
        TabOverride.GAMES -> true
        TabOverride.APPS -> false
        TabOverride.AUTO -> item.isSystemGame
    }

    fun buildRow(request: CatalogBuildRequest): List<HomeRowCard> {
        val visible = request.allApps.filterNot { request.metadataByKey[it.key]?.isHidden == true }
        if (visible.isEmpty()) return emptyList()

        return when (val tab = request.tab) {
            VelaTab.GAMES -> buildGamesRow(visible, request)
            is VelaTab.System -> buildSystemGamesRow(visible, request.metadataByKey, tab.systemId)
            VelaTab.APPS -> buildAppsRow(visible, request.metadataByKey)
            VelaTab.LIBRARY -> buildLibraryGrid(visible, request)
            VelaTab.MEDIA -> emptyList()
        }
    }

    fun canMoveCard(
        card: HomeRowCard,
        showAllGamesOnHome: Boolean,
    ): Boolean = when (card) {
        is HomeRowCard.LibraryShortcutCard -> false
        is HomeRowCard.AppCard -> card.metadata.isPinned || (card.isGameEffective && showAllGamesOnHome)
    }

    fun reorderAppKeys(
        cards: List<HomeRowCard>,
        fromIndex: Int,
        delta: Int,
        showAllGamesOnHome: Boolean,
    ): List<String>? {
        val appCards = cards.filterIsInstance<HomeRowCard.AppCard>()
        val movableCount = if (showAllGamesOnHome) {
            appCards.size
        } else {
            appCards.count { it.metadata.isPinned }
        }
        val targetIndex = fromIndex + delta
        val valid = movableCount > 1 && fromIndex in 0 until movableCount && targetIndex in 0 until movableCount
        if (!valid) return null

        val mutable = appCards.take(movableCount).map { it.item.key }.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(targetIndex, moved)
        return mutable
    }

    private fun buildGamesRow(
        visible: List<LaunchItem>,
        request: CatalogBuildRequest,
    ): List<HomeRowCard> {
        val categoryKeys = request.activeCategoryItemKeys
        val gameCards = visible
            .map { toAppCard(it, request.metadataByKey) }
            .filter { it.isGameEffective }
            .filter { categoryKeys == null || it.item.key in categoryKeys }

        if (gameCards.isEmpty()) {
            return if (categoryKeys == null) {
                listOf(HomeRowCard.LibraryShortcutCard(totalCount = visible.size))
            } else {
                emptyList()
            }
        }

        val limit = if (request.showAllGamesOnHome || categoryKeys != null) null else RECENT_GAMES_LIMIT
        val ordered = orderCards(gameCards, unpinnedLimit = limit)
        return ordered + HomeRowCard.LibraryShortcutCard(totalCount = visible.size)
    }

    private fun buildSystemGamesRow(
        visible: List<LaunchItem>,
        metadataByKey: Map<String, AppMetadata>,
        systemId: org.medhatk.vela.emulation.EmulatedSystemId,
    ): List<HomeRowCard> {
        val systemCards = visible
            .filter { it.emulatedGame?.systemId == systemId }
            .map { toAppCard(it, metadataByKey) }
        return orderCards(systemCards, unpinnedLimit = null)
    }

    private fun buildAppsRow(
        visible: List<LaunchItem>,
        metadataByKey: Map<String, AppMetadata>,
    ): List<HomeRowCard> {
        val appCards = visible
            .map { toAppCard(it, metadataByKey) }
            .filterNot { it.isGameEffective }
        return orderCards(appCards, unpinnedLimit = null)
    }

    private fun buildLibraryGrid(
        visible: List<LaunchItem>,
        request: CatalogBuildRequest,
    ): List<HomeRowCard> {
        val categoryKeys = request.activeCategoryItemKeys
        val filtered = visible
            .map { toAppCard(it, request.metadataByKey) }
            .filter { categoryKeys == null || it.item.key in categoryKeys }

        return when (request.librarySortMode) {
            LibrarySortMode.NAME -> filtered.sortedBy { it.item.label.lowercase() }
            LibrarySortMode.RECENTLY_ADDED -> filtered.sortedWith(
                compareByDescending<HomeRowCard.AppCard> { it.item.firstInstallTimeMillis }
                    .thenBy { it.item.label.lowercase() },
            )
        }
    }

    private fun orderCards(
        cards: List<HomeRowCard.AppCard>,
        unpinnedLimit: Int?,
    ): List<HomeRowCard.AppCard> {
        val (pinned, unpinned) = cards.partition { it.metadata.isPinned }
        val sortedPinned = pinned.sortedWith(
            compareBy<HomeRowCard.AppCard>({ it.metadata.pinOrder }, { it.item.label.lowercase() }),
        )
        val sortedUnpinned = unpinned.sortedWith(
            compareByDescending<HomeRowCard.AppCard> { it.metadata.lastLaunchedAtMillis }
                .thenBy { it.item.label.lowercase() },
        )
        val cappedUnpinned = if (unpinnedLimit != null) sortedUnpinned.take(unpinnedLimit) else sortedUnpinned
        return sortedPinned + cappedUnpinned
    }

    private fun toAppCard(
        item: LaunchItem,
        metadataByKey: Map<String, AppMetadata>,
    ): HomeRowCard.AppCard {
        val meta = metadataByKey[item.key] ?: AppMetadata(itemKey = item.key)
        return HomeRowCard.AppCard(
            item = item,
            metadata = meta,
            isGameEffective = isEffectiveGame(item, meta),
        )
    }
}
