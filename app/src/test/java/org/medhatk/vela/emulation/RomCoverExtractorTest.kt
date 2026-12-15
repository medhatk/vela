package org.medhatk.vela.emulation

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Deflater

class RomCoverExtractorTest {

    private val fakePic1Png = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x01, 0x02, 0x03, 0x04,
    )
    private val fakeIcon0Png = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x09, 0x08, 0x07, 0x06,
    )

    @Test
    fun extractFromPbp_prefersPic1AndFallsBackToIcon0() {
        val withBoth = buildSyntheticPbp(icon0 = fakeIcon0Png, pic1 = fakePic1Png)
        withTempChannel(withBoth) { ch ->
            assertArrayEquals(fakePic1Png, RomCoverExtractor.extractFromPbp(ch))
        }

        val iconOnly = buildSyntheticPbp(icon0 = fakeIcon0Png, pic1 = ByteArray(0))
        withTempChannel(iconOnly) { ch ->
            assertArrayEquals(fakeIcon0Png, RomCoverExtractor.extractFromPbp(ch))
        }

        val emptyPbp = buildSyntheticPbp(icon0 = ByteArray(0), pic1 = ByteArray(0))
        withTempChannel(emptyPbp) { ch ->
            assertNull(RomCoverExtractor.extractFromPbp(ch))
        }
    }

    @Test
    fun extractFromIsoAndCso_extractsEmbeddedPspGameArtwork() {
        val isoBytes = buildSyntheticPspIso(pic1 = fakePic1Png)
        withTempChannel(isoBytes) { ch ->
            assertArrayEquals(fakePic1Png, RomCoverExtractor.extractFromSectorReader(IsoSectorReader(ch)))
        }

        val csoBytes = compressIsoToCso(isoBytes)
        withTempChannel(csoBytes) { ch ->
            val reader = requireNotNull(CisoSectorReader.create(ch))
            assertArrayEquals(fakePic1Png, RomCoverExtractor.extractFromSectorReader(reader))
        }
    }

    @Test
    fun resolveLocalCoverUri_matchesExactStemCleanTitleAndDedicatedSubfolderCover() {
        val entries = listOf(
            SafRomEntry("Super Mario 64 (USA).z64", "content://r/m64", parentDocId = "root"),
            SafRomEntry("Super Mario 64 (USA).png", "content://r/m64_png", parentDocId = "root"),
            SafRomEntry("Metroid Fusion (USA).gba", "content://r/mf", parentDocId = "root"),
            SafRomEntry("Metroid Fusion.jpg", "content://r/covers/mf_jpg", parentDocId = "covers"),
            SafRomEntry("Tekken 3 (USA).cue", "content://r/t3/cue", parentDocId = "dir_t3"),
            SafRomEntry("cover.webp", "content://r/t3/cover", parentDocId = "dir_t3"),
            SafRomEntry("No Cover Game.gba", "content://r/nocover", parentDocId = "root"),
        )
        assertEquals(
            "content://r/m64_png",
            RomLibraryScanner.resolveLocalCoverUri(entries[0], "Super Mario 64", "root", entries),
        )
        assertEquals(
            "content://r/covers/mf_jpg",
            RomLibraryScanner.resolveLocalCoverUri(entries[2], "Metroid Fusion", "root", entries),
        )
        assertEquals(
            "content://r/t3/cover",
            RomLibraryScanner.resolveLocalCoverUri(entries[4], "Tekken 3", "root", entries),
        )
        assertNull(
            RomLibraryScanner.resolveLocalCoverUri(entries[6], "No Cover Game", "root", entries),
        )
    }

    private fun withTempChannel(bytes: ByteArray, block: (java.nio.channels.FileChannel) -> Unit) {
        val tmp = File.createTempFile("vela_cover_test", ".bin")
        try {
            tmp.writeBytes(bytes)
            RandomAccessFile(tmp, "r").use { raf -> block(raf.channel) }
        } finally {
            tmp.delete()
        }
    }

    private fun buildSyntheticPbp(icon0: ByteArray, pic1: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        val header = ByteBuffer.allocate(40).order(ByteOrder.LITTLE_ENDIAN)
        header.put(0x00).put('P'.code.toByte()).put('B'.code.toByte()).put('P'.code.toByte())
        header.putInt(0x00010000)
        val iconStart = 40
        val pic1Start = iconStart + icon0.size
        val endOffset = pic1Start + pic1.size
        val offsets = intArrayOf(40, iconStart, pic1Start, pic1Start, pic1Start, endOffset, endOffset, endOffset)
        offsets.forEach { header.putInt(it) }
        out.write(header.array())
        out.write(icon0)
        out.write(pic1)
        return out.toByteArray()
    }

    private fun buildSyntheticPspIso(pic1: ByteArray): ByteArray {
        val sectorSize = 2048
        val totalSectors = 22
        val iso = ByteArray(totalSectors * sectorSize)
        val pvdOff = 16 * sectorSize
        iso[pvdOff] = 1
        "CD001".toByteArray(Charsets.US_ASCII).copyInto(iso, pvdOff + 1)
        // Root directory record at PVD + 156 -> sector 18, size 2048
        writeLeInt(iso, pvdOff + 156 + 2, 18)
        writeLeInt(iso, pvdOff + 156 + 10, sectorSize)
        // Sector 18: root directory containing PSP_GAME -> sector 19
        writeIsoRecord(iso, 18 * sectorSize, "PSP_GAME", extent = 19, size = sectorSize)
        // Sector 19: PSP_GAME directory containing PIC1.PNG;1 -> sector 20
        writeIsoRecord(iso, 19 * sectorSize, "PIC1.PNG;1", extent = 20, size = pic1.size)
        // Sector 20: PIC1.PNG bytes
        pic1.copyInto(iso, 20 * sectorSize)
        return iso
    }

    private fun writeIsoRecord(iso: ByteArray, offset: Int, name: String, extent: Int, size: Int) {
        val nameBytes = name.toByteArray(Charsets.ISO_8859_1)
        val recLen = 33 + nameBytes.size + if ((33 + nameBytes.size) % 2 == 1) 1 else 0
        iso[offset] = recLen.toByte()
        writeLeInt(iso, offset + 2, extent)
        writeLeInt(iso, offset + 10, size)
        iso[offset + 32] = nameBytes.size.toByte()
        nameBytes.copyInto(iso, offset + 33)
    }

    private fun compressIsoToCso(iso: ByteArray): ByteArray {
        val blockSize = 2048
        val totalBlocks = iso.size / blockSize
        val indexTableSize = (totalBlocks + 1) * 4
        val dataStart = 24 + indexTableSize
        val compressedBlocks = ArrayList<ByteArray>(totalBlocks)
        val offsets = IntArray(totalBlocks + 1)
        var cursor = dataStart
        for (i in 0 until totalBlocks) {
            offsets[i] = cursor
            val block = iso.copyOfRange(i * blockSize, (i + 1) * blockSize)
            val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
            deflater.setInput(block)
            deflater.finish()
            val buf = ByteArray(blockSize * 2)
            val len = deflater.deflate(buf)
            deflater.end()
            val chunk = buf.copyOf(len)
            compressedBlocks.add(chunk)
            cursor += chunk.size
        }
        offsets[totalBlocks] = cursor

        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        header.put("CISO".toByteArray(Charsets.US_ASCII))
        header.putInt(24)
        header.putLong(iso.size.toLong())
        header.putInt(blockSize)
        header.put(1.toByte()).put(0.toByte()).putShort(0)

        val idxBuf = ByteBuffer.allocate(indexTableSize).order(ByteOrder.LITTLE_ENDIAN)
        offsets.forEach { idxBuf.putInt(it) }

        val out = ByteArrayOutputStream()
        out.write(header.array())
        out.write(idxBuf.array())
        compressedBlocks.forEach { out.write(it) }
        return out.toByteArray()
    }

    private fun writeLeInt(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
