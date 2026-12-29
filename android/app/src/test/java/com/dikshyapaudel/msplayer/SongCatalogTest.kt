package com.dikshyapaudel.msplayer

import com.dikshyapaudel.msplayer.data.SongCatalog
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
            assertTrue("Missing audio: ${song.audioAssetPath}", File(webDir, song.audioAssetPath).isFile)
            assertTrue("Missing cover: ${song.coverAssetPath}", File(webDir, song.coverAssetPath).isFile)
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
    fun formatDurationFormatsMinutesAndSeconds() {
        assertEquals("00:00", SongCatalog.formatDuration(-5_000L))
        assertEquals("00:00", SongCatalog.formatDuration(0L))
        assertEquals("00:09", SongCatalog.formatDuration(9_400L))
        assertEquals("03:21", SongCatalog.formatDuration(201_000L))
        assertEquals("10:05", SongCatalog.formatDuration(605_000L))
    }
}
