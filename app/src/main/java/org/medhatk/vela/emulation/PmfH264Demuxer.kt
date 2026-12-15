package org.medhatk.vela.emulation

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal data class H264Frame(
    val annexBBytes: ByteArray,
    val isKeyFrame: Boolean,
)

internal data class DemuxedH264Stream(
    val sps: ByteArray,
    val pps: ByteArray,
    val frames: List<H264Frame>,
)

/**
 * Pure-Kotlin demuxer for PSP `ICON1.PMF` (`PSMF`) video containers.
 * Extracts MPEG-2 Program Stream video stream (`0xE0`) PES payloads and splits the
 * embedded H.264 Annex-B NAL units into SPS, PPS, and frame slices for Android `MediaMuxer`.
 */
internal object PmfH264Demuxer {

    private val PSMF_MAGIC = byteArrayOf('P'.code.toByte(), 'S'.code.toByte(), 'M'.code.toByte(), 'F'.code.toByte())
    private val START_CODE_4 = byteArrayOf(0, 0, 0, 1)
    private const val PSMF_MIN_HEADER = 16
    private const val STREAM_ID_VIDEO_0 = 0xE0
    private const val STREAM_ID_PACK = 0xBA

    fun demux(pmfBytes: ByteArray): DemuxedH264Stream? {
        val range = parsePsmfStreamRange(pmfBytes) ?: return null
        val annexB = extractVideoPesPayload(pmfBytes, range.first, range.second)
        return splitH264NalUnits(annexB)
    }

    private fun parsePsmfStreamRange(bytes: ByteArray): Pair<Int, Int>? {
        val validMagic = bytes.size >= PSMF_MIN_HEADER &&
            PSMF_MAGIC.indices.all { i -> bytes[i] == PSMF_MAGIC[i] }
        if (!validMagic) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val offset = buf.getInt(8)
        val declaredSize = buf.getInt(12)
        val end = if (declaredSize > 0) minOf(offset + declaredSize, bytes.size) else bytes.size
        return if (offset in PSMF_MIN_HEADER until end) offset to end else null
    }

    private fun extractVideoPesPayload(bytes: ByteArray, start: Int, end: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var pos = start
        while (pos + 6 <= end) {
            if (isStartCode3(bytes, pos)) {
                pos = handlePsPacket(bytes, pos, end, out)
            } else {
                pos += 1
            }
        }
        return out.toByteArray()
    }

    private fun handlePsPacket(bytes: ByteArray, pos: Int, end: Int, out: ByteArrayOutputStream): Int {
        val streamId = bytes[pos + 3].toInt() and 0xFF
        return when {
            streamId == STREAM_ID_PACK -> skipPackHeader(bytes, pos, end)
            streamId == STREAM_ID_VIDEO_0 -> appendVideoPes(bytes, pos, end, out)
            streamId >= 0xBB -> skipGenericPes(bytes, pos, end)
            else -> pos + 3
        }
    }

    private fun skipPackHeader(bytes: ByteArray, pos: Int, end: Int): Int {
        if (pos + 14 > end) return end
        val stuffing = bytes[pos + 13].toInt() and 0x07
        return (pos + 14 + stuffing).coerceAtMost(end)
    }

    private fun skipGenericPes(bytes: ByteArray, pos: Int, end: Int): Int {
        val pesLen = readBeShort(bytes, pos + 4)
        return if (pesLen > 0) (pos + 6 + pesLen).coerceAtMost(end) else pos + 4
    }

    private fun appendVideoPes(bytes: ByteArray, pos: Int, end: Int, out: ByteArrayOutputStream): Int {
        val pesLen = readBeShort(bytes, pos + 4)
        val packetEnd = if (pesLen > 0) minOf(pos + 6 + pesLen, end) else end
        if (pos + 9 <= packetEnd && (bytes[pos + 6].toInt() and 0xC0) == 0x80) {
            val hdrDataLen = bytes[pos + 8].toInt() and 0xFF
            val payloadStart = pos + 9 + hdrDataLen
            if (payloadStart < packetEnd) {
                out.write(bytes, payloadStart, packetEnd - payloadStart)
            }
        }
        return packetEnd
    }

    private fun splitH264NalUnits(annexB: ByteArray): DemuxedH264Stream? {
        val nalOffsets = findAnnexBStartCodes(annexB)
        if (nalOffsets.isEmpty()) return null
        var sps: ByteArray? = null
        var pps: ByteArray? = null
        val frames = mutableListOf<H264Frame>()

        for (i in nalOffsets.indices) {
            val (codePos, codeLen) = nalOffsets[i]
            val bodyStart = codePos + codeLen
            val bodyEnd = if (i + 1 < nalOffsets.size) nalOffsets[i + 1].first else annexB.size
            if (bodyStart < bodyEnd) {
                val nalType = annexB[bodyStart].toInt() and 0x1F
                val withPrefix = START_CODE_4 + annexB.copyOfRange(bodyStart, bodyEnd)
                when (nalType) {
                    7 -> if (sps == null) sps = withPrefix
                    8 -> if (pps == null) pps = withPrefix
                    5 -> frames.add(H264Frame(withPrefix, isKeyFrame = true))
                    1 -> frames.add(H264Frame(withPrefix, isKeyFrame = false))
                }
            }
        }
        return if (sps != null && pps != null && frames.isNotEmpty()) {
            DemuxedH264Stream(sps = sps, pps = pps, frames = frames)
        } else {
            null
        }
    }

    private fun findAnnexBStartCodes(data: ByteArray): List<Pair<Int, Int>> = buildList {
        var i = 0
        while (i + 3 < data.size) {
            val len = when {
                i + 4 <= data.size && data[i] == 0.toByte() && data[i + 1] == 0.toByte() &&
                    data[i + 2] == 0.toByte() && data[i + 3] == 1.toByte() -> 4

                isStartCode3(data, i) -> 3
                else -> 0
            }
            if (len > 0) {
                add(i to len)
                i += len
            } else {
                i += 1
            }
        }
    }

    private fun isStartCode3(data: ByteArray, pos: Int): Boolean =
        data[pos] == 0.toByte() && data[pos + 1] == 0.toByte() && data[pos + 2] == 1.toByte()

    private fun readBeShort(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
}
