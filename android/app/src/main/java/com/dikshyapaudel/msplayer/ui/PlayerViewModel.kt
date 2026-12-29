package com.dikshyapaudel.msplayer.ui

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dikshyapaudel.msplayer.data.DurationLoader
import com.dikshyapaudel.msplayer.data.SongCatalog
import com.dikshyapaudel.msplayer.playback.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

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
                val currentDuration = if (state.durationMs > 0L) {
                    state.durationMs
                } else {
                    loaded[state.currentSong.id] ?: 0L
                }
                state.copy(durationsMs = loaded, durationMs = currentDuration)
            }
        }
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _uiState.value.durationsMs[_uiState.value.currentSong.id]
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
        val index = player.currentMediaItemIndex
            .takeIf { it in SongCatalog.songs.indices } ?: 0
        val songId = SongCatalog.songs[index].id
        val duration = player.duration.takeIf { it > 0L }
            ?: _uiState.value.durationsMs[songId]
            ?: 0L
        val repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> PlayerRepeatMode.ONE
            Player.REPEAT_MODE_ALL -> PlayerRepeatMode.ALL
            else -> PlayerRepeatMode.OFF
        }
        _uiState.update {
            it.copy(
                currentSongIndex = index,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = repeatMode,
            )
        }
    }

    fun onSongClick(songId: Int) {
        val targetIndex = SongCatalog.songs.indexOfFirst { it.id == songId }
        if (targetIndex < 0) return
        val controller = mediaController ?: return
        if (controller.currentMediaItemIndex == targetIndex && controller.isPlaying) {
            controller.pause()
        } else if (controller.currentMediaItemIndex == targetIndex) {
            controller.play()
        } else {
            controller.seekToDefaultPosition(targetIndex)
            controller.prepare()
            controller.play()
        }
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
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = false
        controller.seekToDefaultPosition(0)
        controller.prepare()
        controller.play()
    }

    fun onShufflePlayClick() {
        val controller = mediaController ?: return
        val randomIndex = SongCatalog.songs.indices.random()
        controller.shuffleModeEnabled = true
        controller.seekToDefaultPosition(randomIndex)
        controller.prepare()
        controller.play()
    }

    fun onNextClick() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else {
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
        } else {
            controller.seekToDefaultPosition(SongCatalog.songs.lastIndex)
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
