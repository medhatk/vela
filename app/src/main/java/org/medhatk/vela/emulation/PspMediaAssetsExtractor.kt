package org.medhatk.vela.emulation

import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import org.medhatk.vela.domain.EmulatedGame
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "PspMediaAssetsExtractor"
private const val MAX_PIC1_BYTES = 2 * 1024 * 1024
private const val MAX_PMF_BYTES = 4 * 1024 * 1024
private const val PSP_ICON_WIDTH = 144
private const val PSP_ICON_HEIGHT = 80
private const val PSP_FRAME_STEP_US = 33_367L

data class PspGameMedia(
    val backdropUri: String? = null,
    val previewVideoUri: String? = null,
)

/**
 * Extracts and permanently caches authentic PSP XMB media assets from `.iso`, `.cso`, and `.pbp`:
 * - `PIC1.PNG` (480x272 full-screen background wallpaper)
 * - `ICON1.PMF` (animated preview video, demuxed & muxed once to a standard hardware-playable `.mp4`)
 */
class PspMediaAssetsExtractor(private val context: Context) {

    private val backdropsDir = File(context.filesDir, "emulation/backdrops")
    private val previewsDir = File(context.filesDir, "emulation/previews")
    private val cache = ConcurrentHashMap<String, PspGameMedia>()

    fun extractMedia(game: EmulatedGame): PspGameMedia {
        cache[game.id]?.let { return it }
        val ext = EmulatorCoreRegistry.extensionOf(game.fileName)
        val result = if (ext !in SUPPORTED_CONTAINER_EXTS) {
            PspGameMedia()
        } else {
            resolveOrExtractMedia(game, ext)
        }
        cache[game.id] = result
        return result
    }

    private fun resolveOrExtractMedia(game: EmulatedGame, ext: String): PspGameMedia {
        val backdropFile = File(backdropsDir, "${game.id}.png")
        val previewFile = File(previewsDir, "${game.id}.mp4")
        val backdropNone = File(backdropsDir, "${game.id}.none")
        val previewNone = File(previewsDir, "${game.id}.none")

        val needBackdrop = !backdropFile.isFile && !backdropNone.isFile
        val needPreview = !previewFile.isFile && !previewNone.isFile
        if (needBackdrop || needPreview) {
            extractFromRom(game, ext, needBackdrop, needPreview, backdropFile, backdropNone, previewFile, previewNone)
        }
        return PspGameMedia(
            backdropUri = backdropFile.takeIf { it.isFile && it.length() > 100L }?.let { Uri.fromFile(it).toString() },
            previewVideoUri = previewFile.takeIf { it.isFile && it.length() > 200L }
                ?.let { Uri.fromFile(it).toString() },
        )
    }

    @Suppress("LongParameterList")
    private fun extractFromRom(
        game: EmulatedGame,
        ext: String,
        needBackdrop: Boolean,
        needPreview: Boolean,
        backdropFile: File,
        backdropNone: File,
        previewFile: File,
        previewNone: File,
    ) {
        runCatching {
            val uri = Uri.parse(game.contentUri)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).channel.use { ch ->
                    if (needBackdrop) {
                        val pic1 = readEmbeddedAsset(ch, ext, slot = 4, isoName = "PIC1.PNG", maxBytes = MAX_PIC1_BYTES)
                            ?.takeIf(RomCoverExtractor::isValidPng)
                        persistBackdropOrMarker(pic1, backdropFile, backdropNone)
                    }
                    if (needPreview) {
                        val pmf = readEmbeddedAsset(ch, ext, slot = 2, isoName = "ICON1.PMF", maxBytes = MAX_PMF_BYTES)
                        persistPreviewOrMarker(pmf, previewFile, previewNone)
                    }
                }
            }
        }.onFailure { Log.w(TAG, "Failed extracting PSP media from ${game.fileName}", it) }
    }

    private fun readEmbeddedAsset(
        channel: FileChannel,
        ext: String,
        slot: Int,
        isoName: String,
        maxBytes: Int,
    ): ByteArray? = when (ext) {
        "pbp" -> RomCoverExtractor.readPbpSlot(channel, slot, maxBytes)
        "iso" -> RomCoverExtractor.findIsoFileBytes(IsoSectorReader(channel), listOf("PSP_GAME", isoName), maxBytes)
        "cso" -> CisoSectorReader.create(channel)?.let {
            RomCoverExtractor.findIsoFileBytes(it, listOf("PSP_GAME", isoName), maxBytes)
        }

        else -> null
    }

    private fun persistBackdropOrMarker(pic1: ByteArray?, target: File, noneMarker: File) {
        backdropsDir.mkdirs()
        if (pic1 != null) {
            writeAtomically(target, pic1)
        } else {
            runCatching { noneMarker.createNewFile() }
        }
    }

    private fun persistPreviewOrMarker(pmfBytes: ByteArray?, target: File, noneMarker: File) {
        previewsDir.mkdirs()
        val ok = pmfBytes?.let(PmfH264Demuxer::demux)?.let { muxH264ToMp4(it, target) } == true
        if (!ok) runCatching { noneMarker.createNewFile() }
    }

    private companion object {
        val SUPPORTED_CONTAINER_EXTS = setOf("iso", "cso", "pbp")
    }
}

private fun writeAtomically(target: File, bytes: ByteArray) {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    tmp.writeBytes(bytes)
    if (!tmp.renameTo(target)) {
        target.writeBytes(bytes)
        tmp.delete()
    }
}

private fun muxH264ToMp4(stream: DemuxedH264Stream, target: File): Boolean {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    return runCatching {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, PSP_ICON_WIDTH, PSP_ICON_HEIGHT)
        format.setByteBuffer("csd-0", ByteBuffer.wrap(stream.sps))
        format.setByteBuffer("csd-1", ByteBuffer.wrap(stream.pps))

        val muxer = MediaMuxer(tmp.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val trackIdx = muxer.addTrack(format)
            muxer.start()
            val info = MediaCodec.BufferInfo()
            stream.frames.forEachIndexed { idx, frame ->
                info.offset = 0
                info.size = frame.annexBBytes.size
                info.presentationTimeUs = idx * PSP_FRAME_STEP_US
                info.flags = if (frame.isKeyFrame) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                muxer.writeSampleData(trackIdx, ByteBuffer.wrap(frame.annexBBytes), info)
            }
            muxer.stop()
        } finally {
            runCatching { muxer.release() }
        }
        tmp.isFile && tmp.length() > 200L && (tmp.renameTo(target) || (tmp.copyTo(target, overwrite = true).isFile))
    }.onFailure {
        Log.w(TAG, "Failed muxing ICON1.PMF to MP4", it)
        tmp.delete()
    }.getOrDefault(false)
}
