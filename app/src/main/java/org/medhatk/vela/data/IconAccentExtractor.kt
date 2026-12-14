package org.medhatk.vela.data

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import org.medhatk.vela.domain.LaunchItem

/**
 * Extracts a vivid, bounded-saturation ambient accent color from an app's icon
 * so the launcher backdrop softly shifts to match the selected card.
 */
class IconAccentExtractor(
    private val iconProvider: LauncherAppIconProvider,
) {
    private val accentCache = LruCache<String, Color>(MAX_CACHE_ENTRIES)

    fun extractAccent(item: LaunchItem): Color? {
        return accentCache.get(item.key) ?: computeFromIcon(iconProvider.loadIcon(item))?.also {
            accentCache.put(item.key, it)
        }
    }

    fun clearCache() {
        accentCache.evictAll()
    }

    private fun computeFromIcon(drawable: Drawable?): Color? {
        val bmp = drawable?.toBitmap(width = SAMPLE_SIZE, height = SAMPLE_SIZE, config = Bitmap.Config.ARGB_8888)
            ?: return null
        val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
        bmp.getPixels(pixels, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE)

        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        var weightSum = 0.0
        val hsv = FloatArray(3)

        for (px in pixels) {
            val alpha = AndroidColor.alpha(px)
            if (alpha < MIN_ALPHA) continue
            AndroidColor.colorToHSV(px, hsv)
            val weight = (alpha / 255.0) * (0.25 + hsv[1] * 1.5) * (0.3 + hsv[2] * 0.7)
            rSum += AndroidColor.red(px) * weight
            gSum += AndroidColor.green(px) * weight
            bSum += AndroidColor.blue(px) * weight
            weightSum += weight
        }

        return if (weightSum <= 0.0) {
            null
        } else {
            Color(
                red = (rSum / weightSum / 255.0).toFloat().coerceIn(0f, 1f),
                green = (gSum / weightSum / 255.0).toFloat().coerceIn(0f, 1f),
                blue = (bSum / weightSum / 255.0).toFloat().coerceIn(0f, 1f),
                alpha = 1f,
            )
        }
    }

    private companion object {
        const val SAMPLE_SIZE = 16
        const val MIN_ALPHA = 96
        const val MAX_CACHE_ENTRIES = 256
    }
}
