package com.dikshyapaudel.msplayer

import com.dikshyapaudel.msplayer.data.LibraryFilter
import com.dikshyapaudel.msplayer.data.Song
import com.dikshyapaudel.msplayer.data.SongCatalog
import com.dikshyapaudel.msplayer.data.SongSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SongCatalogTest {
    @Test
    fun catalogHasAllElevenUniqueSongs() {
        val songs = SongCatalog.songs
        assertEquals(11, songs.size)
        assertEquals(11, songs.map { it.id }.toSet().size)
        assertEquals(11, songs.map { it.audioAssetPath }.toSet().size)
        assertEquals(11, songs.map { it.coverAssetPath }.toSet().size)
    }

    @Test
    fun allReferencedWebAssetsExist() {
        val webDir = File("../../Music_player")
        if (!webDir.exists()) return
        for (song in SongCatalog.songs) {
            val audioPath = song.audioAssetPath ?: error("Missing audio path for ${song.id}")
            val coverPath = song.coverAssetPath ?: error("Missing cover path for ${song.id}")
            assertTrue("Missing audio: $audioPath", File(webDir, audioPath).isFile)
            assertTrue("Missing cover: $coverPath", File(webDir, coverPath).isFile)
        }
        assertTrue("Missing background.png", File(webDir, "background.png").isFile)
        assertTrue("Missing images.png", File(webDir, "images.png").isFile)
    }

    @Test
    fun filterSongsMatchesTitleAndArtistCaseInsensitively() {
        val byArtist = SongCatalog.filterSongs(SongCatalog.songs, "selena")
        assertEquals(2, byArtist.size)

        val byTitle = SongCatalog.filterSongs(SongCatalog.songs, "  TRAITOR ")
        assertEquals(1, byTitle.size)
        assertEquals("Olivia Rodrigo", byTitle.first().artist)

        val blank = SongCatalog.filterSongs(SongCatalog.songs, "   ")
        assertEquals(SongCatalog.songs.size, blank.size)

        val none = SongCatalog.filterSongs(SongCatalog.songs, "nonexistent-track")
        assertTrue(none.isEmpty())
    }

    @Test
    fun filterSongsRespectsLibraryFilterTabs() {
        val localDevice = Song(
            id = "device:1",
            title = "My Favorite Song",
            artist = "Local Artist",
            audioUri = "content://media/external/audio/media/1",
            source = SongSource.DEVICE,
            durationMs = 180_000L,
        )
        val picked = Song(
            id = "picked:content://doc/2",
            title = "Voice Memo Track",
            artist = "Local File",
            audioUri = "content://doc/2",
            source = SongSource.PICKED,
            durationMs = 95_000L,
        )
        val combined = SongCatalog.songs + localDevice + picked

        assertEquals(13, SongCatalog.filterSongs(combined, "", LibraryFilter.ALL).size)
        assertEquals(11, SongCatalog.filterSongs(combined, "", LibraryFilter.BUILT_IN).size)
        assertEquals(2, SongCatalog.filterSongs(combined, "", LibraryFilter.LOCAL).size)
        assertEquals(1, SongCatalog.filterSongs(combined, "voice", LibraryFilter.LOCAL).size)
        assertTrue(SongCatalog.filterSongs(combined, "voice", LibraryFilter.BUILT_IN).isEmpty())
    }

    @Test
    fun cleanFileTitleStripsExtensionsAndUnderscores() {
        assertEquals("Cool Song 2026", SongCatalog.cleanFileTitle("Cool_Song_2026.mp3"))
        assertEquals("Acoustic Demo", SongCatalog.cleanFileTitle("Acoustic Demo.m4a"))
        assertEquals("Unknown Track", SongCatalog.cleanFileTitle(null))
        assertEquals("Unknown Track", SongCatalog.cleanFileTitle("   "))
    }

    @Test
    fun formatDurationFormatsMinutesAndSeconds() {
        assertEquals("00:00", SongCatalog.formatDuration(-5_000L))
        assertEquals("00:00", SongCatalog.formatDuration(0L))
        assertEquals("00:09", SongCatalog.formatDuration(9_400L))
        assertEquals("03:21", SongCatalog.formatDuration(201_000L))
        assertEquals("10:05", SongCatalog.formatDuration(605_000L))
    }
}
