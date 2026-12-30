package com.dikshyapaudel.msplayer.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dikshyapaudel.msplayer.data.AssetBitmapLoader
import com.dikshyapaudel.msplayer.data.DurationLoader
import com.dikshyapaudel.msplayer.data.LibraryFilter
import com.dikshyapaudel.msplayer.data.LocalMusicRepository
import com.dikshyapaudel.msplayer.data.Song
import com.dikshyapaudel.msplayer.data.SongCatalog
import com.dikshyapaudel.msplayer.playback.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val localRepo = LocalMusicRepository(application)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var bundledArtworkCache: Map<String, ByteArray> = emptyMap()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaController?.let(::syncFromPlayer)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }
    }

    init {
        connectController()
        loadTrackDurations()
        preloadSavedPickedSongs()
        startProgressTicker()
    }

    private fun connectController() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromPlayer(controller)
                    _uiState.update { it.copy(isControllerConnected = true) }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun loadTrackDurations() {
        viewModelScope.launch {
            val loaded = DurationLoader.loadDurations(getApplication(), SongCatalog.songs)
            _uiState.update { state ->
                val currentDur = if (state.durationMs > 0L) {
                    state.durationMs
                } else {
                    loaded[state.currentSongId] ?: 0L
                }
                state.copy(durationsMs = state.durationsMs + loaded, durationMs = currentDur)
            }
        }
    }

    private fun preloadSavedPickedSongs() {
        viewModelScope.launch {
            val saved = localRepo.loadSavedPickedSongs()
            if (saved.isNotEmpty()) {
                val durMap = saved.mapNotNull { s -> s.durationMs?.let { s.id to it } }.toMap()
                _uiState.update { state ->
                    state.copy(
                        pickedSongs = saved,
                        durationsMs = state.durationsMs + durMap,
                    )
                }
            }
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        if (granted) {
            scanDeviceMusic()
        } else {
            _uiState.update {
                it.copy(statusMessage = "Audio permission denied. You can still use Pick files.")
            }
        }
    }

    fun setHasAudioPermission(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        if (granted && _uiState.value.deviceSongs.isEmpty()) {
            scanDeviceMusic(showEmptyToast = false)
        }
    }

    fun scanDeviceMusic(showEmptyToast: Boolean = true) {
        if (_uiState.value.isScanningLocal) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLocal = true) }
            val scanned = localRepo.scanDeviceMusic()
            val durMap = scanned.mapNotNull { s -> s.durationMs?.let { s.id to it } }.toMap()
            _uiState.update { state ->
                val msg = when {
                    scanned.isNotEmpty() -> "Found ${scanned.size} local track${if (scanned.size == 1) "" else "s"}"
                    showEmptyToast -> "No local music files found on device"
                    else -> state.statusMessage
                }
                state.copy(
                    deviceSongs = scanned,
                    durationsMs = state.durationsMs + durMap,
                    isScanningLocal = false,
                    statusMessage = msg,
                )
            }
        }
    }

    fun onAddPickedFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLocal = true) }
            val added = localRepo.addPickedUris(uris)
            val durMap = added.mapNotNull { s -> s.durationMs?.let { s.id to it } }.toMap()
            _uiState.update { state ->
                val updatedPicked = (state.pickedSongs + added).distinctBy { it.id }
                val message = if (added.isNotEmpty()) {
                    "Added ${added.size} file${if (added.size == 1) "" else "s"}"
                } else {
                    "Selected file${if (uris.size == 1) " is" else "s are"} already in your list"
                }
                state.copy(
                    pickedSongs = updatedPicked,
                    durationsMs = state.durationsMs + durMap,
                    isScanningLocal = false,
                    libraryFilter = LibraryFilter.LOCAL,
                    statusMessage = message,
                )
            }
        }
    }

    fun onRemovePickedSong(songId: String) {
        localRepo.removePickedSong(songId)
        _uiState.update { state ->
            val updated = state.pickedSongs.filterNot { it.id == songId }
            val nextSongId = if (state.currentSongId == songId) {
                (state.bundledSongs + updated + state.deviceSongs).first().id
            } else {
                state.currentSongId
            }
            state.copy(
                pickedSongs = updated,
                currentSongId = nextSongId,
                statusMessage = "Removed from added list",
            )
        }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun onLibraryFilterChange(filter: LibraryFilter) {
        _uiState.update { it.copy(libraryFilter = filter) }
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val state = _uiState.value
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: state.durationsMs[state.currentSongId]
                        ?: state.currentSong.durationMs
                        ?: 0L
                    _uiState.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = dur,
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        val mediaId = player.currentMediaItem?.mediaId
        val state = _uiState.value
        val resolvedId = if (mediaId != null && state.allSongs.any { it.id == mediaId }) {
            mediaId
        } else {
            state.currentSongId
        }
        val resolvedSong = state.allSongs.firstOrNull { it.id == resolvedId }
        val duration = player.duration.takeIf { it > 0L }
            ?: state.durationsMs[resolvedId]
            ?: resolvedSong?.durationMs
            ?: 0L
        val repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> PlayerRepeatMode.ONE
            Player.REPEAT_MODE_ALL -> PlayerRepeatMode.ALL
            else -> PlayerRepeatMode.OFF
        }
        _uiState.update {
            it.copy(
                currentSongId = resolvedId,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = repeatMode,
            )
        }
    }

    private suspend fun buildMediaItems(queue: List<Song>): List<MediaItem> = withContext(Dispatchers.IO) {
        val context = getApplication<Application>()
        queue.map { song ->
            val metadataBuilder = MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setDisplayTitle(song.title)
                .setAlbumTitle("P&D mp3 player")

            if (song.coverAssetPath != null) {
                val bytes = bundledArtworkCache[song.id] ?: AssetBitmapLoader.loadArtworkBytesSync(
                    context = context,
                    assetPath = song.coverAssetPath,
                    maxSizePx = 256,
                )?.also { loaded ->
                    bundledArtworkCache = bundledArtworkCache + (song.id to loaded)
                }
                if (bytes != null) {
                    metadataBuilder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                }
            } else if (song.artworkUri != null) {
                metadataBuilder.setArtworkUri(Uri.parse(song.artworkUri))
            }

            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(song.audioUri)
                .setMediaMetadata(metadataBuilder.build())
                .build()
        }
    }

    private fun playFromQueue(queue: List<Song>, targetSongId: String, shuffle: Boolean? = null) {
        val controller = mediaController ?: return
        val targetIndex = queue.indexOfFirst { it.id == targetSongId }
        if (targetIndex < 0 || queue.isEmpty()) return

        viewModelScope.launch {
            val currentIds = List(controller.mediaItemCount) { idx ->
                controller.getMediaItemAt(idx).mediaId
            }
            val desiredIds = queue.map { it.id }

            if (currentIds != desiredIds) {
                val items = buildMediaItems(queue)
                controller.setMediaItems(items, targetIndex, 0L)
                controller.prepare()
            } else if (controller.currentMediaItemIndex != targetIndex) {
                controller.seekToDefaultPosition(targetIndex)
                controller.prepare()
            }

            if (shuffle != null) {
                controller.shuffleModeEnabled = shuffle
            }
            controller.play()
        }
    }

    fun onSongClick(songId: String) {
        val controller = mediaController ?: return
        val state = _uiState.value
        val activeSongId = controller.currentMediaItem?.mediaId
        if (activeSongId == songId && controller.isPlaying) {
            controller.pause()
            return
        }
        if (activeSongId == songId) {
            controller.play()
            return
        }
        val queue = state.filteredSongs.ifEmpty { state.allSongs }
        val finalQueue = if (queue.any { it.id == songId }) queue else state.allSongs
        playFromQueue(finalQueue, songId)
    }

    fun onPlayPauseClick() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE ||
                controller.playbackState == Player.STATE_ENDED
            ) {
                controller.prepare()
                if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekToDefaultPosition(0)
                }
            }
            controller.play()
        }
    }

    fun onPlayAllClick() {
        val queue = _uiState.value.filteredSongs.ifEmpty { _uiState.value.allSongs }
        if (queue.isEmpty()) return
        playFromQueue(queue, queue.first().id, shuffle = false)
    }

    fun onShufflePlayClick() {
        val queue = _uiState.value.filteredSongs.ifEmpty { _uiState.value.allSongs }
        if (queue.isEmpty()) return
        playFromQueue(queue, queue.random().id, shuffle = true)
    }

    fun onNextClick() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
        controller.play()
    }

    fun onPreviousClick() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(controller.mediaItemCount - 1)
        }
        controller.play()
    }

    fun onSeekToFraction(fraction: Float) {
        val controller = mediaController ?: return
        val duration = _uiState.value.durationMs
        if (duration <= 0L) return
        val targetMs = (fraction.coerceIn(0f, 1f) * duration).toLong()
        controller.seekTo(targetMs)
        _uiState.update { it.copy(positionMs = targetMs) }
    }

    fun onToggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun onCycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
            else -> Player.REPEAT_MODE_ALL
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setNowPlayingVisible(visible: Boolean) {
        _uiState.update { it.copy(isNowPlayingVisible = visible) }
    }

    fun setAboutDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(isAboutDialogVisible = visible) }
    }

    override fun onCleared() {
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        controllerFuture = null
        super.onCleared()
    }
}
