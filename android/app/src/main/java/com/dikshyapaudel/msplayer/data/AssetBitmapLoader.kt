package com.dikshyapaudel.msplayer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Decodes and caches local bundled asset images off the main thread so the app
 * runs completely offline without external image-loading dependencies.
 */
object AssetBitmapLoader {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun loadBitmap(
        context: Context,
        assetPath: String,
        targetSizePx: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$assetPath@$targetSizePx"
        cache.get(key)?.let { return@withContext it }

        val decoded = decodeSampledBitmap(context, assetPath, targetSizePx)
        if (decoded != null) {
            cache.put(key, decoded)
        }
        decoded
    }

    fun loadArtworkBytesSync(
        context: Context,
        assetPath: String,
        maxSizePx: Int = 512,
    ): ByteArray? {
        val bitmap = decodeSampledBitmap(context, assetPath, maxSizePx) ?: return null
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    private fun decodeSampledBitmap(
        context: Context,
        assetPath: String,
        targetSizePx: Int,
    ): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }

        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        if (targetSizePx > 0 && maxDim > targetSizePx) {
            while ((maxDim / sampleSize) >= targetSizePx * 2) {
                sampleSize *= 2
            }
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.assets.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()
}
