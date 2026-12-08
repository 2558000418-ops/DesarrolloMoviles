package com.example.todolist.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Caché en memoria LRU + decodificador asíncrono con submuestreo (`inSampleSize`) en `Dispatchers.IO`.
 * Evita bloqueos del hilo principal (UI Thread) al mostrar avatares de usuario o fotos adjuntas en tareas.
 */
object AsyncImageCache {
    private val bitmapCache = LruCache<String, ImageBitmap>(48)

    private fun cacheKey(path: String, maxDimensionPx: Int): String = "$maxDimensionPx|$path"

    fun getCached(path: String?, maxDimensionPx: Int): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return bitmapCache.get(cacheKey(path, maxDimensionPx))
    }

    fun invalidate(path: String?) {
        if (path.isNullOrBlank()) return
        synchronized(bitmapCache) {
            bitmapCache.evictAll()
        }
    }

    suspend fun loadDownsampled(path: String?, maxDimensionPx: Int): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        val key = cacheKey(path, maxDimensionPx)
        bitmapCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists() || !file.canRead()) return@runCatching null

                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
                val srcWidth = boundsOptions.outWidth
                val srcHeight = boundsOptions.outHeight
                if (srcWidth <= 0 || srcHeight <= 0) return@runCatching null

                var sampleSize = 1
                val safeTarget = maxDimensionPx.coerceAtLeast(64)
                while ((srcWidth / sampleSize) > safeTarget * 2 || (srcHeight / sampleSize) > safeTarget * 2) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)?.asImageBitmap()
                if (decoded != null) {
                    bitmapCache.put(key, decoded)
                }
                decoded
            }.getOrNull()
        }
    }
}

@Composable
fun rememberCachedImageBitmap(
    imagePath: String?,
    maxDimensionPx: Int = 256
): ImageBitmap? {
    val initialCached = remember(imagePath, maxDimensionPx) {
        AsyncImageCache.getCached(imagePath, maxDimensionPx)
    }
    var bitmap by remember(imagePath, maxDimensionPx) {
        mutableStateOf(initialCached)
    }

    LaunchedEffect(imagePath, maxDimensionPx) {
        if (imagePath.isNullOrBlank()) {
            bitmap = null
        } else {
            val cached = AsyncImageCache.getCached(imagePath, maxDimensionPx)
            if (cached != null) {
                bitmap = cached
            } else {
                bitmap = AsyncImageCache.loadDownsampled(imagePath, maxDimensionPx)
            }
        }
    }

    return bitmap
}
