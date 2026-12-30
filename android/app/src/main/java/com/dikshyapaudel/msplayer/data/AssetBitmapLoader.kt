package com.dikshyapaudel.msplayer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Decodes and caches bundled asset images, MediaStore album art URIs, and
 * embedded audio file covers off the main thread.
 */
object AssetBitmapLoader {
    private val cache = object : LruCache<String, Bitmap>(28 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun loadSongArtwork(
        context: Context,
        song: Song,
        targetSizePx: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "song:${song.id}@$targetSizePx"
        cache.get(key)?.let { return@withContext it }

        val decoded = when {
            song.coverAssetPath != null -> decodeSampledAsset(context, song.coverAssetPath, targetSizePx)
            song.artworkUri != null -> decodeSampledUri(context, Uri.parse(song.artworkUri), targetSizePx)
                ?: decodeEmbeddedArt(context, Uri.parse(song.audioUri), targetSizePx)
            song.isLocal -> decodeEmbeddedArt(context, Uri.parse(song.audioUri), targetSizePx)
            else -> null
        }

        if (decoded != null) {
            cache.put(key, decoded)
        }
        decoded
    }

    suspend fun loadBitmap(
        context: Context,
        assetPath: String,
        targetSizePx: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "asset:$assetPath@$targetSizePx"
        cache.get(key)?.let { return@withContext it }

        val decoded = decodeSampledAsset(context, assetPath, targetSizePx)
        if (decoded != null) {
            cache.put(key, decoded)
        }
        decoded
    }

    fun loadArtworkBytesSync(
        context: Context,
        assetPath: String,
        maxSizePx: Int = 384,
    ): ByteArray? {
        val bitmap = decodeSampledAsset(context, assetPath, maxSizePx) ?: return null
        return compressToJpeg(bitmap)
    }

    fun loadSongArtworkBytesSync(
        context: Context,
        song: Song,
        maxSizePx: Int = 384,
    ): ByteArray? {
        val bitmap = when {
            song.coverAssetPath != null -> decodeSampledAsset(context, song.coverAssetPath, maxSizePx)
            song.artworkUri != null -> decodeSampledUri(context, Uri.parse(song.artworkUri), maxSizePx)
                ?: decodeEmbeddedArt(context, Uri.parse(song.audioUri), maxSizePx)
            song.isLocal -> decodeEmbeddedArt(context, Uri.parse(song.audioUri), maxSizePx)
            else -> null
        } ?: return null
        return compressToJpeg(bitmap)
    }

    private fun compressToJpeg(bitmap: Bitmap): ByteArray {
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    private fun computeSampleSize(width: Int, height: Int, targetSizePx: Int): Int {
        val maxDim = max(width, height)
        var sampleSize = 1
        if (targetSizePx > 0 && maxDim > targetSizePx) {
            while ((maxDim / sampleSize) >= targetSizePx * 2) {
                sampleSize *= 2
            }
        }
        return sampleSize
    }

    private fun decodeSampledAsset(
        context: Context,
        assetPath: String,
        targetSizePx: Int,
    ): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, targetSizePx)
        }
        context.assets.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()

    private fun decodeSampledUri(
        context: Context,
        uri: Uri,
        targetSizePx: Int,
    ): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, targetSizePx)
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()

    private fun decodeEmbeddedArt(
        context: Context,
        audioUri: Uri,
        targetSizePx: Int,
    ): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, audioUri)
            val bytes = retriever.embeddedPicture ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, targetSizePx)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
