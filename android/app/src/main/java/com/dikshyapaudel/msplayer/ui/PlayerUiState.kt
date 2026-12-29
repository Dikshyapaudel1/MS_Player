package com.dikshyapaudel.msplayer.ui

import com.dikshyapaudel.msplayer.data.Song
import com.dikshyapaudel.msplayer.data.SongCatalog

enum class PlayerRepeatMode {
    OFF,
    ALL,
    ONE,
}

data class PlayerUiState(
    val songs: List<Song> = SongCatalog.songs,
    val durationsMs: Map<Int, Long> = emptyMap(),
    val searchQuery: String = "",
    val currentSongIndex: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: PlayerRepeatMode = PlayerRepeatMode.ALL,
    val isNowPlayingVisible: Boolean = false,
    val isAboutDialogVisible: Boolean = false,
    val isControllerConnected: Boolean = false,
) {
    val currentSong: Song
        get() = songs.getOrElse(currentSongIndex) { songs.first() }

    val filteredSongs: List<Song>
        get() = SongCatalog.filterSongs(songs, searchQuery)

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
