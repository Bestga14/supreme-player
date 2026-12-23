package com.supreme.player.data.repository

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.supreme.player.data.model.Track
import java.util.Collections
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Offline repository responsible for scanning local music files via [MediaStore]
 * and loading embedded/album artwork thumbnails without external dependencies.
 */
class MusicRepository(context: Context) {

    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver

    private val artworkCache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missingArtworkKeys = Collections.synchronizedSet(mutableSetOf<String>())

    /**
     * Queries local audio tracks marked as music with a valid duration.
     * Returns an empty list if storage permission is missing or no tracks are found.
     */
    suspend fun getLocalTracks(clearArtworkCache: Boolean = false): List<Track> =
        withContext(Dispatchers.IO) {
            if (clearArtworkCache) {
                artworkCache.evictAll()
                missingArtworkKeys.clear()
            }

            // Force MediaStore to index newly copied audio files in the public Music folder
            // (e.g. pushed via Device Explorer / adb) before executing the query.
            scanPublicMusicDirectory()

            val tracks = mutableListOf<Track>()
            val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DISPLAY_NAME
            )

            val selection =
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

            try {
                contentResolver.query(
                    collectionUri,
                    projection,
                    selection,
                    null,
                    sortOrder
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val rawTitle = cursor.getString(titleCol)
                        val displayName = cursor.getString(displayNameCol)
                        val rawArtist = cursor.getString(artistCol)
                        val rawAlbum = cursor.getString(albumCol)
                        val duration = cursor.getLong(durationCol)
                        val albumId = cursor.getLong(albumIdCol)

                        val title = rawTitle
                            ?.takeIf { it.isNotBlank() && !it.equals(UNKNOWN_TAG, ignoreCase = true) }
                            ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                            ?: FALLBACK_TITLE

                        val artist = rawArtist
                            ?.takeIf { it.isNotBlank() && !it.equals(UNKNOWN_TAG, ignoreCase = true) }
                            ?: FALLBACK_ARTIST

                        val album = rawAlbum
                            ?.takeIf { it.isNotBlank() && !it.equals(UNKNOWN_TAG, ignoreCase = true) }
                            ?: FALLBACK_ALBUM

                        val contentUri = ContentUris.withAppendedId(collectionUri, id)
                        val artUri = if (albumId > 0L) {
                            ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId)
                        } else {
                            null
                        }

                        tracks.add(
                            Track(
                                id = id,
                                title = title,
                                artist = artist,
                                album = album,
                                duration = duration,
                                uri = contentUri,
                                artUri = artUri
                            )
                        )
                    }
                }
            } catch (_: SecurityException) {
                return@withContext emptyList()
            }

            tracks
        }

    /**
     * Triggers [MediaScannerConnection.scanFile] on the public Music directory and all
     * supported audio files inside it, awaiting completion before querying [MediaStore].
     */
    @Suppress("DEPRECATION")
    private suspend fun scanPublicMusicDirectory() {
        val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        if (!musicDir.exists() || !musicDir.isDirectory) return

        val pathsToScan = buildList {
            add(musicDir.absolutePath)
            try {
                musicDir.walkTopDown()
                    .filter { file ->
                        file.isFile && file.extension.lowercase(Locale.ROOT) in AUDIO_EXTENSIONS
                    }
                    .forEach { file -> add(file.absolutePath) }
            } catch (_: SecurityException) {
                // Scoped storage may restrict listing; still attempt scanning the folder itself.
            }
        }.distinct().toTypedArray()

        if (pathsToScan.isEmpty()) return

        withTimeoutOrNull(MEDIA_SCAN_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val remaining = AtomicInteger(pathsToScan.size)
                try {
                    MediaScannerConnection.scanFile(
                        appContext,
                        pathsToScan,
                        null
                    ) { _, _ ->
                        if (remaining.decrementAndGet() == 0 && continuation.isActive) {
                            continuation.resume(Unit)
                        }
                    }
                } catch (_: Exception) {
                    if (continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
            }
        }
    }

    /**
     * Loads a downsampled square thumbnail for [track] off the main thread.
     * Results are cached in memory for smooth scrolling on 120Hz displays.
     */
    suspend fun loadAlbumArt(track: Track, sizePx: Int = DEFAULT_ART_SIZE_PX): Bitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "${track.id}:$sizePx"
            artworkCache.get(cacheKey)?.let { return@withContext it }
            if (cacheKey in missingArtworkKeys) return@withContext null

            val bitmap = decodeArtwork(track, sizePx)
            if (bitmap != null) {
                artworkCache.put(cacheKey, bitmap)
            } else {
                missingArtworkKeys.add(cacheKey)
            }
            bitmap
        }

    private fun decodeArtwork(track: Track, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                return contentResolver.loadThumbnail(track.uri, Size(sizePx, sizePx), null)
            } catch (_: Exception) {
                // Fall back to album art URI below if embedded thumbnail lookup fails.
            }
        }

        val artUri = track.artUri ?: return null
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(artUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            val sampleSize = calculateInSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                sizePx
            )

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            contentResolver.openInputStream(artUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (width > reqSize || height > reqSize) {
            val halfWidth = width / 2
            val halfHeight = height / 2
            while (halfWidth / inSampleSize >= reqSize && halfHeight / inSampleSize >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    companion object {
        private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")
        private val AUDIO_EXTENSIONS = setOf("mp3", "flac", "m4a", "wav")
        private const val MEDIA_SCAN_TIMEOUT_MS = 10_000L
        private const val UNKNOWN_TAG = "<unknown>"
        private const val FALLBACK_TITLE = "UNKNOWN TRACK"
        private const val FALLBACK_ARTIST = "UNKNOWN ARTIST"
        private const val FALLBACK_ALBUM = "UNKNOWN ALBUM"
        private const val DEFAULT_ART_SIZE_PX = 160
        private const val MAX_CACHE_BYTES = 16 * 1024 * 1024 // 16 MB thumbnail & hero artwork cache
    }
}
