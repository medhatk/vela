package org.medhatk.vela.data.media

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medhatk.vela.domain.AudioTrack
import org.medhatk.vela.domain.MediaHelpers
import org.medhatk.vela.domain.MediaLibraryRepository
import org.medhatk.vela.domain.PictureItem
import org.medhatk.vela.domain.VideoItem
import java.io.File

class MediaStoreRepository(
    context: Context,
) : MediaLibraryRepository {

    private val appContext = context.applicationContext

    override suspend fun loadAudioTracks(): List<AudioTrack> = withContext(Dispatchers.IO) {
        querySafely("audio") { queryAudioTracks() }
    }

    override suspend fun loadPictures(): List<PictureItem> = withContext(Dispatchers.IO) {
        querySafely("pictures") { queryPictures() }
    }

    override suspend fun loadVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        querySafely("videos") { queryVideos() }
    }

    private fun <T> querySafely(label: String, block: () -> List<T>): List<T> = try {
        block()
    } catch (ex: SecurityException) {
        Log.w(TAG, "Media permission missing for $label", ex)
        emptyList()
    }

    private fun queryAudioTracks(): List<AudioTrack> {
        val projection = buildAudioProjection()
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val results = mutableListOf<AudioTrack>()

        appContext.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val albumId = cursor.getLong(albumIdCol)
                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val rawPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                val relPath = if (relCol >= 0) cursor.getString(relCol) else null
                val resolvedFolder = rawPath?.let { File(it).parent }?.takeIf(String::isNotBlank)
                    ?: relPath?.trimEnd('/')?.takeIf(String::isNotBlank)
                results.add(
                    AudioTrack(
                        id = id,
                        title = cursor.getString(titleCol).orEmpty().ifBlank { "Track $id" },
                        artist = cursor.getString(artistCol).orEmpty().ifBlank { MediaHelpers.UNKNOWN_ARTIST },
                        album = cursor.getString(albumCol).orEmpty().ifBlank { MediaHelpers.UNKNOWN_ALBUM },
                        albumId = albumId,
                        durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                        contentUri = contentUri.toString(),
                        albumArtUri = ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString(),
                        folderPath = resolvedFolder,
                    ),
                )
            }
        }
        return results
    }

    private fun queryPictures(): List<PictureItem> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        val results = mutableListOf<PictureItem>()

        appContext.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                results.add(
                    PictureItem(
                        id = id,
                        displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Image $id" },
                        bucketName = cursor.getString(bucketCol).orEmpty(),
                        contentUri = uri.toString(),
                        dateAddedSeconds = cursor.getLong(dateCol),
                        width = cursor.getInt(widthCol),
                        height = cursor.getInt(heightCol),
                    ),
                )
            }
        }
        return results
    }

    private fun queryVideos(): List<VideoItem> {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val results = mutableListOf<VideoItem>()

        appContext.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                results.add(
                    VideoItem(
                        id = id,
                        displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Video $id" },
                        durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                        contentUri = uri.toString(),
                        dateAddedSeconds = cursor.getLong(dateCol),
                        width = cursor.getInt(widthCol),
                        height = cursor.getInt(heightCol),
                    ),
                )
            }
        }
        return results
    }

    @Suppress("DEPRECATION")
    private fun buildAudioProjection(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.RELATIVE_PATH,
        )
    } else {
        arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
        )
    }

    private companion object {
        const val TAG = "MediaStoreRepository"
        val ALBUM_ART_BASE_URI: android.net.Uri = android.net.Uri.parse("content://media/external/audio/albumart")
    }
}
