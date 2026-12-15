package org.medhatk.vela.emulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class LibretroRdbParserTest {

    @Test
    fun buildRdbUrl_matchesOfficialSystemDatabases() {
        assertEquals(
            "https://raw.githubusercontent.com/libretro/libretro-database/master/rdb/" +
                "Sony%20-%20PlayStation%20Portable.rdb",
            LibretroRdbParser.buildRdbUrl(EmulatedSystemId.PSP),
        )
        assertEquals(
            "https://raw.githubusercontent.com/libretro/libretro-database/master/rdb/" +
                "Nintendo%20-%20Super%20Nintendo%20Entertainment%20System.rdb",
            LibretroRdbParser.buildRdbUrl(EmulatedSystemId.SNES),
        )
    }

    @Test
    fun parseRecords_decodesMessagePackFieldsAndSkipsBinaryHashes() {
        val rdbBytes = buildSyntheticRdb(
            listOf(
                mapOf(
                    "name" to "Crash Bandicoot (USA)",
                    "developer" to "Naughty Dog",
                    "publisher" to "Sony Computer Entertainment",
                    "genre" to "Platform",
                    "franchise" to "Crash Bandicoot",
                    "releaseyear" to 1996,
                    "users" to 1,
                    "serial" to "SCUS-94900".toByteArray(Charsets.ISO_8859_1),
                    "crc" to byteArrayOf(0x12, 0x34, 0x56, 0x78),
                ),
                mapOf(
                    "name" to "God of War - Chains of Olympus (USA)",
                    "developer" to "Ready at Dawn",
                    "publisher" to "Sony Computer Entertainment",
                    "genre" to "Action",
                    "releaseyear" to 2008,
                    "users" to 1,
                    "serial" to "UCUS-98653",
                ),
            ),
        )

        val records = LibretroRdbParser.parseRecords(ByteArrayInputStream(rdbBytes))
        assertEquals(2, records.size)

        val crash = records[0]
        assertEquals("Crash Bandicoot (USA)", crash.name)
        assertEquals("Naughty Dog", crash.developer)
        assertEquals("Sony Computer Entertainment", crash.publisher)
        assertEquals("Platform", crash.genre)
        assertEquals("Crash Bandicoot", crash.franchise)
        assertEquals(1996, crash.releaseYear)
        assertEquals(1, crash.maxPlayers)
        assertEquals("SCUS-94900", crash.serial)
    }

    @Test
    fun findBestRecord_prefersSerialMatchOverMessyFilenameAndExtractsRegion() {
        val records = listOf(
            RdbGameRecord(
                name = "God of War - Chains of Olympus (USA)",
                developer = "Ready at Dawn",
                serial = "UCUS-98653",
                releaseYear = 2008,
            ),
            RdbGameRecord(
                name = "Tekken - Dark Resurrection (Europe)",
                developer = "Namco",
                serial = "ULES-00356",
                releaseYear = 2006,
            ),
        )

        val bySerial = LibretroRdbParser.findBestRecord(
            records = records,
            cleanTitle = "my_dump_01",
            fileName = "my_dump_01.iso",
            serialCode = "UCUS98653",
        )
        assertEquals("God of War - Chains of Olympus (USA)", bySerial?.name)
        assertEquals("USA", LibretroRdbParser.extractRegionFromTitle(bySerial?.name))

        val byInternalTitle = LibretroRdbParser.findBestRecord(
            records = records,
            cleanTitle = "tk_dr",
            fileName = "tk_dr.cso",
            internalTitle = "Tekken: Dark Resurrection",
        )
        assertEquals("Tekken - Dark Resurrection (Europe)", byInternalTitle?.name)
        assertEquals("Europe", LibretroRdbParser.extractRegionFromTitle(byInternalTitle?.name))
    }

    @Test
    fun parseRecords_rejectsInvalidMagicSafely() {
        val bad = "NOT_RDB_HEADER_0000".toByteArray(Charsets.US_ASCII)
        assertTrue(LibretroRdbParser.parseRecords(ByteArrayInputStream(bad)).isEmpty())
        assertNull(LibretroRdbParser.normalizeSerial("ab"))
    }
}

private fun buildSyntheticRdb(entries: List<Map<String, Any>>): ByteArray {
    val out = ByteArrayOutputStream()
    out.write("RARCHDB\u0000".toByteArray(Charsets.US_ASCII))
    out.write(ByteArray(8))
    entries.forEach { map ->
        out.write(0x80 or map.size)
        map.forEach { (k, v) ->
            writeMsgPackString(out, k)
            when (v) {
                is String -> writeMsgPackString(out, v)
                is Int -> writeMsgPackInt(out, v)
                is ByteArray -> {
                    out.write(0xC4)
                    out.write(v.size)
                    out.write(v)
                }
            }
        }
    }
    out.write(0xC0)
    return out.toByteArray()
}

private fun writeMsgPackString(out: ByteArrayOutputStream, text: String) {
    val bytes = text.toByteArray(Charsets.UTF_8)
    if (bytes.size <= 31) {
        out.write(0xA0 or bytes.size)
    } else {
        out.write(0xD9)
        out.write(bytes.size)
    }
    out.write(bytes)
}

private fun writeMsgPackInt(out: ByteArrayOutputStream, value: Int) {
    if (value in 0..127) {
        out.write(value)
    } else {
        out.write(0xCD)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }
}
