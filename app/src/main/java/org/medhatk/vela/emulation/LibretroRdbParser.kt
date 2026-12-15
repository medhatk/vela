package org.medhatk.vela.emulation

import java.io.BufferedInputStream
import java.io.InputStream
import java.net.URLEncoder

private const val RDB_HEADER_SIZE = 16
private const val RDB_MAGIC = "RARCHDB\u0000"
private const val RDB_BASE_URL = "https://raw.githubusercontent.com/libretro/libretro-database/master/rdb"

data class RdbGameRecord(
    val name: String,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val franchise: String? = null,
    val releaseYear: Int? = null,
    val maxPlayers: Int? = null,
    val serial: String? = null,
)

/**
 * Pure-Kotlin streaming parser and matcher for official Libretro `.rdb` (`RARCHDB`) MessagePack
 * metadata databases (`https://github.com/libretro/libretro-database`).
 */
internal object LibretroRdbParser {

    private val NON_ALNUM_UPPER = Regex("""[^A-Z0-9]""")
    private val REGION_PATTERNS = listOf(
        "(USA, Europe)" to "USA / Europe",
        "(USA)" to "USA",
        "(Europe)" to "Europe",
        "(World)" to "World",
        "(Japan)" to "Japan",
        "(Asia)" to "Asia",
        "(Korea)" to "Korea",
        "(France)" to "France",
        "(Germany)" to "Germany",
        "(Spain)" to "Spain",
        "(Italy)" to "Italy",
        "(Australia)" to "Australia",
    )

    fun buildRdbUrl(systemId: EmulatedSystemId): String {
        val file = URLEncoder.encode("${OnlineCoverArtMatcher.systemDirectory(systemId)}.rdb", "UTF-8")
            .replace("+", "%20")
        return "$RDB_BASE_URL/$file"
    }

    fun normalizeSerial(raw: String?): String? = raw
        ?.uppercase()
        ?.replace(NON_ALNUM_UPPER, "")
        ?.takeIf { it.length >= 4 }

    fun extractRegionFromTitle(canonicalTitle: String?): String? =
        canonicalTitle?.takeIf(String::isNotBlank)?.let { title ->
            REGION_PATTERNS.firstOrNull { (tag, _) -> tag in title }?.second
        }

    fun parseRecords(input: InputStream): List<RdbGameRecord> {
        val reader = RdbMsgPackReader(BufferedInputStream(input, 32 * 1024))
        val header = reader.readExact(RDB_HEADER_SIZE)
        if (header == null || String(header, 0, 8, Charsets.US_ASCII) != RDB_MAGIC) return emptyList()
        val metadataOffset = readBigEndianLong(header, 8)
        val limit = if (metadataOffset > RDB_HEADER_SIZE) metadataOffset else Long.MAX_VALUE
        val records = ArrayList<RdbGameRecord>(512)
        var keepReading = true
        while (reader.position < limit && keepReading) {
            val tag = reader.readByte()
            val rec = if (tag >= 0 && tag != 0xC0) reader.readRecordMap(tag) else null
            if (rec != null) records.add(rec) else keepReading = false
        }
        return records
    }

    fun findBestRecord(
        records: List<RdbGameRecord>,
        cleanTitle: String,
        fileName: String,
        internalTitle: String? = null,
        serialCode: String? = null,
    ): RdbGameRecord? {
        if (records.isEmpty()) return null
        val targetSerial = normalizeSerial(serialCode)
        val serialHit = targetSerial?.let { code ->
            records.firstOrNull { normalizeSerial(it.serial) == code }
        }
        return serialHit ?: matchByTitle(records, cleanTitle, fileName, internalTitle)
    }

    private fun matchByTitle(
        records: List<RdbGameRecord>,
        cleanTitle: String,
        fileName: String,
        internalTitle: String?,
    ): RdbGameRecord? {
        val names = records.map { it.name }
        val primary = OnlineCoverArtMatcher.findBestIndexMatch(cleanTitle, fileName, names)
        val matchedName = primary ?: internalTitle
            ?.takeIf { it.isNotBlank() && !it.equals(cleanTitle, ignoreCase = true) }
            ?.let { OnlineCoverArtMatcher.findBestIndexMatch(it, fileName, names) }
        return matchedName?.let { target -> records.firstOrNull { it.name == target } }
    }
}

private fun readBigEndianLong(bytes: ByteArray, offset: Int): Long {
    var value = 0L
    for (i in 0 until 8) {
        value = (value shl 8) or (bytes[offset + i].toLong() and 0xFFL)
    }
    return value
}

private val FIXED_SKIP_TABLE: Map<Int, Int> = mapOf(
    0xC0 to 0,
    0xC2 to 0,
    0xC3 to 0,
    0xCC to 1,
    0xD0 to 1,
    0xCD to 2,
    0xD1 to 2,
    0xD4 to 2,
    0xD5 to 3,
    0xCA to 4,
    0xCE to 4,
    0xD2 to 4,
    0xD6 to 5,
    0xCB to 8,
    0xCF to 8,
    0xD3 to 8,
    0xD7 to 9,
    0xD8 to 17,
)

internal fun fixedRdbSkipBytes(tag: Int): Int? =
    if (tag in 0x00..0x7F || tag in 0xE0..0xFF) 0 else FIXED_SKIP_TABLE[tag]
