package com.dikshyapaudel.msplayer.data

import java.util.Locale

data class Song(
    val id: Int,
    val title: String,
    val artist: String,
    val audioAssetPath: String,
    val coverAssetPath: String,
    val fallbackDurationText: String,
) {
    val assetUri: String
        get() = "asset:///$audioAssetPath"

    val displayName: String
        get() = "$title - $artist"
}

object SongCatalog {
    val songs: List<Song> = listOf(
        Song(
            id = 0,
            title = "Used to Be Young",
            artist = "Miley Cyrus",
            audioAssetPath = "songs/1.mp3",
            coverAssetPath = "covers/mileyCyrus.jpeg",
            fallbackDurationText = "03:21",
        ),
        Song(
            id = 1,
            title = "Single Soon",
            artist = "Selena Gomez",
            audioAssetPath = "songs/2.mp3",
            coverAssetPath = "covers/image-2.jpeg",
            fallbackDurationText = "02:53",
        ),
        Song(
            id = 2,
            title = "Mantramugdha",
            artist = "Satish Ghalan",
            audioAssetPath = "songs/3.mp3",
            coverAssetPath = "covers/mantamugdha.jpg",
            fallbackDurationText = "04:20",
        ),
        Song(
            id = 3,
            title = "With You",
            artist = "AP Dhillon",
            audioAssetPath = "songs/4.mp3",
            coverAssetPath = "covers/image-4.jpg",
            fallbackDurationText = "04:03",
        ),
        Song(
            id = 4,
            title = "My Dilemma",
            artist = "Selena Gomez",
            audioAssetPath = "songs/5.mp3",
            coverAssetPath = "covers/image-5.png",
            fallbackDurationText = "04:20",
        ),
        Song(
            id = 5,
            title = "August",
            artist = "Taylor Swift",
            audioAssetPath = "songs/6.mp3",
            coverAssetPath = "covers/image-6.jpg",
            fallbackDurationText = "03:20",
        ),
        Song(
            id = 6,
            title = "Traitor",
            artist = "Olivia Rodrigo",
            audioAssetPath = "songs/7.mp3",
            coverAssetPath = "covers/image-7.jpg",
            fallbackDurationText = "03:57",
        ),
        Song(
            id = 7,
            title = "Nonsense",
            artist = "Sabrina Carpenter",
            audioAssetPath = "songs/8.mp3",
            coverAssetPath = "covers/image-8.jpg",
            fallbackDurationText = "03:30",
        ),
        Song(
            id = 8,
            title = "Yaad",
            artist = "Sahil Zamir Ali",
            audioAssetPath = "songs/9.m4a",
            coverAssetPath = "covers/image-9.jpeg",
            fallbackDurationText = "04:08",
        ),
        Song(
            id = 9,
            title = "Sahiba",
            artist = "Aditya Rikhari",
            audioAssetPath = "songs/10.mp3",
            coverAssetPath = "covers/image-10.jpg",
            fallbackDurationText = "04:08",
        ),
        Song(
            id = 10,
            title = "Saiyaara",
            artist = "Mohit Suri",
            audioAssetPath = "songs/11.mp3",
            coverAssetPath = "covers/image-11.jpeg",
            fallbackDurationText = "04:08",
        ),
    )

    fun filterSongs(source: List<Song>, query: String): List<Song> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return source
        return source.filter { song ->
            song.title.contains(trimmed, ignoreCase = true) ||
                song.artist.contains(trimmed, ignoreCase = true)
        }
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = durationMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
