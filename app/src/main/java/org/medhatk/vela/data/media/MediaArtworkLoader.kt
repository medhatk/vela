package org.medhatk.vela.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.medhatk.vela.domain.AudioTrack
import java.io.File

/**
 * Memory-bounded LRU artwork and thumbnail loader for Music cover art
 * (embedded tag art, MediaStore thumbnail, or cover.jpg/folder.jpg), Pictures, and Videos.
 */
class MediaArtworkLoader(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val cache = LruCache<String, ImageBitmap>(MAX_CACHED_BITMAPS)

    fun loadTrackArt(track: AudioTrack): ImageBitmap? {
        val key = "art:${track.albumId}:${track.id}"
        return cache.get(key) ?: decodeTrackArt(track)?.also { cache.put(key, it) }
    }

    fun loadPictureThumbnail(uriString: String): ImageBitmap? {
        val key = "thumb:$uriString"
        return cache.get(key) ?: decodeThumbnail(uriString, THUMB_SIZE_PX)?.also { cache.put(key, it) }
    }

    fun loadFullPicture(uriString: String): ImageBitmap? {
        val key = "full:$uriString"
        return cache.get(key) ?: decodeSampledImage(appContext, Uri.parse(uriString), FULL_IMAGE_MAX_PX)
            ?.asImageBitmap()
            ?.also { cache.put(key, it) }
    }

    fun loadVideoThumbnail(uriString: String): ImageBitmap? {
        val key = "vthumb:$uriString"
        return cache.get(key) ?: decodeVideoThumbnail(uriString)?.also { cache.put(key, it) }
    }

    fun clearCache() {
        cache.evictAll()
    }

    private fun decodeTrackArt(track: AudioTrack): ImageBitmap? {
        val bitmap = decodeEmbeddedAudioArt(track.contentUri)
            ?: track.albumArtUri?.let { decodeSampledImage(appContext, Uri.parse(it), ART_SIZE_PX) }
            ?: track.folderPath?.let(::decodeFolderCover)
        return bitmap?.asImageBitmap()
    }

    private fun decodeEmbeddedAudioArt(uriString: String): Bitmap? = runCatching {
        val uri = Uri.parse(uriString)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appContext.contentResolver.loadThumbnail(uri, Size(ART_SIZE_PX, ART_SIZE_PX), null)
        } else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(appContext, uri)
                retriever.embeddedPicture?.let { bytes ->
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } finally {
                retriever.release()
            }
        }
    }.getOrNull()

    private fun decodeFolderCover(folderPath: String): Bitmap? = COVER_FILENAMES
        .asSequence()
        .map { File(folderPath, it) }
        .firstOrNull { it.isFile && it.canRead() }
        ?.let { file ->
            runCatching { decodeSampledFile(file.absolutePath, ART_SIZE_PX) }.getOrNull()
        }

    private fun decodeThumbnail(uriString: String, sizePx: Int): ImageBitmap? {
        val uri = Uri.parse(uriString)
        val bitmap = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appContext.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            } else {
                decodeSampledImage(appContext, uri, sizePx)
            }
        }.getOrNull() ?: decodeSampledImage(appContext, uri, sizePx)
        return bitmap?.asImageBitmap()
    }

    private fun decodeVideoThumbnail(uriString: String): ImageBitmap? {
        val uri = Uri.parse(uriString)
        val bitmap = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appContext.contentResolver.loadThumbnail(uri, Size(THUMB_SIZE_PX, THUMB_SIZE_PX), null)
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, uri)
                    retriever.getFrameAtTime(VIDEO_FRAME_US, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    retriever.release()
                }
            }
        }.getOrNull()
        return bitmap?.asImageBitmap()
    }

    private companion object {
        const val MAX_CACHED_BITMAPS = 64
        const val ART_SIZE_PX = 320
        const val THUMB_SIZE_PX = 360
        const val FULL_IMAGE_MAX_PX = 1600
        const val VIDEO_FRAME_US = 1_000_000L
        val COVER_FILENAMES = listOf("cover.jpg", "folder.jpg", "cover.png", "folder.png")
    }
}

private fun decodeSampledImage(context: Context, uri: Uri, maxDimPx: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
    val sample = (maxDim / maxDimPx).coerceAtLeast(1)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}.getOrNull()

private fun decodeSampledFile(path: String, maxDimPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val sample = (maxOf(bounds.outWidth, bounds.outHeight) / maxDimPx).coerceAtLeast(1)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, opts)
}
