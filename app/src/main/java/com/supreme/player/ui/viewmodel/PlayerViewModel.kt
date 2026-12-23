package com.supreme.player.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.supreme.player.data.model.Track
import com.supreme.player.data.repository.MusicRepository
import com.supreme.player.service.MusicService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val tracks: List<Track> = emptyList(),
    val isScanning: Boolean = false,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val currentQueueIndex: Int = 0,
    val queueSize: Int = 0,
    val currentTrackId: Long? = null,
    val isConnected: Boolean = false,
    val playbackError: String? = null
)

/**
 * Unified ViewModel bridging local [MusicRepository] scanning and the background
 * [MusicService] via Media3 [MediaController].
 */
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    // Real playback queue ordered according to ExoPlayer's Timeline (respecting Shuffle).
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    // Maps each index in `_queue` to its exact MediaController window index.
    private var queueWindowIndices: List<Int> = emptyList()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionPollingJob: Job? = null
    private var pendingPlayback: Pair<Track, List<Track>>? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startPositionPolling()
            } else {
                stopPositionPolling()
                mediaController?.let { syncPosition(it) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaController?.let { syncWithController(it) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                _uiState.update { it.copy(playbackError = null) }
            }
            mediaController?.let { syncWithController(it) }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_POSITION_DISCONTINUITY,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED
                )
            ) {
                mediaController?.let { syncWithController(it) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    playbackError = error.localizedMessage ?: "ERROR DE REPRODUCCIÓN"
                )
            }
            stopPositionPolling()
        }
    }

    init {
        connectToService()
    }

    private fun connectToService() {
        val context = getApplication<Application>()
        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    _uiState.update { it.copy(isConnected = true, playbackError = null) }
                    syncWithController(controller)
                    if (controller.isPlaying) {
                        startPositionPolling()
                    }
                    pendingPlayback?.let { (track, queue) ->
                        pendingPlayback = null
                        playTrackInternal(controller, track, queue)
                    }
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isConnected = false,
                            playbackError = "NO SE PUDO CONECTAR AL SERVICIO DE AUDIO"
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun loadTracks(clearArtworkCache: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val scannedTracks = repository.getLocalTracks(clearArtworkCache = clearArtworkCache)
            _uiState.update { state ->
                val resolvedCurrent = state.currentTrack?.let { current ->
                    scannedTracks.firstOrNull { it.id == current.id } ?: current
                }
                state.copy(
                    tracks = scannedTracks,
                    currentTrack = resolvedCurrent,
                    isScanning = false
                )
            }
            mediaController?.let { syncWithController(it) }
        }
    }

    fun clearTracks() {
        _uiState.update { it.copy(tracks = emptyList(), isScanning = false) }
    }

    suspend fun loadAlbumArt(track: Track, sizePx: Int = 160): Bitmap? =
        repository.loadAlbumArt(track, sizePx)

    fun playTrack(track: Track, queue: List<Track> = _uiState.value.tracks) {
        val effectiveQueue = if (queue.any { it.id == track.id }) queue else listOf(track)
        val controller = mediaController
        if (controller == null) {
            pendingPlayback = track to effectiveQueue
            return
        }
        playTrackInternal(controller, track, effectiveQueue)
    }

    private fun playTrackInternal(
        controller: MediaController,
        track: Track,
        queue: List<Track>
    ) {
        val targetId = track.id.toString()
        val currentId = controller.currentMediaItem?.mediaId
        if (currentId == targetId) {
            togglePlayPause()
            return
        }

        val targetIndex = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val queueAlreadyLoaded = hasSameQueue(controller, queue)

        if (queueAlreadyLoaded) {
            controller.seekToDefaultPosition(targetIndex)
            controller.prepare()
            controller.play()
        } else {
            val mediaItems = queue.map { it.toMediaItem() }
            controller.setMediaItems(mediaItems, targetIndex, 0L)
            controller.prepare()
            controller.play()
        }

        _uiState.update {
            it.copy(
                currentTrack = track,
                durationMs = track.duration,
                positionMs = 0L,
                playbackError = null
            )
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            val firstTrack = _uiState.value.tracks.firstOrNull() ?: return
            playTrack(firstTrack, _uiState.value.tracks)
            return
        }

        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun seekToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            if (!controller.isPlaying) {
                controller.play()
            }
        }
    }

    fun seekToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
            controller.seekTo(0L)
            syncPosition(controller)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            if (!controller.isPlaying) {
                controller.play()
            }
        } else {
            controller.seekTo(0L)
            syncPosition(controller)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val maxDuration = resolveDuration(controller)
        val clamped = if (maxDuration > 0L) positionMs.coerceIn(0L, maxDuration) else 0L
        controller.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val next = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val nextMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = nextMode
        _uiState.update { it.copy(repeatMode = nextMode) }
    }

    fun clearError() {
        _uiState.update { it.copy(playbackError = null) }
    }

    /**
     * Inserts [track] right after the currently playing item without interrupting playback.
     * If nothing is loaded yet, starts playing [track].
     */
    fun addToQueueNext(track: Track) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playTrack(track, listOf(track))
            return
        }

        val currentIndex = controller.currentMediaItemIndex
        val insertIndex = if (currentIndex != C.INDEX_UNSET && currentIndex >= 0) {
            (currentIndex + 1).coerceAtMost(controller.mediaItemCount)
        } else {
            controller.mediaItemCount
        }
        controller.addMediaItem(insertIndex, track.toMediaItem())
        syncWithController(controller)
    }

    /**
     * Removes the track at [index] (position within [queue]) from the Media3 playback queue.
     * Ignores attempts to remove the currently playing item at index 0.
     */
    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        val windowIndex = queueWindowIndices.getOrNull(index) ?: return
        if (windowIndex == controller.currentMediaItemIndex) return
        if (windowIndex in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(windowIndex)
            syncWithController(controller)
        }
    }

    /**
     * Jumps playback to the track at [index] (position within [queue]).
     */
    fun playQueueItem(index: Int) {
        val controller = mediaController ?: return
        val windowIndex = queueWindowIndices.getOrNull(index) ?: return
        if (windowIndex !in 0 until controller.mediaItemCount) return
        if (windowIndex == controller.currentMediaItemIndex) {
            togglePlayPause()
        } else {
            controller.seekToDefaultPosition(windowIndex)
            controller.prepare()
            controller.play()
        }
    }

    private fun hasSameQueue(controller: MediaController, queue: List<Track>): Boolean {
        if (controller.mediaItemCount != queue.size) return false
        for (index in queue.indices) {
            if (controller.getMediaItemAt(index).mediaId != queue[index].id.toString()) {
                return false
            }
        }
        return true
    }

    private fun syncWithController(controller: MediaController) {
        val currentItem = controller.currentMediaItem
        val resolvedTrack = currentItem?.let { item ->
            val id = item.mediaId.toLongOrNull()
            _uiState.value.tracks.firstOrNull { it.id == id } ?: item.toFallbackTrack()
        }
        val duration = resolveDuration(controller).let {
            if (it > 0L) it else resolvedTrack?.duration ?: 0L
        }
        val position = controller.currentPosition.coerceAtLeast(0L).let {
            if (duration > 0L) it.coerceAtMost(duration) else it
        }

        // Build ordered queue strictly from MediaController's full Timeline (respecting Shuffle).
        val orderedTracks = mutableListOf<Track>()
        val orderedWindowIndices = mutableListOf<Int>()
        val timeline = controller.currentTimeline
        val itemCount = controller.mediaItemCount
        if (!timeline.isEmpty && itemCount > 0) {
            val shuffleEnabled = controller.shuffleModeEnabled
            val rawStartIndex = controller.currentMediaItemIndex
            val startIndex = if (rawStartIndex in 0 until itemCount) rawStartIndex else 0
            val visited = mutableSetOf<Int>()
            val libraryById = _uiState.value.tracks.associateBy { it.id }

            fun addWindow(index: Int) {
                val item = controller.getMediaItemAt(index)
                val trackId = item.mediaId.toLongOrNull()
                val track = trackId?.let { libraryById[it] } ?: item.toFallbackTrack()
                orderedTracks.add(track)
                orderedWindowIndices.add(index)
            }

            // Index 0 of `queue` is always the currently active track.
            visited.add(startIndex)
            addWindow(startIndex)

            // Walk the full cycle using REPEAT_MODE_ALL so all remaining tracks appear
            // even when Shuffle places the current track near the end of the random order.
            var cursor = timeline.getNextWindowIndex(
                startIndex,
                Player.REPEAT_MODE_ALL,
                shuffleEnabled
            )
            while (
                cursor != C.INDEX_UNSET &&
                cursor != startIndex &&
                cursor in 0 until itemCount &&
                visited.add(cursor)
            ) {
                addWindow(cursor)
                cursor = timeline.getNextWindowIndex(
                    cursor,
                    Player.REPEAT_MODE_ALL,
                    shuffleEnabled
                )
            }

            // Fallback safeguard if MediaController's timeline snapshot reports C.INDEX_UNSET early.
            if (orderedTracks.size < itemCount) {
                for (offset in 1 until itemCount) {
                    val idx = (startIndex + offset) % itemCount
                    if (visited.add(idx)) {
                        addWindow(idx)
                    }
                }
            }
        }
        queueWindowIndices = orderedWindowIndices
        _queue.value = orderedTracks

        _uiState.update {
            it.copy(
                currentTrack = resolvedTrack,
                currentTrackId = resolvedTrack?.id,
                isPlaying = controller.isPlaying,
                positionMs = position,
                durationMs = duration,
                hasNext = controller.hasNextMediaItem(),
                hasPrevious = controller.hasPreviousMediaItem() || position > PREVIOUS_RESTART_THRESHOLD_MS,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                currentQueueIndex = controller.currentMediaItemIndex.coerceAtLeast(0),
                queueSize = itemCount
            )
        }
    }

    private fun syncPosition(controller: MediaController) {
        val duration = resolveDuration(controller)
        val position = controller.currentPosition.coerceAtLeast(0L).let {
            if (duration > 0L) it.coerceAtMost(duration) else it
        }
        _uiState.update {
            it.copy(
                positionMs = position,
                durationMs = if (duration > 0L) duration else it.durationMs,
                hasPrevious = controller.hasPreviousMediaItem() || position > PREVIOUS_RESTART_THRESHOLD_MS
            )
        }
    }

    private fun resolveDuration(controller: MediaController): Long {
        val duration = controller.duration
        return if (duration != C.TIME_UNSET && duration > 0L) duration else 0L
    }

    private fun startPositionPolling() {
        if (positionPollingJob?.isActive == true) return
        positionPollingJob = viewModelScope.launch {
            while (true) {
                mediaController?.let { syncPosition(it) }
                delay(POSITION_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = null
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artUri)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toFallbackTrack(): Track {
        val meta = mediaMetadata
        return Track(
            id = mediaId.toLongOrNull() ?: 0L,
            title = meta.title?.toString().orEmpty().ifBlank { "UNKNOWN TRACK" },
            artist = meta.artist?.toString().orEmpty().ifBlank { "UNKNOWN ARTIST" },
            album = meta.albumTitle?.toString().orEmpty().ifBlank { "UNKNOWN ALBUM" },
            duration = 0L,
            uri = localConfiguration?.uri ?: Uri.EMPTY,
            artUri = meta.artworkUri
        )
    }

    override fun onCleared() {
        stopPositionPolling()
        mediaController?.removeListener(playerListener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onCleared()
    }

    companion object {
        private const val POSITION_POLL_INTERVAL_MS = 250L
        private const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
    }
}
