package com.dikshyapaudel.msplayer.ui

import com.dikshyapaudel.msplayer.data.LibraryFilter
import com.dikshyapaudel.msplayer.data.Song
import com.dikshyapaudel.msplayer.data.SongCatalog

enum class PlayerRepeatMode {
    OFF,
    ALL,
    ONE,
}

data class PlayerUiState(
    val bundledSongs: List<Song> = SongCatalog.songs,
    val pickedSongs: List<Song> = emptyList(),
    val deviceSongs: List<Song> = emptyList(),
    val durationsMs: Map<String, Long> = emptyMap(),
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val currentSongId: String = SongCatalog.songs.first().id,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: PlayerRepeatMode = PlayerRepeatMode.ALL,
    val isNowPlayingVisible: Boolean = false,
    val isAboutDialogVisible: Boolean = false,
    val isControllerConnected: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val isScanningLocal: Boolean = false,
    val statusMessage: String? = null,
) {
    val localSongs: List<Song>
        get() = pickedSongs + deviceSongs

    val allSongs: List<Song>
        get() = bundledSongs + localSongs

    val filteredSongs: List<Song>
        get() = SongCatalog.filterSongs(allSongs, searchQuery, libraryFilter)

    val currentSong: Song
        get() = allSongs.firstOrNull { it.id == currentSongId } ?: bundledSongs.first()

    val currentQueueIndex: Int
        get() = allSongs.indexOfFirst { it.id == currentSongId }.takeIf { it >= 0 } ?: 0

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
