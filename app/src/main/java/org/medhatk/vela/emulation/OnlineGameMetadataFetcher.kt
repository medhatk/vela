package org.medhatk.vela.emulation

import android.content.Context
import android.util.Log
import org.json.JSONObject
import org.medhatk.vela.domain.EmulatedGame
import java.io.File
import java.io.FileInputStream
import java.lang.ref.SoftReference
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "OnlineGameMetadataFetch"
private const val MAX_RDB_BYTES = 16 * 1024 * 1024
private const val RDB_CACHE_TTL_MS = 14L * 24L * 60L * 60L * 1000L

data class OnlineGameMetadata(
    val canonicalTitle: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val franchise: String? = null,
    val releaseYear: Int? = null,
    val maxPlayers: Int? = null,
    val serial: String? = null,
    val region: String? = null,
) {
    val hasAnyField: Boolean
        get() = listOf(
            canonicalTitle,
            developer,
            publisher,
            genre,
            franchise,
            serial,
            region,
        ).any { !it.isNullOrBlank() } || releaseYear != null || maxPlayers != null
}

sealed interface MetadataFetchOutcome {
    data class Found(val metadata: OnlineGameMetadata) : MetadataFetchOutcome
    data object NotFound : MetadataFetchOutcome
    data object NetworkError : MetadataFetchOutcome
}

/**
 * Fetches rich game metadata (developer, publisher, release year, genre, franchise, players,
 * canonical Libretro title) over HTTPS from the open-source Libretro Database (`.rdb`) and caches
 * per-game JSON files permanently on disk for offline use.
 */
class OnlineGameMetadataFetcher(private val context: Context) {

    private val metadataDir = File(context.filesDir, "emulation/metadata")
    private val rdbCacheDir = File(context.cacheDir, "emulation/rdb")
    private val systemLocks = ConcurrentHashMap<EmulatedSystemId, Any>()
    private val memoryRdb = ConcurrentHashMap<EmulatedSystemId, SoftReference<List<RdbGameRecord>>>()
    private val confirmedNotFoundIds = ConcurrentHashMap.newKeySet<String>()

    fun needsFetch(gameId: String): Boolean =
        !File(metadataDir, "$gameId.json").isFile && gameId !in confirmedNotFoundIds

    fun clearConfirmedMisses(gameIds: Collection<String>) {
        confirmedNotFoundIds.removeAll(gameIds.toSet())
    }

    fun readCached(gameId: String): OnlineGameMetadata? {
        val file = File(metadataDir, "$gameId.json")
        if (!file.isFile) return null
        return runCatching { decodeMetadataJson(file.readText()) }
            .onFailure { Log.w(TAG, "Failed reading cached metadata for $gameId", it) }
            .getOrNull()
    }

    fun fetchMetadata(game: EmulatedGame, embeddedHeader: ParsedRomHeader? = null): MetadataFetchOutcome {
        readCached(game.id)?.let { return MetadataFetchOutcome.Found(it) }
        val rdbResult = loadSystemRdb(game.systemId)
        return when (rdbResult) {
            is RdbLoadResult.NetworkError -> MetadataFetchOutcome.NetworkError
            is RdbLoadResult.Loaded -> resolveFromRecords(game, embeddedHeader, rdbResult.records)
        }
    }

    private fun resolveFromRecords(
        game: EmulatedGame,
        embeddedHeader: ParsedRomHeader?,
        records: List<RdbGameRecord>,
    ): MetadataFetchOutcome {
        val hit = LibretroRdbParser.findBestRecord(
            records = records,
            cleanTitle = game.title,
            fileName = game.fileName,
            internalTitle = embeddedHeader?.internalTitle,
            serialCode = embeddedHeader?.serialCode,
        )
        return if (hit != null) {
            val meta = OnlineGameMetadata(
                canonicalTitle = hit.name.takeIf(String::isNotBlank),
                developer = hit.developer?.takeIf(String::isNotBlank),
                publisher = hit.publisher?.takeIf(String::isNotBlank),
                genre = hit.genre?.takeIf(String::isNotBlank),
                franchise = hit.franchise?.takeIf(String::isNotBlank),
                releaseYear = hit.releaseYear?.takeIf { it in 1970..2100 },
                maxPlayers = hit.maxPlayers?.takeIf { it in 1..16 },
                serial = hit.serial?.takeIf(String::isNotBlank),
                region = LibretroRdbParser.extractRegionFromTitle(hit.name),
            )
            saveMetadataJson(game.id, meta)
            confirmedNotFoundIds.remove(game.id)
            MetadataFetchOutcome.Found(meta)
        } else {
            confirmedNotFoundIds.add(game.id)
            MetadataFetchOutcome.NotFound
        }
    }

    private fun loadSystemRdb(systemId: EmulatedSystemId): RdbLoadResult {
        val cached = memoryRdb[systemId]?.get()?.takeIf { it.isNotEmpty() }
        if (cached != null) return RdbLoadResult.Loaded(cached)
        val lock = systemLocks.computeIfAbsent(systemId) { Any() }
        return synchronized(lock) {
            memoryRdb[systemId]?.get()?.takeIf { it.isNotEmpty() }?.let(RdbLoadResult::Loaded)
                ?: loadOrDownloadRdbFile(systemId)
        }
    }

    private fun loadOrDownloadRdbFile(systemId: EmulatedSystemId): RdbLoadResult {
        val rdbFile = File(rdbCacheDir, "${systemId.code}.rdb")
        val fresh = rdbFile.isFile &&
            rdbFile.length() > 16L &&
            System.currentTimeMillis() - rdbFile.lastModified() < RDB_CACHE_TTL_MS
        val download = if (fresh) {
            HttpFileResult.Success
        } else {
            LibretroHttpClient.fetchToFile(LibretroRdbParser.buildRdbUrl(systemId), rdbFile, MAX_RDB_BYTES)
        }
        return when {
            download == HttpFileResult.NetworkError && !rdbFile.isFile -> RdbLoadResult.NetworkError
            download == HttpFileResult.NotFound && !rdbFile.isFile -> RdbLoadResult.Loaded(emptyList())
            else -> {
                val parsed = parseRdbFile(rdbFile)
                if (parsed.isNotEmpty()) memoryRdb[systemId] = SoftReference(parsed)
                RdbLoadResult.Loaded(parsed)
            }
        }
    }

    private fun parseRdbFile(file: File): List<RdbGameRecord> = runCatching {
        if (!file.isFile) return@runCatching emptyList()
        FileInputStream(file).use { LibretroRdbParser.parseRecords(it) }
    }.onFailure { Log.w(TAG, "Failed parsing RDB ${file.name}", it) }.getOrDefault(emptyList())

    private fun saveMetadataJson(gameId: String, meta: OnlineGameMetadata) {
        runCatching {
            metadataDir.mkdirs()
            val target = File(metadataDir, "$gameId.json")
            val tmp = File(metadataDir, "$gameId.json.tmp")
            tmp.writeText(encodeMetadataJson(meta))
            if (!tmp.renameTo(target)) {
                target.writeText(encodeMetadataJson(meta))
                tmp.delete()
            }
        }.onFailure { Log.w(TAG, "Failed saving metadata JSON for $gameId", it) }
    }
}

private sealed interface RdbLoadResult {
    data class Loaded(val records: List<RdbGameRecord>) : RdbLoadResult
    data object NetworkError : RdbLoadResult
}

private fun encodeMetadataJson(meta: OnlineGameMetadata): String {
    val entries = listOf(
        "canonicalTitle" to meta.canonicalTitle,
        "developer" to meta.developer,
        "publisher" to meta.publisher,
        "genre" to meta.genre,
        "franchise" to meta.franchise,
        "releaseYear" to meta.releaseYear,
        "maxPlayers" to meta.maxPlayers,
        "serial" to meta.serial,
        "region" to meta.region,
    )
    return JSONObject().apply {
        entries.forEach { (key, value) -> if (value != null) put(key, value) }
    }.toString()
}

private fun decodeMetadataJson(raw: String): OnlineGameMetadata {
    val obj = JSONObject(raw)
    return OnlineGameMetadata(
        canonicalTitle = obj.optString("canonicalTitle").takeIf(String::isNotBlank),
        developer = obj.optString("developer").takeIf(String::isNotBlank),
        publisher = obj.optString("publisher").takeIf(String::isNotBlank),
        genre = obj.optString("genre").takeIf(String::isNotBlank),
        franchise = obj.optString("franchise").takeIf(String::isNotBlank),
        releaseYear = obj.optInt("releaseYear", 0).takeIf { it > 0 },
        maxPlayers = obj.optInt("maxPlayers", 0).takeIf { it > 0 },
        serial = obj.optString("serial").takeIf(String::isNotBlank),
        region = obj.optString("region").takeIf(String::isNotBlank),
    )
}
