package org.medhatk.vela.emulation

import java.io.BufferedInputStream

private const val MAX_STRING_BYTES = 8 * 1024
private const val MAX_SKIP_BYTES = 16 * 1024 * 1024
private val STR_LEN_WIDTHS = mapOf(0xD9 to 1, 0xDA to 2, 0xDB to 4)
private val BIN_LEN_WIDTHS = mapOf(0xC4 to 1, 0xC5 to 2, 0xC6 to 4)
private val EXT_LEN_WIDTHS = mapOf(0xC7 to 1, 0xC8 to 2, 0xC9 to 4)
private val UINT_WIDTHS = mapOf(0xCC to 1, 0xCD to 2, 0xCE to 4, 0xD2 to 4)
private val MAP_LEN_WIDTHS = mapOf(0xDE to 2, 0xDF to 4)
private val ARR_LEN_WIDTHS = mapOf(0xDC to 2, 0xDD to 4)

/**
 * Low-allocation MessagePack stream reader tailored to Libretro `.rdb` (`RARCHDB`) record maps.
 */
internal class RdbMsgPackReader(private val input: BufferedInputStream) {

    var position: Long = 0L
        private set

    fun readByte(): Int {
        val b = input.read()
        if (b >= 0) position += 1L
        return b
    }

    fun readExact(count: Int): ByteArray? {
        if (count < 0 || count > MAX_SKIP_BYTES) return null
        val buf = ByteArray(count)
        var offset = 0
        var ok = true
        while (offset < count && ok) {
            val n = input.read(buf, offset, count - offset)
            if (n <= 0) {
                ok = false
            } else {
                offset += n
                position += n.toLong()
            }
        }
        return if (ok) buf else null
    }

    fun readRecordMap(mapTag: Int): RdbGameRecord? {
        val entryCount = decodeContainerItems(mapTag, mapsOnly = true) ?: return null
        val fields = HashMap<String, Any>(8)
        var ok = true
        var i = 0
        while (i < entryCount && ok) {
            val key = readTextValue(allowBin = false)
            ok = key != null && readFieldInto(key, fields)
            i += 1
        }
        val name = (fields["name"] as? String)?.takeIf(String::isNotBlank)
        return if (ok && name != null) {
            RdbGameRecord(
                name = name,
                developer = fields["developer"] as? String,
                publisher = fields["publisher"] as? String,
                genre = fields["genre"] as? String,
                franchise = fields["franchise"] as? String,
                releaseYear = fields["releaseyear"] as? Int,
                maxPlayers = fields["users"] as? Int,
                serial = fields["serial"] as? String,
            )
        } else {
            null
        }
    }

    private fun readFieldInto(key: String, fields: MutableMap<String, Any>): Boolean = when (key) {
        "name", "developer", "publisher", "genre", "franchise" -> {
            val text = readTextValue(allowBin = false)
            if (!text.isNullOrEmpty()) fields[key] = text
            text != null
        }

        "serial" -> {
            val text = readTextValue(allowBin = true)
            if (!text.isNullOrEmpty()) fields[key] = text
            text != null
        }

        "releaseyear", "users" -> readPositiveIntField { fields[key] = it }
        else -> skipValue(readByte())
    }

    private fun readTextValue(allowBin: Boolean): String? {
        val tag = readByte()
        if (tag < 0) return null
        val len = decodeStrOrBinLength(tag, allowBin)
        return if (len != null) {
            val readLen = len.coerceAtMost(MAX_STRING_BYTES)
            val bytes = readExact(readLen)
            val skipped = bytes != null && (len <= MAX_STRING_BYTES || skipBytes(len - MAX_STRING_BYTES))
            if (bytes != null && skipped) {
                val charset = if (allowBin) Charsets.ISO_8859_1 else Charsets.UTF_8
                String(bytes, charset).trim('\u0000', ' ')
            } else {
                null
            }
        } else {
            if (skipValue(tag)) "" else null
        }
    }

    private fun readPositiveIntField(onValue: (Int) -> Unit): Boolean {
        val tag = readByte()
        if (tag < 0) return false
        val width = UINT_WIDTHS[tag]
        val parsed = when {
            tag in 0x00..0x7F -> tag
            width != null -> readBigEndianUInt(width)
            else -> null
        }
        return if (parsed != null) {
            if (parsed > 0) onValue(parsed)
            true
        } else {
            skipValue(tag)
        }
    }

    private fun skipValue(tag: Int): Boolean {
        if (tag < 0) return false
        val fixed = fixedRdbSkipBytes(tag)
        val byteLen = if (fixed == null) decodeStrOrBinLength(tag, allowBin = true, allowExt = true) else null
        val nestedCount = if (fixed == null && byteLen == null) decodeContainerItems(tag, mapsOnly = false) else null
        return when {
            fixed != null -> fixed == 0 || skipBytes(fixed)
            byteLen != null -> skipBytes(byteLen)
            nestedCount != null -> (0 until nestedCount).all { skipValue(readByte()) }
            else -> false
        }
    }

    private fun decodeContainerItems(tag: Int, mapsOnly: Boolean): Int? {
        val mapCount = when {
            tag in 0x80..0x8F -> tag and 0x0F
            tag in MAP_LEN_WIDTHS -> readBigEndianUInt(MAP_LEN_WIDTHS.getValue(tag))
            else -> null
        }
        if (mapsOnly) return mapCount
        return mapCount?.times(2) ?: when {
            tag in 0x90..0x9F -> tag and 0x0F
            tag in ARR_LEN_WIDTHS -> readBigEndianUInt(ARR_LEN_WIDTHS.getValue(tag))
            else -> null
        }
    }

    private fun decodeStrOrBinLength(tag: Int, allowBin: Boolean, allowExt: Boolean = false): Int? {
        val width = STR_LEN_WIDTHS[tag] ?: if (allowBin) BIN_LEN_WIDTHS[tag] else null
        val extWidth = if (allowExt) EXT_LEN_WIDTHS[tag] else null
        return when {
            tag in 0xA0..0xBF -> tag and 0x1F
            width != null -> readBigEndianUInt(width)
            extWidth != null -> readBigEndianUInt(extWidth)?.plus(1)
            else -> null
        }
    }

    private fun readBigEndianUInt(byteCount: Int): Int? {
        val bytes = readExact(byteCount) ?: return null
        var value = 0
        for (b in bytes) {
            value = (value shl 8) or (b.toInt() and 0xFF)
        }
        return value
    }

    private fun skipBytes(count: Int): Boolean {
        if (count < 0 || count > MAX_SKIP_BYTES) return false
        var remaining = count
        var ok = true
        while (remaining > 0 && ok) {
            val skipped = input.skip(remaining.toLong())
            if (skipped > 0L) {
                remaining -= skipped.toInt()
                position += skipped
            } else if (input.read() < 0) {
                ok = false
            } else {
                remaining -= 1
                position += 1L
            }
        }
        return ok
    }
}
