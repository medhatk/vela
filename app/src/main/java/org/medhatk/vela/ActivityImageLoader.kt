package org.medhatk.vela

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.medhatk.vela.ui.media.MediaArtCallbacks
import java.io.File
import java.io.InputStream

private const val MAX_BG_DIMENSION_PX = 1280
private const val MAX_CARD_ART_DIMENSION_PX = 640
private const val CARD_ART_CACHE_ENTRIES = 32

internal object ActivityImageLoader {
    private val cardArtworkCache = LruCache<String, ImageBitmap>(CARD_ART_CACHE_ENTRIES)

    fun mediaArtCallbacks(velaApp: VelaApplication): MediaArtCallbacks = MediaArtCallbacks(
        loadTrackArt = velaApp.mediaArtworkLoader::loadTrackArt,
        loadPictureThumb = velaApp.mediaArtworkLoader::loadPictureThumbnail,
        loadFullPicture = velaApp.mediaArtworkLoader::loadFullPicture,
        loadVideoThumb = velaApp.mediaArtworkLoader::loadVideoThumbnail,
    )

    fun loadBackdrop(context: Context, uriString: String): ImageBitmap? =
        decodeSampledImage(context, uriString, MAX_BG_DIMENSION_PX)

    fun loadCardArtwork(context: Context, uriString: String): ImageBitmap? =
        cardArtworkCache.get(uriString) ?: decodeSampledImage(context, uriString, MAX_CARD_ART_DIMENSION_PX)?.also {
            cardArtworkCache.put(uriString, it)
        }

    private fun decodeSampledImage(context: Context, uriString: String, maxTargetPx: Int): ImageBitmap? = runCatching {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openImageStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        val sample = (maxDim / maxTargetPx).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        openImageStream(context, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
        }
    }.getOrNull()

    private fun openImageStream(context: Context, uri: Uri): InputStream? =
        if (uri.scheme == "file") uri.path?.let(::File)?.takeIf(File::isFile)?.inputStream()
        else context.contentResolver.openInputStream(uri)
}
