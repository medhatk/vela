package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.zip.Inflater

private const val TAG = "RomCoverExtractor"
private const val SECTOR_SIZE = 2048
private const val PVD_SECTOR = 16
private const val MAX_COVER_BYTES = 2 * 1024 * 1024
private const val PBP_HEADER_BYTES = 40
private const val CISO_HEADER_BYTES = 24
private val PNG_MAGIC = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
private val PBP_MAGIC = byteArrayOf(0x00, 'P'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte())
private val CISO_MAGIC = "CISO".toByteArray(Charsets.US_ASCII)
private val ISO_PVD_MAGIC = byteArrayOf(
    1,
    'C'.code.toByte(),
    'D'.code.toByte(),
    '0'.code.toByte(),
    '0'.code.toByte(),
    '1'.code.toByte(),
)

/**
 * Extracts embedded official artwork (`PIC1.PNG` or `ICON0.PNG`) offline from PSP `.iso`, `.cso`,
 * and `.pbp` (and PS1 `.pbp`) disc images without copying full ROM files or accessing the network.
 */
class RomCoverExtractor(private val context: Context) {

    private val coversDir: File
        get() = File(context.filesDir, "emulation/covers").apply { mkdirs() }

    fun extractCoverToFileUri(gameId: String, contentUri: String, fileName: String): String? {
        val ext = EmulatorCoreRegistry.extensionOf(fileName)
        if (ext !in EMBEDDED_COVER_EXTENSIONS) return null
        val targetFile = File(coversDir, "$gameId.png")
        return when {
            targetFile.isFile && targetFile.length() > 0L -> Uri.fromFile(targetFile).toString()
            else -> extractPngBytes(contentUri, ext)?.let { pngBytes ->
                runCatching {
                    targetFile.writeBytes(pngBytes)
                    Uri.fromFile(targetFile).toString()
                }.onFailure { Log.w(TAG, "Failed writing extracted cover for $gameId", it) }.getOrNull()
            }
        }
    }

    private fun extractPngBytes(contentUri: String, ext: String): ByteArray? = runCatching {
        context.contentResolver.openFileDescriptor(Uri.parse(contentUri), "r")?.use { pfd ->
            FileInputStream(pfd.fileDescriptor).channel.use { channel ->
                when (ext) {
                    "pbp" -> extractFromPbp(channel)
                    "iso" -> extractFromSectorReader(IsoSectorReader(channel))
                    "cso" -> CisoSectorReader.create(channel)?.let(::extractFromSectorReader)
                    else -> null
                }
            }
        }
    }.onFailure { Log.w(TAG, "Failed extracting embedded cover from $contentUri", it) }.getOrNull()

    companion object {
        private val EMBEDDED_COVER_EXTENSIONS = setOf("pbp", "iso", "cso")

        internal fun extractFromPbp(channel: FileChannel): ByteArray? =
            // Prefer PIC1.PNG (slot 4, 480x272 widescreen), fall back to ICON0.PNG (slot 1, 144x80).
            listOf(4, 1).firstNotNullOfOrNull { slot ->
                readPbpSlot(channel, slot, MAX_COVER_BYTES)?.takeIf(::isValidPng)
            }

        internal fun readPbpSlot(channel: FileChannel, slotIndex: Int, maxBytes: Int): ByteArray? {
            val header = if (slotIndex in 0..7) {
                readChannelExact(channel, 0L, PBP_HEADER_BYTES)?.takeIf { hasPrefix(it, PBP_MAGIC) }
            } else {
                null
            } ?: return null
            val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val start = buf.getInt(8 + slotIndex * 4)
            val fileSize = channel.size().toInt().coerceAtLeast(0)
            val rawEnd = if (slotIndex < 7) buf.getInt(8 + (slotIndex + 1) * 4) else fileSize
            val length = rawEnd.coerceAtMost(fileSize) - start
            return if (start >= PBP_HEADER_BYTES && length in 1..maxBytes) {
                readChannelExact(channel, start.toLong(), length)
            } else {
                null
            }
        }

        internal fun extractFromSectorReader(reader: IsoVolumeReader): ByteArray? =
            (findIsoFileBytes(reader, listOf("PSP_GAME", "PIC1.PNG"), MAX_COVER_BYTES)
                ?: findIsoFileBytes(reader, listOf("PSP_GAME", "ICON0.PNG"), MAX_COVER_BYTES))
                ?.takeIf(::isValidPng)

        internal fun findIsoFileBytes(
            reader: IsoVolumeReader,
            pathSegments: List<String>,
            maxBytes: Int,
        ): ByteArray? {
            val pvd = reader.readSector(PVD_SECTOR)
                ?.takeIf { it.size >= 190 && hasPrefix(it, ISO_PVD_MAGIC) } ?: return null
            val root = IsoDirRecord(extent = readLeInt(pvd, 158), size = readLeInt(pvd, 166))
            val resolved = pathSegments.fold<String, IsoDirRecord?>(root) { acc, segment ->
                acc?.let { findDirectoryEntry(reader, it.extent, it.size, segment) }
            }
            return resolved?.takeIf { it.size in 1..maxBytes }
                ?.let { readExtentBytes(reader, it.extent, it.size) }
        }

        private fun findDirectoryEntry(
            reader: IsoVolumeReader,
            dirExtent: Int,
            dirSize: Int,
            targetName: String,
        ): IsoDirRecord? {
            val dirBytes = readExtentBytes(reader, dirExtent, dirSize.coerceIn(0, 256 * 1024)) ?: return null
            var offset = 0
            var matched: IsoDirRecord? = null
            while (offset < dirBytes.size && matched == null) {
                val recLen = dirBytes[offset].toInt() and 0xFF
                if (recLen == 0) {
                    offset = ((offset / SECTOR_SIZE) + 1) * SECTOR_SIZE
                } else if (offset + recLen <= dirBytes.size && recLen >= 34) {
                    matched = parseMatchingRecord(dirBytes, offset, targetName)
                    offset += recLen
                } else {
                    offset = dirBytes.size
                }
            }
            return matched
        }

        private fun parseMatchingRecord(dirBytes: ByteArray, offset: Int, targetName: String): IsoDirRecord? {
            val nameLen = dirBytes[offset + 32].toInt() and 0xFF
            if (offset + 33 + nameLen > dirBytes.size) return null
            val cleanName = String(dirBytes, offset + 33, nameLen, Charsets.ISO_8859_1).substringBefore(';')
            return if (cleanName.equals(targetName, ignoreCase = true)) {
                IsoDirRecord(extent = readLeInt(dirBytes, offset + 2), size = readLeInt(dirBytes, offset + 10))
            } else {
                null
            }
        }

        private fun readExtentBytes(reader: IsoVolumeReader, startSector: Int, byteLength: Int): ByteArray? {
            if (startSector < 0 || byteLength <= 0) return null
            val out = ByteArray(byteLength)
            var written = 0
            var sectorIdx = startSector
            var failed = false
            while (written < byteLength && !failed) {
                val sector = reader.readSector(sectorIdx)
                if (sector == null) {
                    failed = true
                } else {
                    val copyLen = minOf(SECTOR_SIZE, byteLength - written)
                    System.arraycopy(sector, 0, out, written, copyLen)
                    written += copyLen
                    sectorIdx += 1
                }
            }
            return if (failed) null else out
        }

        internal fun isValidPng(bytes: ByteArray): Boolean = hasPrefix(bytes, PNG_MAGIC)
    }
}

internal interface IsoVolumeReader {
    fun readSector(sectorIndex: Int): ByteArray?
}

private data class IsoDirRecord(val extent: Int, val size: Int)

internal class IsoSectorReader(private val channel: FileChannel) : IsoVolumeReader {
    override fun readSector(sectorIndex: Int): ByteArray? =
        readChannelExact(channel, sectorIndex.toLong() * SECTOR_SIZE, SECTOR_SIZE)
}

internal class CisoSectorReader private constructor(
    private val channel: FileChannel,
    private val blockSize: Int,
    private val align: Int,
    private val indexTable: IntArray,
) : IsoVolumeReader {

    override fun readSector(sectorIndex: Int): ByteArray? {
        val validIndex = blockSize == SECTOR_SIZE && sectorIndex >= 0 && sectorIndex + 1 < indexTable.size
        if (!validIndex) return null
        val entry = indexTable[sectorIndex]
        val nextEntry = indexTable[sectorIndex + 1]
        val uncompressed = (entry and Int.MIN_VALUE) != 0
        val startOffset = (entry and 0x7FFFFFFF).toLong() shl align
        val endOffset = (nextEntry and 0x7FFFFFFF).toLong() shl align
        val readLen = if (uncompressed) blockSize else (endOffset - startOffset).toInt()
        val raw = if (readLen in 1..(blockSize * 4)) readChannelExact(channel, startOffset, readLen) else null
        return raw?.let { if (uncompressed) it else inflateRawBlock(it, blockSize) }
    }

    private fun inflateRawBlock(compressed: ByteArray, expectedSize: Int): ByteArray? {
        val inflater = Inflater(true)
        return try {
            inflater.setInput(compressed)
            val output = ByteArray(expectedSize)
            val count = inflater.inflate(output)
            if (count > 0) output else null
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    companion object {
        fun create(channel: FileChannel): CisoSectorReader? {
            val header = readChannelExact(channel, 0L, CISO_HEADER_BYTES)?.takeIf { hasPrefix(it, CISO_MAGIC) }
                ?: return null
            val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val totalBytes = buf.getLong(8)
            val blockSize = buf.getInt(16)
            val align = header[21].toInt() and 0xFF
            return if (blockSize == SECTOR_SIZE && totalBytes > 0L) {
                val totalBlocks = (totalBytes / blockSize).toInt().coerceAtMost(2_000_000)
                readChannelExact(channel, CISO_HEADER_BYTES.toLong(), (totalBlocks + 1) * 4)?.let { indexBytes ->
                    val idxBuf = ByteBuffer.wrap(indexBytes).order(ByteOrder.LITTLE_ENDIAN)
                    CisoSectorReader(channel, blockSize, align, IntArray(totalBlocks + 1) { idxBuf.getInt(it * 4) })
                }
            } else {
                null
            }
        }
    }
}

private fun hasPrefix(bytes: ByteArray, prefix: ByteArray): Boolean =
    bytes.size >= prefix.size && prefix.indices.all { i -> bytes[i] == prefix[i] }

internal fun readChannelExact(channel: FileChannel, position: Long, length: Int): ByteArray? {
    if (position < 0L || length <= 0 || position + length > channel.size()) return null
    val bytes = ByteArray(length)
    val buffer = ByteBuffer.wrap(bytes)
    var pos = position
    var failed = false
    while (buffer.hasRemaining() && !failed) {
        val read = channel.read(buffer, pos)
        if (read <= 0) failed = true else pos += read
    }
    return if (failed) null else bytes
}

private fun readLeInt(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 3].toInt() and 0xFF) shl 24)
