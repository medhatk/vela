package org.medhatk.vela.emulation

import java.io.BufferedInputStream

private const val MAX_STRING_BYTES = 8 * 1024
private const val MAX_SKIP_BYTES = 16 * 1024 * 1024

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
        val entryCount = decodeContainerLength(mapTag, isMap = true) ?: return null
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
        val parsed = when {
            tag in 0x00..0x7F -> tag
            tag in 0xE0..0xFF -> tag.toByte().toInt()
            tag == 0xCC -> readByte().takeIf { it >= 0 }
            tag == 0xCD -> readBigEndianUInt(2)
            tag == 0xCE || tag == 0xD2 -> readBigEndianUInt(4)
            tag == 0xD0 -> readByte().takeIf { it >= 0 }?.toByte()?.toInt()
            tag == 0xD1 -> readBigEndianUInt(2)?.toShort()?.toInt()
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
        val byteLen = if (fixed == null) decodeStrOrBinLength(tag, allowBin = true) else null
        val arrLen = if (fixed == null && byteLen == null) decodeContainerLength(tag, isMap = false) else null
        val mapLen = if (fixed == null && byteLen == null && arrLen == null) {
            decodeContainerLength(tag, isMap = true)
        } else {
            null
        }
        val extLen = when (tag) {
            0xC7 -> readByte().takeIf { it >= 0 }
            0xC8 -> readBigEndianUInt(2)
            0xC9 -> readBigEndianUInt(4)
            else -> null
        }
        return when {
            fixed != null -> fixed == 0 || skipBytes(fixed)
            byteLen != null -> skipBytes(byteLen)
            arrLen != null -> (0 until arrLen).all { skipValue(readByte()) }
            mapLen != null -> (0 until mapLen * 2).all { skipValue(readByte()) }
            extLen != null -> skipBytes(extLen + 1)
            else -> false
        }
    }

    private fun decodeContainerLength(tag: Int, isMap: Boolean): Int? = if (isMap) {
        when {
            tag in 0x80..0x8F -> tag and 0x0F
            tag == 0xDE -> readBigEndianUInt(2)
            tag == 0xDF -> readBigEndianUInt(4)
            else -> null
        }
    } else {
        when {
            tag in 0x90..0x9F -> tag and 0x0F
            tag == 0xDC -> readBigEndianUInt(2)
            tag == 0xDD -> readBigEndianUInt(4)
            else -> null
        }
    }

    private fun decodeStrOrBinLength(tag: Int, allowBin: Boolean): Int? = when {
        tag in 0xA0..0xBF -> tag and 0x1F
        tag == 0xD9 || (allowBin && tag == 0xC4) -> readByte().takeIf { it >= 0 }
        tag == 0xDA || (allowBin && tag == 0xC5) -> readBigEndianUInt(2)
        tag == 0xDB || (allowBin && tag == 0xC6) -> readBigEndianUInt(4)
        else -> null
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
