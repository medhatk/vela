package org.medhatk.vela.domain

/**
 * Deduplicates, removes self-references, and sorts launchable items consistently.
 *
 * Boundary cases covered:
 * - empty input list
 * - blank labels falling back to package name for stable ordering
 * - duplicate (userSerialNumber, packageName, activityName) entries
 * - same package installed in both personal and work profiles (both preserved)
 * - case-insensitive sorting with deterministic tie-breakers
 */
object AppCatalogNormalizer {
    fun normalize(
        items: List<LaunchItem>,
        excludedPackageName: String,
    ): List<LaunchItem> {
        if (items.isEmpty()) return emptyList()

        return items
            .asSequence()
            .filter { it.packageName != excludedPackageName }
            .map(::ensureNonBlankLabel)
            .distinctBy { it.key }
            .sortedWith(ITEM_COMPARATOR)
            .toList()
    }

    private fun ensureNonBlankLabel(item: LaunchItem): LaunchItem {
        val trimmed = item.label.trim()
        return if (trimmed.isNotEmpty()) {
            item.copy(label = trimmed)
        } else {
            item.copy(label = item.packageName)
        }
    }

    private val ITEM_COMPARATOR: Comparator<LaunchItem> = compareBy<LaunchItem>(
        { it.label.lowercase() },
        { it.packageName.lowercase() },
        { it.userSerialNumber },
        { it.activityName },
    )
}
