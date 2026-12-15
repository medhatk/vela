package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import org.medhatk.vela.core.network.NetworkConnectivityMonitor
import org.medhatk.vela.domain.EmulatedGame
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

private const val TAG = "RomMetadataReader"
private const val MAX_METADATA_BYTES = 128 * 1024
private const val N64_HEADER_BYTES = 64
private const val GBA_HEADER_BYTES = 192
private const val SFO_HEADER_BYTES = 20
private const val SFO_UTF8_FORMAT = 0x0204
private const val SFO_INT32_FORMAT = 0x0404

data class ParsedRomHeader(
    val internalTitle: String? = null,
    val serialCode: String? = null,
    val region: String? = null,
    val version: String? = null,
    val formatLabel: String? = null,
)

data class RomAboutInfo(
    val displayTitle: String,
    val systemBadge: String,
    val coreSummary: String,
    val fileName: String,
    val fileSizeBytes: Long?,
    val savedSlotsCount: Int,
    val hasMemoryCardSave: Boolean,
    val header: ParsedRomHeader? = null,
    val onlineMetadata: OnlineGameMetadata? = null,
) {
    val hasEmbeddedMetadata: Boolean
        get() = header != null && listOf(
            header.internalTitle,
            header.serialCode,
            header.region,
            header.version,
            header.formatLabel,
        ).any { !it.isNullOrBlank() }

    val hasAnyRichMetadata: Boolean
        get() = hasEmbeddedMetadata || onlineMetadata?.hasAnyField == true
}

/**
 * Reads authentic embedded ROM metadata offline directly from SAF descriptors and merges any
 * locally cached Libretro Database metadata fetched when online.
 */
class RomMetadataReader(
    private val context: Context,
    private val saveStorage: EmulatorSaveStorage,
    private val onlineMetadataFetcher: OnlineGameMetadataFetcher? = null,
    private val networkMonitor: NetworkConnectivityMonitor? = null,
) {

    fun readEmbeddedHeader(game: EmulatedGame): ParsedRomHeader? =
        extractEmbeddedHeader(game, Uri.parse(game.contentUri))

    fun readAboutInfo(game: EmulatedGame): RomAboutInfo {
        val spec = EmulatorCoreRegistry.bySystem(game.systemId)
        val uri = Uri.parse(game.contentUri)
        val fileSize = queryFileSize(uri)
        val savedSlots = listOf(1, 2, 3).count { saveStorage.hasState(game.id, it) }
        val hasSram = saveStorage.loadSram(game.id)?.isNotEmpty() == true
        val parsed = extractEmbeddedHeader(game, uri)
        val onlineMeta = resolveOnlineMetadata(game, parsed)
        return RomAboutInfo(
            displayTitle = game.title,
            systemBadge = spec.shortBadge,
            coreSummary = "${spec.coreDisplayName} (${spec.coreLicense})",
            fileName = game.fileName,
            fileSizeBytes = fileSize,
            savedSlotsCount = savedSlots,
            hasMemoryCardSave = hasSram,
            header = parsed,
            onlineMetadata = onlineMeta,
        )
    }

    private fun resolveOnlineMetadata(game: EmulatedGame, parsed: ParsedRomHeader?): OnlineGameMetadata? {
        val fetcher = onlineMetadataFetcher ?: return null
        val cached = fetcher.readCached(game.id)
        return when {
            cached != null -> cached
            networkMonitor?.isCurrentlyOnline() == true && fetcher.needsFetch(game.id) ->
                (fetcher.fetchMetadata(game, parsed) as? MetadataFetchOutcome.Found)?.metadata

            else -> null
        }
    }

    private fun queryFileSize(uri: Uri): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0).takeIf { it > 0L } else null
        }
    }.getOrNull()

    private fun extractEmbeddedHeader(game: EmulatedGame, uri: Uri): ParsedRomHeader? = runCatching {
        val ext = EmulatorCoreRegistry.extensionOf(game.fileName)
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            FileInputStream(pfd.fileDescriptor).channel.use { ch ->
                readHeaderFromChannel(game.systemId, ext, ch)
            }
        }
    }.onFailure { Log.w(TAG, "Failed reading ROM metadata for ${game.fileName}", it) }.getOrNull()

    private fun readHeaderFromChannel(
        systemId: EmulatedSystemId,
        ext: String,
        channel: FileChannel,
    ): ParsedRomHeader? = if (ext == "pbp") {
        readSfoHeader(RomCoverExtractor.readPbpSlot(channel, 0, MAX_METADATA_BYTES), "PBP EBOOT")
    } else {
        when (systemId) {
            EmulatedSystemId.PSP -> readPspDiscHeader(ext, channel)
            EmulatedSystemId.PS1 -> readPs1DiscHeader(ext, channel)
            EmulatedSystemId.N64 -> readChannelExact(channel, 0L, N64_HEADER_BYTES)?.let(::parseN64Header)
            EmulatedSystemId.GBA -> readChannelExact(channel, 0L, GBA_HEADER_BYTES)?.let(::parseGbaHeader)
            EmulatedSystemId.SNES -> readSnesHeader(channel)
        }
    }

    private fun readSnesHeader(channel: FileChannel): ParsedRomHeader? {
        val smcOffset = if (channel.size() % 1024L == 512L) 512L else 0L
        val candidates = listOf(0x7FC0L to "SNES LoROM", 0xFFC0L to "SNES HiROM")
        return candidates.firstNotNullOfOrNull { (addr, label) ->
            readChannelExact(channel, smcOffset + addr, 32)?.let { parseSnesHeader(it, label) }
        }
    }

    private fun readPspDiscHeader(ext: String, channel: FileChannel): ParsedRomHeader? = when (ext) {
        "iso" -> readSfoHeader(
            RomCoverExtractor.findIsoFileBytes(
                IsoSectorReader(channel),
                listOf("PSP_GAME", "PARAM.SFO"),
                MAX_METADATA_BYTES,
            ),
            "PSP UMD ISO",
        )

        "cso" -> readSfoHeader(
            CisoSectorReader.create(channel)?.let {
                RomCoverExtractor.findIsoFileBytes(it, listOf("PSP_GAME", "PARAM.SFO"), MAX_METADATA_BYTES)
            },
            "PSP CISO",
        )

        else -> null
    }

    private fun readPs1DiscHeader(ext: String, channel: FileChannel): ParsedRomHeader? =
        if (ext == "iso") {
            RomCoverExtractor.findIsoFileBytes(IsoSectorReader(channel), listOf("SYSTEM.CNF"), MAX_METADATA_BYTES)
                ?.toString(Charsets.ISO_8859_1)?.let(::parsePs1SystemCnf)
        } else {
            null
        }

    private fun readSfoHeader(sfoBytes: ByteArray?, container: String): ParsedRomHeader? =
        sfoBytes?.let(::parseParamSfo)?.let { sfoToHeader(it, container) }

    companion object {
        private val PS1_SERIAL_REGEX = Regex("""([A-Z]{4})[_-]?(\d{3})\.?(\d{2})""")

        internal fun parseParamSfo(bytes: ByteArray): Map<String, String> {
            if (!hasValidSfoMagic(bytes)) return emptyMap()
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val keyTableStart = buf.getInt(8)
            val dataTableStart = buf.getInt(12)
            val count = buf.getInt(16).coerceIn(0, 128)
            return buildMap {
                for (i in 0 until count) {
                    val entryOff = SFO_HEADER_BYTES + i * 16
                    if (entryOff + 16 > bytes.size) break
                    readSfoEntry(bytes, buf, entryOff, keyTableStart, dataTableStart)?.let { (k, v) -> put(k, v) }
                }
            }
        }

        private fun sfoToHeader(sfo: Map<String, String>, container: String): ParsedRomHeader? {
            if (sfo.isEmpty()) return null
            val discId = sfo["DISC_ID"]?.trim()?.takeIf(String::isNotBlank)
            val fw = sfo["PSP_SYSTEM_VER"]?.trim()?.takeIf(String::isNotBlank)
            val format = if (fw != null) "$container · FW $fw" else container
            return ParsedRomHeader(
                internalTitle = sfo["TITLE"]?.replace('\n', ' ')?.trim()?.takeIf(String::isNotBlank),
                serialCode = discId,
                region = discId?.let(::regionFromSonySerial),
                version = sfo["DISC_VERSION"]?.trim()?.takeIf(String::isNotBlank),
                formatLabel = format,
            )
        }

        internal fun parseN64Header(raw64: ByteArray): ParsedRomHeader? {
            val (normalized, format) = raw64.takeIf { it.size >= N64_HEADER_BYTES }
                ?.let(::normalizeN64Bytes) ?: return null
            val title = String(normalized, 0x20, 20, Charsets.ISO_8859_1).trim().takeIf(String::isNotBlank)
            val code = String(normalized, 0x3B, 4, Charsets.ISO_8859_1).trim().takeIf { it.all(Char::isLetterOrDigit) }
            val regionChar = normalized[0x3E].toInt().toChar()
            val rev = normalized[0x3F].toInt() and 0xFF
            return ParsedRomHeader(
                internalTitle = title,
                serialCode = code,
                region = regionFromNintendoCode(regionChar),
                version = "1.$rev",
                formatLabel = format,
            )
        }

        internal fun parseGbaHeader(raw192: ByteArray): ParsedRomHeader? {
            if (raw192.size < GBA_HEADER_BYTES || raw192[0xB2] != 0x96.toByte()) return null
            val title = String(raw192, 0xA0, 12, Charsets.ISO_8859_1).trim('\u0000', ' ').takeIf(String::isNotBlank)
            val code = String(raw192, 0xAC, 4, Charsets.ISO_8859_1).trim('\u0000', ' ')
                .takeIf { it.length == 4 && it.all(Char::isLetterOrDigit) }
            val maker = String(raw192, 0xB0, 2, Charsets.ISO_8859_1).trim('\u0000', ' ')
                .takeIf { it.length == 2 && it.all(Char::isLetterOrDigit) }
            val region = code?.lastOrNull()?.let(::regionFromNintendoCode)
            val rev = raw192[0xBC].toInt() and 0xFF
            return ParsedRomHeader(
                internalTitle = title,
                serialCode = code,
                region = region,
                version = "1.$rev",
                formatLabel = if (maker != null) "GBA ROM · Maker $maker" else "GBA ROM",
            )
        }

        internal fun parsePs1SystemCnf(cnfText: String): ParsedRomHeader? {
            val match = PS1_SERIAL_REGEX.find(cnfText.uppercase()) ?: return null
            val prefix = match.groupValues[1]
            val serial = "$prefix-${match.groupValues[2]}${match.groupValues[3]}"
            return ParsedRomHeader(
                serialCode = serial,
                region = regionFromSonySerial(prefix),
                formatLabel = "PS1 ISO9660",
            )
        }

        internal fun parseSnesHeader(raw32: ByteArray, mapLabel: String = "SNES ROM"): ParsedRomHeader? {
            val valid = raw32.size >= 32 && run {
                val buf = ByteBuffer.wrap(raw32).order(ByteOrder.LITTLE_ENDIAN)
                val complement = buf.getShort(28).toInt() and 0xFFFF
                val checksum = buf.getShort(30).toInt() and 0xFFFF
                (complement xor checksum) == 0xFFFF
            }
            if (!valid) return null
            val title = String(raw32, 0, 21, Charsets.ISO_8859_1)
                .filter { it in ' '..'~' }
                .trim()
                .takeIf(String::isNotBlank)
            val regionCode = raw32[25].toInt() and 0xFF
            val rev = raw32[27].toInt() and 0xFF
            return ParsedRomHeader(
                internalTitle = title,
                region = SNES_REGION_CODES[regionCode],
                version = "1.$rev",
                formatLabel = mapLabel,
            )
        }

        fun formatByteSize(bytes: Long): String = when {
            bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}

private fun hasValidSfoMagic(bytes: ByteArray): Boolean = bytes.size >= SFO_HEADER_BYTES &&
    bytes[0] == 0x00.toByte() &&
    bytes[1] == 'P'.code.toByte() &&
    bytes[2] == 'S'.code.toByte() &&
    bytes[3] == 'F'.code.toByte()

private fun readSfoEntry(
    bytes: ByteArray,
    buf: ByteBuffer,
    entryOff: Int,
    keyTableStart: Int,
    dataTableStart: Int,
): Pair<String, String>? {
    val keyOff = keyTableStart + (buf.getShort(entryOff).toInt() and 0xFFFF)
    val fmt = buf.getShort(entryOff + 2).toInt() and 0xFFFF
    val dataLen = buf.getInt(entryOff + 4)
    val dataOff = dataTableStart + buf.getInt(entryOff + 12)
    val key = readNullTerminatedAscii(bytes, keyOff)
    val value = decodeSfoValue(bytes, fmt, dataOff, dataLen)
    return if (key.isNotBlank() && !value.isNullOrBlank()) key to value else null
}

private fun normalizeN64Bytes(raw: ByteArray): Pair<ByteArray, String>? {
    val magic = ((raw[0].toInt() and 0xFF) shl 24) or
        ((raw[1].toInt() and 0xFF) shl 16) or
        ((raw[2].toInt() and 0xFF) shl 8) or
        (raw[3].toInt() and 0xFF)
    return when (magic) {
        0x80371240.toInt() -> raw to "Big-Endian (.z64)"
        0x37804012 -> ByteArray(N64_HEADER_BYTES) { i -> raw[if (i % 2 == 0) i + 1 else i - 1] } to
            "Byte-Swapped (.v64)"

        0x40123780 -> ByteArray(N64_HEADER_BYTES) { i -> raw[(i and 0xFC) + (3 - (i and 3))] } to
            "Little-Endian (.n64)"

        else -> null
    }
}

private fun decodeSfoValue(bytes: ByteArray, fmt: Int, off: Int, len: Int): String? = when {
    off < 0 || len <= 0 || off + len > bytes.size -> null
    fmt == SFO_UTF8_FORMAT -> String(bytes, off, len, Charsets.UTF_8).trim('\u0000', ' ')
    fmt == SFO_INT32_FORMAT && len >= 4 ->
        ByteBuffer.wrap(bytes, off, 4).order(ByteOrder.LITTLE_ENDIAN).int.toString()

    else -> null
}

private fun readNullTerminatedAscii(bytes: ByteArray, start: Int): String {
    if (start !in bytes.indices) return ""
    var end = start
    while (end < bytes.size && bytes[end] != 0.toByte() && end - start < 64) end += 1
    return String(bytes, start, end - start, Charsets.US_ASCII)
}

private val SONY_REGION_PREFIXES: Map<String, String> = mapOf(
    "UCUS" to "USA (NTSC-U)",
    "ULUS" to "USA (NTSC-U)",
    "SLUS" to "USA (NTSC-U)",
    "SCUS" to "USA (NTSC-U)",
    "UCES" to "Europe (PAL)",
    "ULES" to "Europe (PAL)",
    "SLES" to "Europe (PAL)",
    "SCES" to "Europe (PAL)",
    "UCJS" to "Japan (NTSC-J)",
    "ULJS" to "Japan (NTSC-J)",
    "SLPS" to "Japan (NTSC-J)",
    "SCPS" to "Japan (NTSC-J)",
    "ULJM" to "Japan (NTSC-J)",
    "UCJM" to "Japan (NTSC-J)",
    "UCAS" to "Asia",
    "ULAS" to "Asia",
)

private fun regionFromSonySerial(code: String): String? = SONY_REGION_PREFIXES[code.take(4)]

private val SNES_REGION_CODES: Map<Int, String> = mapOf(
    0x00 to "Japan",
    0x01 to "USA",
    0x02 to "Europe",
    0x03 to "Sweden",
    0x04 to "Finland",
    0x05 to "Denmark",
    0x06 to "France",
    0x07 to "Netherlands",
    0x08 to "Spain",
    0x09 to "Germany",
    0x0A to "Italy",
    0x0B to "China",
    0x0D to "Korea",
    0x0E to "International",
    0x0F to "Canada",
    0x10 to "Brazil",
    0x11 to "Australia",
)

private fun regionFromNintendoCode(ch: Char): String? = when (ch.uppercaseChar()) {
    'E' -> "USA"
    'J' -> "Japan"
    'P', 'X', 'Y' -> "Europe"
    'D' -> "Germany"
    'F' -> "France"
    'I' -> "Italy"
    'S' -> "Spain"
    'U' -> "Australia"
    else -> null
}
