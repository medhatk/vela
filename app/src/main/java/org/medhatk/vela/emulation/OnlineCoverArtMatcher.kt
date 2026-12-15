package org.medhatk.vela.emulation

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Pure-Kotlin matching and URL utilities for the open-source Libretro Thumbnails CDN
 * (`https://thumbnails.libretro.com`). Zero Android dependencies for clean unit testing.
 */
internal object OnlineCoverArtMatcher {

    const val BASE_URL = "https://thumbnails.libretro.com"
    const val CATEGORY_BOXARTS = "Named_Boxarts"
    const val CATEGORY_TITLES = "Named_Titles"

    private val FORBIDDEN_CHARS_REGEX = Regex("""[&*/:`<>?\\|"]""")
    private val TRADEMARK_CHARS_REGEX = Regex("""[®™©]""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val PAREN_TAG_REGEX = Regex("""\([^)]*\)|\[[^\]]*]""")
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")
    private val HREF_PNG_REGEX = Regex("""href="([^"]+\.png)"""", RegexOption.IGNORE_CASE)
    private val REGION_SUFFIXES = listOf("(USA)", "(USA, Europe)", "(Europe)", "(World)", "(Japan)")
    private const val MIN_MATCH_SCORE = 360

    fun systemDirectory(systemId: EmulatedSystemId): String = when (systemId) {
        EmulatedSystemId.PS1 -> "Sony - PlayStation"
        EmulatedSystemId.N64 -> "Nintendo - Nintendo 64"
        EmulatedSystemId.GBA -> "Nintendo - Game Boy Advance"
        EmulatedSystemId.PSP -> "Sony - PlayStation Portable"
        EmulatedSystemId.SNES -> "Nintendo - Super Nintendo Entertainment System"
    }

    fun sanitizeLibretroName(raw: String): String = raw
        .replace(TRADEMARK_CHARS_REGEX, "")
        .replace(FORBIDDEN_CHARS_REGEX, "_")
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()

    fun buildDirectCandidates(
        cleanTitle: String,
        fileName: String,
        preferredTitles: List<String> = emptyList(),
    ): List<String> {
        val rawStem = sanitizeLibretroName(fileName.substringBeforeLast('.'))
        val clean = sanitizeLibretroName(cleanTitle)
        return buildList {
            preferredTitles.map(::sanitizeLibretroName).filter(String::isNotBlank).forEach { pref ->
                add(pref)
                if (!pref.contains('(')) REGION_SUFFIXES.forEach { suffix -> add("$pref $suffix") }
            }
            if (rawStem.isNotBlank()) add(rawStem)
            if (clean.isNotBlank()) {
                REGION_SUFFIXES.forEach { suffix -> add("$clean $suffix") }
                add(clean)
            }
        }.distinct()
    }

    fun buildDirectoryUrl(systemId: EmulatedSystemId, category: String): String {
        val sys = URLEncoder.encode(systemDirectory(systemId), "UTF-8").replace("+", "%20")
        return "$BASE_URL/$sys/$category/"
    }

    fun buildThumbnailUrl(systemId: EmulatedSystemId, category: String, entryName: String): String {
        val sys = URLEncoder.encode(systemDirectory(systemId), "UTF-8").replace("+", "%20")
        val file = URLEncoder.encode("$entryName.png", "UTF-8").replace("+", "%20")
        return "$BASE_URL/$sys/$category/$file"
    }

    fun parseDirectoryIndexHtml(html: String): List<String> = HREF_PNG_REGEX.findAll(html)
        .mapNotNull { match ->
            val rawHref = match.groupValues[1]
            if (rawHref.startsWith("..") || rawHref.contains('/')) {
                null
            } else {
                runCatching { URLDecoder.decode(rawHref, "UTF-8") }.getOrNull()
                    ?.removeSuffix(".png")
                    ?.removeSuffix(".PNG")
                    ?.takeIf(String::isNotBlank)
            }
        }
        .distinct()
        .toList()

    fun findBestIndexMatch(
        cleanTitle: String,
        fileName: String,
        availableNames: List<String>,
    ): String? {
        val queryBase = normalizeTitle(cleanTitle.ifBlank { fileName.substringBeforeLast('.') })
        val queryTokens = queryBase.split(' ').filter(String::isNotEmpty)
        if (queryTokens.isEmpty() || availableNames.isEmpty()) return null
        val queryNumbers = queryTokens.filter { it.all(Char::isDigit) }.toSet()

        var bestName: String? = null
        var bestScore = MIN_MATCH_SCORE - 1
        for (candidate in availableNames) {
            val score = scoreCandidate(queryBase, queryTokens, queryNumbers, candidate)
            if (score > bestScore) {
                bestScore = score
                bestName = candidate
            }
        }
        return bestName
    }

    private fun scoreCandidate(
        queryBase: String,
        queryTokens: List<String>,
        queryNumbers: Set<String>,
        candidate: String,
    ): Int {
        val candBase = normalizeTitle(candidate)
        val candTokens = candBase.split(' ').filter(String::isNotEmpty)
        val qSet = queryTokens.toSet()
        val cSet = candTokens.toSet()
        val overlap = qSet.intersect(cSet).size
        if (candTokens.isEmpty() || overlap == 0) return 0

        val baseScore = computeTokenScore(queryBase, candBase, qSet, cSet, overlap)
        val candNumbers = candTokens.filter { it.all(Char::isDigit) }.toSet()
        val numberPenalty = if (queryNumbers != candNumbers) 180 else 0
        return baseScore - numberPenalty + regionBonus(candidate)
    }

    private fun computeTokenScore(
        queryBase: String,
        candBase: String,
        qSet: Set<String>,
        cSet: Set<String>,
        overlap: Int,
    ): Int = when {
        candBase == queryBase -> 1000
        qSet == cSet -> 860
        cSet.containsAll(qSet) -> {
            val extra = (cSet.size - qSet.size).coerceAtLeast(0)
            val density = (overlap * 180) / cSet.size
            620 + density - extra * 45
        }

        else -> {
            val union = qSet.size + cSet.size - overlap
            val jaccard = overlap.toFloat() / union.coerceAtLeast(1)
            if (jaccard >= 0.55f) (jaccard * 520f).toInt() else 0
        }
    }

    private val REGION_BONUSES = listOf(
        "(Beta" to -50,
        "(Proto" to -50,
        "(Demo" to -50,
        "(Sample" to -50,
        "(USA)" to 30,
        "(USA, Europe)" to 28,
        "(World)" to 25,
        "(Europe)" to 20,
        "(En" to 15,
        "(Japan)" to 8,
    )

    private fun regionBonus(candidate: String): Int =
        REGION_BONUSES.firstOrNull { (tag, _) -> tag in candidate }?.second ?: 0

    private fun normalizeTitle(raw: String): String = raw
        .replace(PAREN_TAG_REGEX, " ")
        .replace("&", " and ")
        .lowercase()
        .replace(NON_ALNUM_REGEX, " ")
        .trim()
}
