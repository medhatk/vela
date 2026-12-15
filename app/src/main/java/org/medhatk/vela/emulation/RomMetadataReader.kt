package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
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
) {
    val hasEmbeddedMetadata: Boolean
        get() = header != null && listOf(
            header.internalTitle,
            header.serialCode,
            header.region,
            header.version,
            header.formatLabel,
        ).any { !it.isNullOrBlank() }
}

/**
 * Reads authentic embedded ROM metadata offline directly from SAF descriptors:
 * - PSP (`.iso`, `.cso`, `.pbp`) & PS1 (`.pbp`): `PARAM.SFO` (`TITLE`, `DISC_ID`, `DISC_VERSION`, `PSP_SYSTEM_VER`)
 * - N64 (`.z64`, `.v64`, `.n64`): 64-byte ROM header (endian-normalized internal title, game code, region, version)
 * - GBA (`.gba`): 192-byte cartridge header (internal title, 4-char game code, maker code, region, revision)
 * - PS1 (`.iso`): `SYSTEM.CNF` disc serial (`SLUS`/`SCES`/`SLPS`) and region
 */
class RomMetadataReader(
    private val context: Context,
    private val saveStorage: EmulatorSaveStorage,
) {

    fun readAboutInfo(game: EmulatedGame): RomAboutInfo {
        val spec = EmulatorCoreRegistry.bySystem(game.systemId)
        val uri = Uri.parse(game.contentUri)
        val fileSize = queryFileSize(uri)
        val savedSlots = listOf(1, 2, 3).count { saveStorage.hasState(game.id, it) }
        val hasSram = saveStorage.loadSram(game.id)?.isNotEmpty() == true
        val parsed = extractEmbeddedHeader(game, uri)
        return RomAboutInfo(
            displayTitle = game.title,
            systemBadge = spec.shortBadge,
            coreSummary = "${spec.coreDisplayName} (${spec.coreLicense})",
            fileName = game.fileName,
            fileSizeBytes = fileSize,
            savedSlotsCount = savedSlots,
            hasMemoryCardSave = hasSram,
            header = parsed,
        )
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
    ): ParsedRomHeader? = when {
        ext == "pbp" -> RomCoverExtractor.readPbpSlot(channel, 0, MAX_METADATA_BYTES)
            ?.let(::parseParamSfo)?.let { sfoToHeader(it, "PBP EBOOT") }

        systemId == EmulatedSystemId.PSP && ext == "iso" ->
            RomCoverExtractor.findIsoFileBytes(
                IsoSectorReader(channel),
                listOf("PSP_GAME", "PARAM.SFO"),
                MAX_METADATA_BYTES,
            )?.let(::parseParamSfo)?.let { sfoToHeader(it, "PSP UMD ISO") }

        systemId == EmulatedSystemId.PSP && ext == "cso" -> CisoSectorReader.create(channel)
            ?.let { RomCoverExtractor.findIsoFileBytes(it, listOf("PSP_GAME", "PARAM.SFO"), MAX_METADATA_BYTES) }
            ?.let(::parseParamSfo)?.let { sfoToHeader(it, "PSP CISO") }

        systemId == EmulatedSystemId.PS1 && ext == "iso" ->
            RomCoverExtractor.findIsoFileBytes(IsoSectorReader(channel), listOf("SYSTEM.CNF"), MAX_METADATA_BYTES)
                ?.toString(Charsets.ISO_8859_1)?.let(::parsePs1SystemCnf)

        systemId == EmulatedSystemId.N64 -> readChannelExact(channel, 0L, N64_HEADER_BYTES)?.let(::parseN64Header)
        systemId == EmulatedSystemId.GBA -> readChannelExact(channel, 0L, GBA_HEADER_BYTES)?.let(::parseGbaHeader)
        else -> null
    }

    companion object {
        private val PS1_SERIAL_REGEX = Regex("""([A-Z]{4})[_-]?(\d{3})\.?(\d{2})""")

        internal fun parseParamSfo(bytes: ByteArray): Map<String, String> {
            val validMagic = bytes.size >= SFO_HEADER_BYTES &&
                bytes[0] == 0x00.toByte() && bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'S'.code.toByte() && bytes[3] == 'F'.code.toByte()
            if (!validMagic) return emptyMap()
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val keyTableStart = buf.getInt(8)
            val dataTableStart = buf.getInt(12)
            val count = buf.getInt(16).coerceIn(0, 128)
            return buildMap {
                for (i in 0 until count) {
                    val entryOff = SFO_HEADER_BYTES + i * 16
                    if (entryOff + 16 > bytes.size) break
                    val keyOff = keyTableStart + (buf.getShort(entryOff).toInt() and 0xFFFF)
                    val fmt = buf.getShort(entryOff + 2).toInt() and 0xFFFF
                    val dataLen = buf.getInt(entryOff + 4)
                    val dataOff = dataTableStart + buf.getInt(entryOff + 12)
                    val key = readNullTerminatedAscii(bytes, keyOff)
                    val value = decodeSfoValue(bytes, fmt, dataOff, dataLen)
                    if (key.isNotBlank() && !value.isNullOrBlank()) put(key, value)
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
            if (raw64.size < N64_HEADER_BYTES) return null
            val (normalized, format) = normalizeN64Bytes(raw64) ?: return null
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

        fun formatByteSize(bytes: Long): String = when {
            bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}

private fun normalizeN64Bytes(raw: ByteArray): Pair<ByteArray, String>? {
    val b0 = raw[0].toInt() and 0xFF
    val b1 = raw[1].toInt() and 0xFF
    val b2 = raw[2].toInt() and 0xFF
    val b3 = raw[3].toInt() and 0xFF
    return when {
        b0 == 0x80 && b1 == 0x37 && b2 == 0x12 && b3 == 0x40 -> raw to "Big-Endian (.z64)"
        b0 == 0x37 && b1 == 0x80 && b2 == 0x40 && b3 == 0x12 -> {
            val out = ByteArray(N64_HEADER_BYTES) { i -> raw[if (i % 2 == 0) i + 1 else i - 1] }
            out to "Byte-Swapped (.v64)"
        }

        b0 == 0x40 && b1 == 0x12 && b2 == 0x37 && b3 == 0x80 -> {
            val out = ByteArray(N64_HEADER_BYTES) { i -> raw[(i and 0xFC) + (3 - (i and 3))] }
            out to "Little-Endian (.n64)"
        }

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

private fun regionFromSonySerial(code: String): String? = when {
    code.startsWith("UCUS") || code.startsWith("ULUS") || code.startsWith("SLUS") || code.startsWith("SCUS") ->
        "USA (NTSC-U)"

    code.startsWith("UCES") || code.startsWith("ULES") || code.startsWith("SLES") || code.startsWith("SCES") ->
        "Europe (PAL)"

    code.startsWith("UCJS") || code.startsWith("ULJS") || code.startsWith("SLPS") || code.startsWith("SCPS") ||
        code.startsWith("ULJM") || code.startsWith("UCJM") -> "Japan (NTSC-J)"

    code.startsWith("UCAS") || code.startsWith("ULAS") -> "Asia"
    else -> null
}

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
