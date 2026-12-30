package com.dikshyapaudel.msplayer.data

import java.util.Locale

enum class SongSource {
    BUNDLED,
    DEVICE,
    PICKED,
}

enum class LibraryFilter {
    ALL,
    BUILT_IN,
    LOCAL,
}

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val audioUri: String,
    val source: SongSource,
    val coverAssetPath: String? = null,
    val artworkUri: String? = null,
    val audioAssetPath: String? = null,
    val durationMs: Long? = null,
    val fallbackDurationText: String = "00:00",
) {
    val isLocal: Boolean
        get() = source != SongSource.BUNDLED

    val displayName: String
        get() = "$title - $artist"
}

object SongCatalog {
    val songs: List<Song> = listOf(
        bundled(0, "Used to Be Young", "Miley Cyrus", "songs/1.mp3", "covers/mileyCyrus.jpeg", "03:21"),
        bundled(1, "Single Soon", "Selena Gomez", "songs/2.mp3", "covers/image-2.jpeg", "02:53"),
        bundled(2, "Mantramugdha", "Satish Ghalan", "songs/3.mp3", "covers/mantamugdha.jpg", "04:20"),
        bundled(3, "With You", "AP Dhillon", "songs/4.mp3", "covers/image-4.jpg", "04:03"),
        bundled(4, "My Dilemma", "Selena Gomez", "songs/5.mp3", "covers/image-5.png", "04:20"),
        bundled(5, "August", "Taylor Swift", "songs/6.mp3", "covers/image-6.jpg", "03:20"),
        bundled(6, "Traitor", "Olivia Rodrigo", "songs/7.mp3", "covers/image-7.jpg", "03:57"),
        bundled(7, "Nonsense", "Sabrina Carpenter", "songs/8.mp3", "covers/image-8.jpg", "03:30"),
        bundled(8, "Yaad", "Sahil Zamir Ali", "songs/9.m4a", "covers/image-9.jpeg", "04:08"),
        bundled(9, "Sahiba", "Aditya Rikhari", "songs/10.mp3", "covers/image-10.jpg", "04:08"),
        bundled(10, "Saiyaara", "Mohit Suri", "songs/11.mp3", "covers/image-11.jpeg", "04:08"),
    )

    private fun bundled(
        index: Int,
        title: String,
        artist: String,
        audioAssetPath: String,
        coverAssetPath: String,
        fallbackDurationText: String,
    ): Song = Song(
        id = "bundled:$index",
        title = title,
        artist = artist,
        audioUri = "asset:///$audioAssetPath",
        source = SongSource.BUNDLED,
        coverAssetPath = coverAssetPath,
        audioAssetPath = audioAssetPath,
        fallbackDurationText = fallbackDurationText,
    )

    fun filterSongs(
        source: List<Song>,
        query: String,
        filter: LibraryFilter = LibraryFilter.ALL,
    ): List<Song> {
        val byTab = when (filter) {
            LibraryFilter.ALL -> source
            LibraryFilter.BUILT_IN -> source.filter { !it.isLocal }
            LibraryFilter.LOCAL -> source.filter { it.isLocal }
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return byTab
        return byTab.filter { song ->
            song.title.contains(trimmed, ignoreCase = true) ||
                song.artist.contains(trimmed, ignoreCase = true)
        }
    }

    fun cleanFileTitle(fileName: String?): String {
        if (fileName.isNullOrBlank()) return "Unknown Track"
        return fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .trim()
            .ifEmpty { "Unknown Track" }
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = durationMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
