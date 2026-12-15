package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.util.Log
import org.medhatk.vela.domain.EmulatedGame
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "OnlineCoverArtFetcher"
private const val CONNECT_TIMEOUT_MS = 6_000
private const val READ_TIMEOUT_MS = 10_000
private const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
private const val MAX_INDEX_BYTES = 4 * 1024 * 1024
private const val INDEX_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
private const val USER_AGENT = "VelaLauncher/1.0 (+https://github.com/medhatk/vela)"

/**
 * Fetches missing game box art over HTTPS exclusively from the open-source
 * Libretro Thumbnails archive (`thumbnails.libretro.com`) and caches images permanently on disk.
 */
class OnlineCoverArtFetcher(private val context: Context) {

    private val coversDir: File = File(context.filesDir, "emulation/covers")
    private val indexCacheDir: File = File(context.cacheDir, "emulation/thumb_index")
    private val memoryIndexes = ConcurrentHashMap<String, List<String>>()
    private val attemptedGameIds = ConcurrentHashMap.newKeySet<String>()

    fun tryClaimAttempt(gameId: String): Boolean = attemptedGameIds.add(gameId)

    fun clearAttempted(gameIds: Collection<String>) {
        attemptedGameIds.removeAll(gameIds.toSet())
    }

    fun fetchCoverToFileUri(game: EmulatedGame): String? {
        val target = File(coversDir, "${game.id}.png")
        if (target.isFile && target.length() > 100L) return Uri.fromFile(target).toString()

        val bytes = downloadDirectMatch(game)
            ?: downloadIndexedMatch(game, OnlineCoverArtMatcher.CATEGORY_BOXARTS)
            ?: downloadIndexedMatch(game, OnlineCoverArtMatcher.CATEGORY_TITLES)
            ?: return null

        return saveCoverBytes(target, bytes)
    }

    private fun downloadDirectMatch(game: EmulatedGame): ByteArray? {
        val candidates = OnlineCoverArtMatcher.buildDirectCandidates(game.title, game.fileName)
        return candidates.firstNotNullOfOrNull { name ->
            val url = OnlineCoverArtMatcher.buildThumbnailUrl(
                game.systemId,
                OnlineCoverArtMatcher.CATEGORY_BOXARTS,
                name,
            )
            downloadBytes(url, MAX_IMAGE_BYTES)?.takeIf(::isValidImageBytes)
        }
    }

    private fun downloadIndexedMatch(game: EmulatedGame, category: String): ByteArray? {
        val entries = loadSystemIndex(game.systemId, category)
        val matched = OnlineCoverArtMatcher.findBestIndexMatch(game.title, game.fileName, entries) ?: return null
        val url = OnlineCoverArtMatcher.buildThumbnailUrl(game.systemId, category, matched)
        return downloadBytes(url, MAX_IMAGE_BYTES)?.takeIf(::isValidImageBytes)
    }

    private fun loadSystemIndex(systemId: EmulatedSystemId, category: String): List<String> {
        val cacheKey = "${systemId.code}_$category"
        val existing = memoryIndexes[cacheKey] ?: readFreshDiskIndex(cacheKey)
        if (existing != null) {
            memoryIndexes[cacheKey] = existing
            return existing
        }
        val html = downloadBytes(OnlineCoverArtMatcher.buildDirectoryUrl(systemId, category), MAX_INDEX_BYTES)
            ?.toString(Charsets.UTF_8)
        val parsed = html?.let(OnlineCoverArtMatcher::parseDirectoryIndexHtml).orEmpty()
        if (parsed.isNotEmpty()) {
            memoryIndexes[cacheKey] = parsed
            runCatching {
                indexCacheDir.mkdirs()
                File(indexCacheDir, "$cacheKey.txt").writeText(parsed.joinToString("\n"))
            }.onFailure { Log.w(TAG, "Failed writing thumbnail index cache", it) }
        }
        return parsed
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

private fun downloadBytes(urlString: String, maxBytes: Int): ByteArray? = runCatching {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", USER_AGENT)
    }
    try {
        if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
        conn.inputStream.use { input -> readBounded(input, maxBytes) }
    } finally {
        conn.disconnect()
    }
}.getOrNull()

private fun readBounded(input: java.io.InputStream, maxBytes: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    var overflow = false
    while (!overflow) {
        val n = input.read(buf)
        if (n <= 0) break
        total += n
        if (total > maxBytes) {
            overflow = true
        } else {
            out.write(buf, 0, n)
        }
    }
    return if (overflow) null else out.toByteArray()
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
