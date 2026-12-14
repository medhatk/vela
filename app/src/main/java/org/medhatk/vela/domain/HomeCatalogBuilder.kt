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

/**
 * Pure domain builder implementing PSP5-REMAKE Games/Apps partitioning,
 * pinned + recent-8 ordering, trailing Library shortcut, and custom Move reordering.
 *
 * Boundary cases covered:
 * - empty app list produces empty row (no stray Library card)
 * - manual TabOverride takes precedence over ApplicationInfo.CATEGORY_GAME
 * - showAllGamesOnHome == false caps unpinned games to RECENT_GAMES_LIMIT (8)
 * - Move reordering stays within movable bounds and never swaps past LibraryShortcutCard
 */
object HomeCatalogBuilder {

    const val RECENT_GAMES_LIMIT = 8

    fun isEffectiveGame(item: LaunchItem, metadata: AppMetadata): Boolean = when (metadata.tabOverride) {
        TabOverride.GAMES -> true
        TabOverride.APPS -> false
        TabOverride.AUTO -> item.isSystemGame
    }

    fun buildRow(
        tab: VelaTab,
        allApps: List<LaunchItem>,
        metadataByKey: Map<String, AppMetadata>,
        showAllGamesOnHome: Boolean,
    ): List<HomeRowCard> {
        val visible = allApps.filterNot { metadataByKey[it.key]?.isHidden == true }
        if (visible.isEmpty()) return emptyList()

        return when (tab) {
            VelaTab.GAMES -> buildGamesRow(visible, metadataByKey, showAllGamesOnHome)
            VelaTab.APPS -> buildAppsRow(visible, metadataByKey)
            VelaTab.LIBRARY -> visible.map { toAppCard(it, metadataByKey) }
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
        metadataByKey: Map<String, AppMetadata>,
        showAllGamesOnHome: Boolean,
    ): List<HomeRowCard> {
        val gameCards = visible
            .map { toAppCard(it, metadataByKey) }
            .filter { it.isGameEffective }

        if (gameCards.isEmpty()) {
            return listOf(HomeRowCard.LibraryShortcutCard(totalCount = visible.size))
        }

        val ordered = orderCards(gameCards, unpinnedLimit = if (showAllGamesOnHome) null else RECENT_GAMES_LIMIT)
        return ordered + HomeRowCard.LibraryShortcutCard(totalCount = visible.size)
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
