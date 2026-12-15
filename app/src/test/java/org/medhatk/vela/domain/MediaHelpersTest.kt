package org.medhatk.vela.domain

import android.Manifest
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaHelpersTest {

    @Test
    fun groupByAlbum_groupsSortsAndAppliesFallbacks() {
        val tracks = listOf(
            sampleTrack(id = 1, title = "Zephyr", artist = "Band A", album = "Orbit", albumId = 10),
            sampleTrack(id = 2, title = "Aurora", artist = "Band A", album = "Orbit", albumId = 10),
            sampleTrack(id = 3, title = "Solo", artist = "", album = "", albumId = 20),
        )

        val albums = MediaHelpers.groupByAlbum(tracks)
        assertEquals(2, albums.size)
        assertEquals("Orbit", albums[0].name)
        assertEquals(listOf("Aurora", "Zephyr"), albums[0].tracks.map { it.title })
        assertEquals(MediaHelpers.UNKNOWN_ALBUM, albums[1].name)
        assertEquals(MediaHelpers.UNKNOWN_ARTIST, albums[1].artist)
    }

    @Test
    fun groupByFolder_groupsByNormalizedPathAndExtractsFolderName() {
        val tracks = listOf(
            sampleTrack(1, "Track B", "A", "Alb", 1, folderPath = "/storage/emulated/0/Music/OST/"),
            sampleTrack(2, "Track A", "A", "Alb", 1, folderPath = "/storage/emulated/0/Music/OST"),
            sampleTrack(3, "Track C", "B", "Alb", 2, folderPath = null),
        )
        val folders = MediaHelpers.groupByFolder(tracks)
        assertEquals(2, folders.size)
        assertEquals("Music", folders[0].name)
        assertEquals("OST", folders[1].name)
        assertEquals(listOf("Track A", "Track B"), folders[1].tracks.map { it.title })
    }

    @Test
    fun formatDuration_formatsMinutesAndHoursAndClampsNegative() {
        assertEquals("0:00", MediaHelpers.formatDuration(-500L))
        assertEquals("0:09", MediaHelpers.formatDuration(9_000L))
        assertEquals("3:45", MediaHelpers.formatDuration(225_000L))
        assertEquals("1:02:05", MediaHelpers.formatDuration(3_725_000L))
    }

    @Test
    fun normalizeResumePosition_clearsNearStartAndNearEndButPreservesMiddle() {
        assertEquals(0L, MediaHelpers.normalizeResumePosition(positionMs = 2_000L, durationMs = 60_000L))
        assertEquals(24_000L, MediaHelpers.normalizeResumePosition(positionMs = 24_000L, durationMs = 60_000L))
        assertEquals(0L, MediaHelpers.normalizeResumePosition(positionMs = 56_000L, durationMs = 60_000L))
    }

    @Test
    fun requiredPermission_mapsGranularPermissionsOnApi33AndExternalStorageBelow() {
        assertEquals(
            Manifest.permission.READ_MEDIA_AUDIO,
            MediaHelpers.requiredPermission(MediaSection.MUSIC, sdkInt = Build.VERSION_CODES.TIRAMISU),
        )
        assertEquals(
            Manifest.permission.READ_MEDIA_IMAGES,
            MediaHelpers.requiredPermission(MediaSection.PICTURES, sdkInt = Build.VERSION_CODES.TIRAMISU),
        )
        assertEquals(
            Manifest.permission.READ_MEDIA_VIDEO,
            MediaHelpers.requiredPermission(MediaSection.VIDEOS, sdkInt = Build.VERSION_CODES.TIRAMISU),
        )
        assertEquals(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            MediaHelpers.requiredPermission(MediaSection.MUSIC, sdkInt = Build.VERSION_CODES.S_V2),
        )
    }

    private fun sampleTrack(
        id: Long,
        title: String,
        artist: String,
        album: String,
        albumId: Long,
        folderPath: String? = null,
    ): AudioTrack = AudioTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = 180_000L,
        contentUri = "content://media/audio/$id",
        albumArtUri = null,
        folderPath = folderPath,
    )
}
