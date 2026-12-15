package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.util.Log
import org.medhatk.vela.domain.EmulatedGame
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "OnlineCoverArtFetcher"
private const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
private const val MAX_INDEX_BYTES = 4 * 1024 * 1024
private const val INDEX_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L

sealed interface CoverFetchOutcome {
    data class Found(val fileUri: String) : CoverFetchOutcome
    data object NotFound : CoverFetchOutcome
    data object NetworkError : CoverFetchOutcome
}

/**
 * Fetches missing game box art over HTTPS exclusively from the open-source
 * Libretro Thumbnails archive (`thumbnails.libretro.com`) and caches images permanently on disk.
 * Never marks offline / network errors as permanent misses so reconnection triggers automatic retry.
 */
class OnlineCoverArtFetcher(private val context: Context) {

    private val coversDir: File = File(context.filesDir, "emulation/covers")
    private val indexCacheDir: File = File(context.cacheDir, "emulation/thumb_index")
    private val memoryIndexes = ConcurrentHashMap<String, List<String>>()
    private val indexLocks = ConcurrentHashMap<String, Any>()
    private val confirmedNotFoundIds = ConcurrentHashMap.newKeySet<String>()

    fun needsFetch(gameId: String): Boolean = gameId !in confirmedNotFoundIds

    fun clearAttempted(gameIds: Collection<String>) {
        confirmedNotFoundIds.removeAll(gameIds.toSet())
    }

    fun fetchCover(game: EmulatedGame, preferredTitles: List<String> = emptyList()): CoverFetchOutcome {
        val target = File(coversDir, "${game.id}.png")
        if (target.isFile && target.length() > 100L) {
            return CoverFetchOutcome.Found(Uri.fromFile(target).toString())
        }
        val outcome = tryDirectMatch(game, preferredTitles, target)
            ?: tryIndexedMatch(game, OnlineCoverArtMatcher.CATEGORY_BOXARTS, preferredTitles, target)
            ?: tryIndexedMatch(game, OnlineCoverArtMatcher.CATEGORY_TITLES, preferredTitles, target)
            ?: CoverFetchOutcome.NotFound
        if (outcome is CoverFetchOutcome.NotFound) confirmedNotFoundIds.add(game.id)
        if (outcome is CoverFetchOutcome.Found) confirmedNotFoundIds.remove(game.id)
        return outcome
    }

    private fun tryDirectMatch(
        game: EmulatedGame,
        preferredTitles: List<String>,
        target: File,
    ): CoverFetchOutcome? {
        val candidates = OnlineCoverArtMatcher.buildDirectCandidates(game.title, game.fileName, preferredTitles)
        var outcome: CoverFetchOutcome? = null
        for (name in candidates) {
            val url = OnlineCoverArtMatcher.buildThumbnailUrl(
                game.systemId,
                OnlineCoverArtMatcher.CATEGORY_BOXARTS,
                name,
            )
            when (val res = LibretroHttpClient.fetchBytes(url, MAX_IMAGE_BYTES)) {
                is HttpFetchResult.Success -> if (isValidImageBytes(res.bytes)) {
                    outcome = saveCoverBytes(target, res.bytes)?.let(CoverFetchOutcome::Found)
                }

                HttpFetchResult.NetworkError -> outcome = CoverFetchOutcome.NetworkError
                HttpFetchResult.NotFound -> Unit
            }
            if (outcome != null) break
        }
        return outcome
    }

    private fun tryIndexedMatch(
        game: EmulatedGame,
        category: String,
        preferredTitles: List<String>,
        target: File,
    ): CoverFetchOutcome? {
        val index = loadSystemIndex(game.systemId, category)
        return when (index) {
            IndexLoadResult.NetworkError -> CoverFetchOutcome.NetworkError
            is IndexLoadResult.Loaded -> downloadFromIndex(game, category, preferredTitles, index.entries, target)
        }
    }

    private fun downloadFromIndex(
        game: EmulatedGame,
        category: String,
        preferredTitles: List<String>,
        entries: List<String>,
        target: File,
    ): CoverFetchOutcome? {
        val queries = (preferredTitles + game.title).filter(String::isNotBlank).distinct()
        val matched = queries.firstNotNullOfOrNull { title ->
            OnlineCoverArtMatcher.findBestIndexMatch(title, game.fileName, entries)
        } ?: return null
        val url = OnlineCoverArtMatcher.buildThumbnailUrl(game.systemId, category, matched)
        return when (val res = LibretroHttpClient.fetchBytes(url, MAX_IMAGE_BYTES)) {
            is HttpFetchResult.Success -> if (isValidImageBytes(res.bytes)) {
                saveCoverBytes(target, res.bytes)?.let(CoverFetchOutcome::Found)
            } else {
                null
            }

            HttpFetchResult.NetworkError -> CoverFetchOutcome.NetworkError
            HttpFetchResult.NotFound -> null
        }
    }

    private fun loadSystemIndex(systemId: EmulatedSystemId, category: String): IndexLoadResult {
        val cacheKey = "${systemId.code}_$category"
        val existing = memoryIndexes[cacheKey] ?: readFreshDiskIndex(cacheKey)
        if (existing != null) {
            memoryIndexes[cacheKey] = existing
            return IndexLoadResult.Loaded(existing)
        }
        val lock = indexLocks.computeIfAbsent(cacheKey) { Any() }
        return synchronized(lock) {
            val cached = memoryIndexes[cacheKey] ?: readFreshDiskIndex(cacheKey)
            if (cached != null) {
                memoryIndexes[cacheKey] = cached
                IndexLoadResult.Loaded(cached)
            } else {
                downloadSystemIndex(systemId, category, cacheKey)
            }
        }
    }

    private fun downloadSystemIndex(
        systemId: EmulatedSystemId,
        category: String,
        cacheKey: String,
    ): IndexLoadResult = when (
        val res = LibretroHttpClient.fetchBytes(
            OnlineCoverArtMatcher.buildDirectoryUrl(systemId, category),
            MAX_INDEX_BYTES,
        )
    ) {
        HttpFetchResult.NetworkError -> IndexLoadResult.NetworkError
        HttpFetchResult.NotFound -> IndexLoadResult.Loaded(emptyList())
        is HttpFetchResult.Success -> {
            val parsed = OnlineCoverArtMatcher.parseDirectoryIndexHtml(res.bytes.toString(Charsets.UTF_8))
            if (parsed.isNotEmpty()) {
                memoryIndexes[cacheKey] = parsed
                runCatching {
                    indexCacheDir.mkdirs()
                    File(indexCacheDir, "$cacheKey.txt").writeText(parsed.joinToString("\n"))
                }.onFailure { Log.w(TAG, "Failed writing thumbnail index cache", it) }
            }
            IndexLoadResult.Loaded(parsed)
        }
    }

    private fun readFreshDiskIndex(cacheKey: String): List<String>? {
        val cacheFile = File(indexCacheDir, "$cacheKey.txt")
        val fresh = cacheFile.isFile && System.currentTimeMillis() - cacheFile.lastModified() < INDEX_CACHE_TTL_MS
        return if (fresh) {
            runCatching { cacheFile.readLines().filter(String::isNotBlank) }.getOrNull()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
    }

    private fun saveCoverBytes(target: File, bytes: ByteArray): String? = runCatching {
        coversDir.mkdirs()
        val tmp = File(coversDir, "${target.name}.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
        }
        Uri.fromFile(target).toString()
    }.onFailure { Log.w(TAG, "Failed saving cover image ${target.name}", it) }.getOrNull()
}

private sealed interface IndexLoadResult {
    data class Loaded(val entries: List<String>) : IndexLoadResult
    data object NetworkError : IndexLoadResult
}

private fun isValidImageBytes(bytes: ByteArray): Boolean {
    val isPng = bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    val isJpeg = bytes.size >= 3 &&
        bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    return isPng || isJpeg
}
