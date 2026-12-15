package org.medhatk.vela.emulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RomMetadataReaderTest {

    @Test
    fun parseParamSfo_readsPspTitleDiscIdVersionAndFirmware() {
        val sfo = buildSyntheticSfo(
            listOf(
                "DISC_ID" to "UCUS98653",
                "DISC_VERSION" to "1.00",
                "PSP_SYSTEM_VER" to "3.90",
                "TITLE" to "God of War: Chains of Olympus",
            ),
        )
        val map = RomMetadataReader.parseParamSfo(sfo)
        assertEquals("UCUS98653", map["DISC_ID"])
        assertEquals("1.00", map["DISC_VERSION"])
        assertEquals("3.90", map["PSP_SYSTEM_VER"])
        assertEquals("God of War: Chains of Olympus", map["TITLE"])
    }

    @Test
    fun parseN64Header_handlesBigEndianAndByteSwappedV64() {
        val z64 = ByteArray(64)
        z64[0] = 0x80.toByte()
        z64[1] = 0x37
        z64[2] = 0x12
        z64[3] = 0x40
        "SUPER MARIO 64      ".toByteArray(Charsets.US_ASCII).copyInto(z64, 0x20)
        "NSME".toByteArray(Charsets.US_ASCII).copyInto(z64, 0x3B)
        z64[0x3F] = 1

        val parsedZ64 = RomMetadataReader.parseN64Header(z64)
        assertNotNull(parsedZ64)
        assertEquals("SUPER MARIO 64", parsedZ64?.internalTitle)
        assertEquals("NSME", parsedZ64?.serialCode)
        assertEquals("USA", parsedZ64?.region)
        assertEquals("1.1", parsedZ64?.version)

        val v64 = ByteArray(64) { i -> z64[if (i % 2 == 0) i + 1 else i - 1] }
        val parsedV64 = RomMetadataReader.parseN64Header(v64)
        assertEquals("SUPER MARIO 64", parsedV64?.internalTitle)
        assertEquals("Byte-Swapped (.v64)", parsedV64?.formatLabel)
    }

    @Test
    fun parseGbaHeader_extractsTitleCodeMakerAndRegion() {
        val gba = ByteArray(192)
        "METROID4USA\u0000".toByteArray(Charsets.US_ASCII).copyInto(gba, 0xA0)
        "AMTE".toByteArray(Charsets.US_ASCII).copyInto(gba, 0xAC)
        "01".toByteArray(Charsets.US_ASCII).copyInto(gba, 0xB0)
        gba[0xB2] = 0x96.toByte()
        gba[0xBC] = 0

        val parsed = RomMetadataReader.parseGbaHeader(gba)
        assertNotNull(parsed)
        assertEquals("METROID4USA", parsed?.internalTitle)
        assertEquals("AMTE", parsed?.serialCode)
        assertEquals("USA", parsed?.region)
        assertEquals("1.0", parsed?.version)
    }

    @Test
    fun parsePs1SystemCnf_extractsDiscSerialAndRegion() {
        val cnf = """
            BOOT = cdrom:\SLUS_005.94;1
            TCB = 4
            EVENT = 10
        """.trimIndent()
        val parsed = RomMetadataReader.parsePs1SystemCnf(cnf)
        assertNotNull(parsed)
        assertEquals("SLUS-00594", parsed?.serialCode)
        assertEquals("USA (NTSC-U)", parsed?.region)
    }

    @Test
    fun parseSnesHeader_extractsTitleRegionAndVersion() {
        val raw = ByteArray(32)
        "SUPER METROID        ".toByteArray(Charsets.US_ASCII).copyInto(raw, 0)
        raw[25] = 0x01 // USA
        raw[27] = 0x00 // rev 1.0
        val buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(28, 0xABCD.toShort())
        buf.putShort(30, (0xABCD xor 0xFFFF).toShort())

        val parsed = RomMetadataReader.parseSnesHeader(raw, "SNES LoROM")
        assertNotNull(parsed)
        assertEquals("SUPER METROID", parsed?.internalTitle)
        assertEquals("USA", parsed?.region)
        assertEquals("1.0", parsed?.version)
        assertEquals("SNES LoROM", parsed?.formatLabel)
    }

    private fun buildSyntheticSfo(entries: List<Pair<String, String>>): ByteArray {
        val keysOut = ByteArrayOutputStream()
        val dataOut = ByteArrayOutputStream()
        val keyOffsets = IntArray(entries.size)
        val dataOffsets = IntArray(entries.size)
        val dataLens = IntArray(entries.size)
        entries.forEachIndexed { idx, (k, v) ->
            keyOffsets[idx] = keysOut.size()
            keysOut.write(k.toByteArray(Charsets.US_ASCII))
            keysOut.write(0)
            dataOffsets[idx] = dataOut.size()
            val vBytes = v.toByteArray(Charsets.UTF_8) + byteArrayOf(0)
            dataLens[idx] = vBytes.size
            dataOut.write(vBytes)
        }
        while (keysOut.size() % 4 != 0) keysOut.write(0)
        val keyTableStart = 20 + entries.size * 16
        val dataTableStart = keyTableStart + keysOut.size()

        val header = ByteBuffer.allocate(keyTableStart).order(ByteOrder.LITTLE_ENDIAN)
        header.put(0x00).put('P'.code.toByte()).put('S'.code.toByte()).put('F'.code.toByte())
        header.putInt(0x00000101)
        header.putInt(keyTableStart)
        header.putInt(dataTableStart)
        header.putInt(entries.size)
        entries.indices.forEach { i ->
            header.putShort(keyOffsets[i].toShort())
            header.putShort(0x0204.toShort())
            header.putInt(dataLens[i])
            header.putInt(dataLens[i])
            header.putInt(dataOffsets[i])
        }
        val out = ByteArrayOutputStream()
        out.write(header.array())
        out.write(keysOut.toByteArray())
        out.write(dataOut.toByteArray())
        return out.toByteArray()
    }
}
