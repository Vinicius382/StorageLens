package com.example.data.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Paths

/**
 * Cache de miniaturas locais exclusivamente em memória RAM (zero escrita em disco).
 * Limitado estritamente a no máximo 10% da heap máxima da VM e utilizando downsample
 * em 2 etapas com RGB_565 para evitar OutOfMemoryError.
 */
class RamThumbnailCache {

    private val maxCacheBytes: Int = (Runtime.getRuntime().maxMemory() / 10L)
        .toInt()
        .coerceAtLeast(1024 * 1024)

    private val lruCache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.allocationByteCount.coerceAtLeast(1)
        }
    }

    fun getCached(fullPath: String): Bitmap? = lruCache.get(fullPath)

    suspend fun loadThumbnail(
        fullPath: String,
        targetSizePx: Int = 240
    ): Bitmap? {
        lruCache.get(fullPath)?.let { return it }

        return withContext(Dispatchers.IO) {
            lruCache.get(fullPath)?.let { return@withContext it }

            val decoded = decodeDownsampledReadOnly(fullPath, targetSizePx)
            if (decoded != null) {
                lruCache.put(fullPath, decoded)
            }
            decoded
        }
    }

    fun clear() {
        lruCache.evictAll()
    }

    private fun decodeDownsampledReadOnly(fullPath: String, targetSizePx: Int): Bitmap? {
        return try {
            val path = Paths.get(fullPath)
            if (Files.isSymbolicLink(path)) return null
            val file = File(fullPath)
            if (!file.isFile || !file.canRead() || file.length() <= 0L) return null

            // Passo 1: ler apenas dimensões sem alocar pixels na heap
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            FileInputStream(file).use { input ->
                BitmapFactory.decodeStream(input, null, boundsOptions)
            }

            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return null

            // Passo 2: calcular inSampleSize potência de 2 + RGB_565 (50% menos RAM)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(srcWidth, srcHeight, targetSizePx, targetSizePx)
                inPreferredConfig = Bitmap.Config.RGB_565
                inDither = false
            }

            FileInputStream(file).use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            }
        } catch (_: OutOfMemoryError) {
            lruCache.trimToSize(maxCacheBytes / 2)
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IOException) {
            null
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
