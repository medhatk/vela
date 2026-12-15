package org.medhatk.vela.emulation

import android.content.Context
import android.net.Uri
import android.util.Log
import org.medhatk.vela.domain.EmulatedGame
import java.io.File
import java.io.FileInputStream
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "PspMediaAssetsExtractor"
private const val MAX_PIC1_BYTES = 2 * 1024 * 1024

data class PspGameMedia(
    val backdropUri: String? = null,
)

/**
 * Extracts and permanently caches full-screen `PIC1.PNG` (480x272) game cover backdrops
 * embedded inside PSP `.iso`, `.cso`, and `.pbp` ROM containers.
 */
class PspMediaAssetsExtractor(private val context: Context) {

    private val backdropsDir = File(context.filesDir, "emulation/backdrops")
    private val cache = ConcurrentHashMap<String, PspGameMedia>()

    fun extractMedia(game: EmulatedGame): PspGameMedia {
        cache[game.id]?.let { return it }
        val ext = EmulatorCoreRegistry.extensionOf(game.fileName)
        val result = if (ext !in SUPPORTED_CONTAINER_EXTS) {
            PspGameMedia()
        } else {
            resolveOrExtractBackdrop(game, ext)
        }
        cache[game.id] = result
        return result
    }

    private fun resolveOrExtractBackdrop(game: EmulatedGame, ext: String): PspGameMedia {
        val backdropFile = File(backdropsDir, "${game.id}.png")
        val backdropNone = File(backdropsDir, "${game.id}.none")
        if (!backdropFile.isFile && !backdropNone.isFile) {
            extractBackdropFromRom(game, ext, backdropFile, backdropNone)
        }
        return PspGameMedia(
            backdropUri = backdropFile.takeIf { it.isFile && it.length() > 100L }?.let { Uri.fromFile(it).toString() },
        )
    }

    private fun extractBackdropFromRom(
        game: EmulatedGame,
        ext: String,
        backdropFile: File,
        backdropNone: File,
    ) {
        runCatching {
            val uri = Uri.parse(game.contentUri)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).channel.use { ch ->
                    val pic1 = readEmbeddedPic1(ch, ext)?.takeIf(RomCoverExtractor::isValidPng)
                    backdropsDir.mkdirs()
                    if (pic1 != null) {
                        writeAtomically(backdropFile, pic1)
                    } else {
                        runCatching { backdropNone.createNewFile() }
                    }
                }
            }
        }.onFailure { Log.w(TAG, "Failed extracting PIC1.PNG from ${game.fileName}", it) }
    }

    private fun readEmbeddedPic1(channel: FileChannel, ext: String): ByteArray? = when (ext) {
        "pbp" -> RomCoverExtractor.readPbpSlot(channel, slotIndex = 4, maxBytes = MAX_PIC1_BYTES)
        "iso" -> RomCoverExtractor.findIsoFileBytes(
            IsoSectorReader(channel),
            listOf("PSP_GAME", "PIC1.PNG"),
            MAX_PIC1_BYTES,
        )

        "cso" -> CisoSectorReader.create(channel)?.let {
            RomCoverExtractor.findIsoFileBytes(it, listOf("PSP_GAME", "PIC1.PNG"), MAX_PIC1_BYTES)
        }

        else -> null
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
