package com.dikshyapaudel.msplayer.data

import android.content.Context
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads actual durations for bundled uncompressed audio assets.
 */
object DurationLoader {
    suspend fun loadDurations(
        context: Context,
        songs: List<Song>,
    ): Map<Int, Long> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val result = mutableMapOf<Int, Long>()
        try {
            for (song in songs) {
                runCatching {
                    context.assets.openFd(song.audioAssetPath).use { afd ->
                        retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        val ms = retriever
                            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull()
                        if (ms != null && ms > 0L) {
                            result[song.id] = ms
                        }
                    }
                }
            }
        } finally {
            runCatching { retriever.release() }
        }
        result
    }
}
