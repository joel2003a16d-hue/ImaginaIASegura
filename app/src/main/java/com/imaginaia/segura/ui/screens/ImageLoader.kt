package com.imaginaia.segura.ui.screens

import android.graphics.Bitmap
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

object LocalBitmapCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = (maxKb / 8).coerceAtLeast(4096)

    private val lru = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun get(key: String): Bitmap? = lru.get(key)

    fun put(key: String, bitmap: Bitmap) {
        lru.put(key, bitmap)
    }
}

@Composable
fun rememberLocalImageBitmap(filePath: String?, maxDimension: Int = 1024): ImageBitmap? {
    var bitmap by remember(filePath, maxDimension) {
        val key = "$filePath@$maxDimension"
        mutableStateOf(filePath?.let { LocalBitmapCache.get(key)?.asImageBitmap() })
    }

    LaunchedEffect(filePath, maxDimension) {
        if (filePath.isNullOrBlank()) {
            bitmap = null
            return@LaunchedEffect
        }
        val key = "$filePath@$maxDimension"
        LocalBitmapCache.get(key)?.let { cached ->
            bitmap = cached.asImageBitmap()
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            decodeSampledBitmap(filePath, maxDimension)
        }
        if (loaded != null) {
            LocalBitmapCache.put(key, loaded)
            bitmap = loaded.asImageBitmap()
        }
    }

    return bitmap
}

private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFile(path, options)
}
