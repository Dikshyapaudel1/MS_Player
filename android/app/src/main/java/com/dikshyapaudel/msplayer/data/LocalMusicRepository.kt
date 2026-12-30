package com.dikshyapaudel.msplayer.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads local music files either by scanning MediaStore or from user-picked
 * Storage Access Framework (SAF) document URIs persisted across app restarts.
 */
class LocalMusicRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun scanDeviceMusic(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf("5000")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val audioUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId,
                    )
                    val albumId = cursor.getLong(albumIdCol)
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString()
                    } else {
                        null
                    }
                    val rawTitle = cursor.getString(titleCol)
                    val displayName = cursor.getString(displayNameCol)
                    val title = if (rawTitle.isNullOrBlank() || rawTitle == "<unknown>") {
                        SongCatalog.cleanFileTitle(displayName)
                    } else {
                        rawTitle.trim()
                    }
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                        "Local Audio"
                    } else {
                        rawArtist.trim()
                    }
                    val durationMs = cursor.getLong(durationCol).takeIf { it > 0L }

                    songs.add(
                        Song(
                            id = "device:$mediaId",
                            title = title,
                            artist = artist,
                            audioUri = audioUri.toString(),
                            source = SongSource.DEVICE,
                            artworkUri = artworkUri,
                            durationMs = durationMs,
                            fallbackDurationText = durationMs?.let(SongCatalog::formatDuration) ?: "00:00",
                        ),
                    )
                }
            }
        }
        songs
    }

    suspend fun loadSavedPickedSongs(): List<Song> = withContext(Dispatchers.IO) {
        val saved = getSavedPickedUriStrings()
        val validUris = mutableSetOf<String>()
        val result = mutableListOf<Song>()

        for (uriString in saved) {
            val uri = Uri.parse(uriString)
            val song = extractPickedSong(uri)
            if (song != null) {
                validUris.add(uriString)
                result.add(song)
            }
        }

        if (validUris.size != saved.size) {
            savePickedUriStrings(validUris)
        }
        result
    }

    suspend fun addPickedUris(uris: List<Uri>): List<Song> = withContext(Dispatchers.IO) {
        val saved = getSavedPickedUriStrings().toMutableSet()
        val addedSongs = mutableListOf<Song>()

        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val uriString = uri.toString()
            if (saved.add(uriString)) {
                extractPickedSong(uri)?.let(addedSongs::add)
            }
        }

        savePickedUriStrings(saved)
        addedSongs
    }

    fun removePickedSong(songId: String) {
        val uriString = songId.removePrefix(PICKED_ID_PREFIX)
        val updated = getSavedPickedUriStrings().toMutableSet()
        if (updated.remove(uriString)) {
            savePickedUriStrings(updated)
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(uriString),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
    }

    private fun extractPickedSong(uri: Uri): Song? = runCatching {
        var displayName: String? = null
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx)
            }
        }

        // Verify the URI is still readable before keeping it.
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { } ?: return null

        val retriever = MediaMetadataRetriever()
        var title: String? = null
        var artist: String? = null
        var durationMs: Long? = null
        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
        } catch (_: Throwable) {
            // Fall back to filename metadata if extractor cannot read tags.
        } finally {
            runCatching { retriever.release() }
        }

        val resolvedTitle = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: SongCatalog.cleanFileTitle(displayName)
        val resolvedArtist = artist?.trim()?.takeIf { it.isNotEmpty() } ?: "Local File"

        Song(
            id = "$PICKED_ID_PREFIX$uri",
            title = resolvedTitle,
            artist = resolvedArtist,
            audioUri = uri.toString(),
            source = SongSource.PICKED,
            durationMs = durationMs,
            fallbackDurationText = durationMs?.let(SongCatalog::formatDuration) ?: "00:00",
        )
    }.getOrNull()

    private fun getSavedPickedUriStrings(): Set<String> {
        return prefs.getStringSet(KEY_PICKED_URIS, emptySet())?.toSet() ?: emptySet()
    }

    private fun savePickedUriStrings(uris: Set<String>) {
        prefs.edit().putStringSet(KEY_PICKED_URIS, uris).apply()
    }

    companion object {
        private const val PREFS_NAME = "pd_mp3_player_local_music"
        private const val KEY_PICKED_URIS = "picked_audio_uris"
        const val PICKED_ID_PREFIX = "picked:"
        private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
