package org.medhatk.vela.domain

import android.Manifest
import android.os.Build

/**
 * Pure domain helpers for Media Hub album grouping, duration formatting,
 * video resume calculation, and Android version-aware permission mapping.
 */
object MediaHelpers {

    private const val RESUME_MIN_MS = 3_000L
    private const val RESUME_END_MARGIN_MS = 5_000L

    fun groupByAlbum(tracks: List<AudioTrack>): List<AudioAlbum> {
        if (tracks.isEmpty()) return emptyList()
        return tracks
            .groupBy { it.albumId }
            .map { (albumId, albumTracks) ->
                val sortedTracks = albumTracks.sortedBy { it.title.lowercase() }
                val first = sortedTracks.first()
                AudioAlbum(
                    albumId = albumId,
                    name = first.album.ifBlank { UNKNOWN_ALBUM },
                    artist = first.artist.ifBlank { UNKNOWN_ARTIST },
                    trackCount = sortedTracks.size,
                    artUri = sortedTracks.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = sortedTracks,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun groupByFolder(tracks: List<AudioTrack>): List<AudioFolder> {
        if (tracks.isEmpty()) return emptyList()
        return tracks
            .groupBy { track -> track.folderPath?.trimEnd('/')?.takeIf(String::isNotBlank) ?: UNKNOWN_FOLDER }
            .map { (folderKey, folderTracks) ->
                val sortedTracks = folderTracks.sortedBy { it.title.lowercase() }
                val folderName = folderKey.substringAfterLast('/').ifBlank { folderKey }
                AudioFolder(
                    folderKey = folderKey,
                    name = folderName,
                    pathDisplay = folderKey,
                    trackCount = sortedTracks.size,
                    tracks = sortedTracks,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) / 1_000L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    /**
     * Returns a sanitized resume position, clearing near-start (< 3s) or near-end (last 5s)
     * positions so finished videos start fresh next time.
     */
    fun normalizeResumePosition(positionMs: Long, durationMs: Long): Long {
        val clamped = positionMs.coerceAtLeast(0L)
        val nearStart = clamped < RESUME_MIN_MS
        val nearEnd = durationMs > RESUME_END_MARGIN_MS && clamped >= durationMs - RESUME_END_MARGIN_MS
        return if (nearStart || nearEnd) 0L else clamped
    }

    fun requiredPermission(section: MediaSection, sdkInt: Int = Build.VERSION.SDK_INT): String =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            when (section) {
                MediaSection.MUSIC -> Manifest.permission.READ_MEDIA_AUDIO
                MediaSection.PICTURES -> Manifest.permission.READ_MEDIA_IMAGES
                MediaSection.VIDEOS -> Manifest.permission.READ_MEDIA_VIDEO
            }
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    const val UNKNOWN_ALBUM = "Unknown album"
    const val UNKNOWN_ARTIST = "Unknown artist"
    const val UNKNOWN_FOLDER = "Music"
    const val SEEK_STEP_MS = 10_000L
}
