package org.medhatk.vela.domain

/**
 * Fast, deterministic live search filter over installed apps.
 *
 * Boundary cases covered:
 * - blank query returns all apps sorted alphabetically by label
 * - case-insensitive matching against label and package name
 * - ranks prefix matches ahead of word-boundary matches ahead of mid-string matches
 */
object AppSearchFilter {

    fun filter(
        apps: List<LaunchItem>,
        query: String,
    ): List<LaunchItem> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return apps.sortedBy { it.label.lowercase() }

        val scored = ArrayList<Pair<Int, LaunchItem>>(apps.size)
        for (item in apps) {
            val rank = matchRank(item, needle)
            if (rank != NO_MATCH) {
                scored.add(rank to item)
            }
        }
        scored.sortWith(compareBy<Pair<Int, LaunchItem>>({ it.first }, { it.second.label.lowercase() }))
        return scored.map { it.second }
    }

    private fun matchRank(item: LaunchItem, needle: String): Int {
        val label = item.label.lowercase()
        val labelIndex = label.indexOf(needle)
        return when {
            labelIndex == 0 -> RANK_LABEL_PREFIX
            labelIndex > 0 && !label[labelIndex - 1].isLetterOrDigit() -> RANK_LABEL_WORD
            labelIndex > 0 -> RANK_LABEL_CONTAINS
            item.packageName.lowercase().contains(needle) -> RANK_PACKAGE_MATCH
            else -> NO_MATCH
        }
    }

    private const val RANK_LABEL_PREFIX = 0
    private const val RANK_LABEL_WORD = 1
    private const val RANK_LABEL_CONTAINS = 2
    private const val RANK_PACKAGE_MATCH = 3
    private const val NO_MATCH = -1
}
