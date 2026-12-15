package org.medhatk.vela.emulation

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PmfH264DemuxerTest {

    @Test
    fun demux_extractsSpsPpsAndFramesFromValidPsmfStream() {
        val spsBody = byteArrayOf(0x67, 0x42, 0x00, 0x1E)
        val ppsBody = byteArrayOf(0x68, 0xCE.toByte(), 0x3C, 0x80.toByte())
        val idrBody = byteArrayOf(0x65, 0x88.toByte(), 0x84.toByte(), 0x21)
        val pFrameBody = byteArrayOf(0x41, 0x9A.toByte(), 0x22, 0x11)

        val annexB = ByteArrayOutputStream().apply {
            val sc = byteArrayOf(0, 0, 0, 1)
            write(sc); write(spsBody)
            write(sc); write(ppsBody)
            write(sc); write(idrBody)
            write(sc); write(pFrameBody)
        }.toByteArray()

        val pmf = buildSyntheticPsmf(annexB)
        val demuxed = PmfH264Demuxer.demux(pmf)

        assertNotNull(demuxed)
        assertArrayEquals(byteArrayOf(0, 0, 0, 1) + spsBody, demuxed?.sps)
        assertArrayEquals(byteArrayOf(0, 0, 0, 1) + ppsBody, demuxed?.pps)
        assertEquals(2, demuxed?.frames?.size)
        assertTrue(demuxed!!.frames[0].isKeyFrame)
        assertFalse(demuxed.frames[1].isKeyFrame)
    }

    @Test
    fun demux_returnsNullForNonPsmfBytes() {
        assertNull(PmfH264Demuxer.demux("NOT_A_PMF_FILE_AT_ALL".toByteArray()))
    }

    private fun buildSyntheticPsmf(h264Payload: ByteArray): ByteArray {
        val ps = ByteArrayOutputStream()
        // Pack header (14 bytes, 0 stuffing)
        ps.write(byteArrayOf(0, 0, 1, 0xBA.toByte(), 0x44, 0, 4, 0, 4, 1, 0, 0, 3, 0xF8.toByte()))
        // MPEG-2 PES video stream 0xE0 with 3-byte PES header (no optional PTS bytes)
        val pesLen = 3 + h264Payload.size
        ps.write(byteArrayOf(0, 0, 1, 0xE0.toByte(), ((pesLen shr 8) and 0xFF).toByte(), (pesLen and 0xFF).toByte()))
        ps.write(byteArrayOf(0x80.toByte(), 0x00, 0x00))
        ps.write(h264Payload)
        val psBytes = ps.toByteArray()

        val streamOffset = 0x20
        val out = ByteArray(streamOffset + psBytes.size)
        "PSMF0014".toByteArray(Charsets.US_ASCII).copyInto(out, 0)
        val hdr = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN)
        hdr.putInt(8, streamOffset)
        hdr.putInt(12, psBytes.size)
        psBytes.copyInto(out, streamOffset)
        return out
    }
}
