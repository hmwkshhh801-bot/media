package com.example.wasaeti.data.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Small, bounded cache of grid thumbnails. Thumbnails come from the system's own
 * thumbnail store through [android.content.ContentResolver.loadThumbnail], so the app
 * never decodes a full image to draw a cell, and the cache keeps the memory ceiling
 * fixed no matter how long the grid gets.
 */
object ThumbnailCache {

    private const val MAX_BYTES = 24 * 1024 * 1024
    private const val THUMB_SIZE = 256

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun peek(uri: Uri): Bitmap? = cache.get(uri.toString())

    suspend fun load(context: Context, uri: Uri): Bitmap? {
        peek(uri)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val bitmap = context.contentResolver.loadThumbnail(
                    uri,
                    Size(THUMB_SIZE, THUMB_SIZE),
                    null,
                )
                cache.put(uri.toString(), bitmap)
                bitmap
            } catch (error: Exception) {
                // A file can be gone, or unreadable for this app: show the placeholder.
                null
            }
        }
    }

    /** Used by the full screen viewer so one large bitmap never sits beside the grid. */
    fun clear() {
        cache.evictAll()
    }
}
