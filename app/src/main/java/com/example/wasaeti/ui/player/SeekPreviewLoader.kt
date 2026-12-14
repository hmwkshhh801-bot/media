package com.example.wasaeti.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Frames for the seek preview. Frames are pulled from the file itself at a small size,
 * one at a time, on a background thread, and kept in a small cache keyed by half
 * second, so dragging back and forth reuses frames instead of decoding again.
 *
 * Nothing here runs on the main thread and nothing touches the player, which is what
 * keeps the preview from stuttering playback.
 */
class SeekPreviewLoader(context: Context, private val uri: Uri) {

    private val appContext = context.applicationContext
    private val cache = LruCache<Long, Bitmap>(CACHE_ENTRIES)

    @Volatile
    private var retriever: MediaMetadataRetriever? = null

    suspend fun frameAt(positionMs: Long): Bitmap? = withContext(Dispatchers.IO) {
        val key = (positionMs / STEP_MS) * STEP_MS
        cache.get(key)?.let { return@withContext it }
        val activeRetriever = retriever ?: runCatching {
            MediaMetadataRetriever().apply {
                setDataSource(appContext, uri)
            }
        }.getOrNull()?.also { retriever = it } ?: return@withContext null

        val frame = runCatching {
            activeRetriever.getScaledFrameAtTime(
                key * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                FRAME_WIDTH,
                FRAME_HEIGHT,
            )
        }.getOrNull()
        if (frame != null) cache.put(key, frame)
        frame
    }

    fun release() {
        runCatching { retriever?.release() }
        retriever = null
        cache.evictAll()
    }

    private companion object {
        const val STEP_MS = 500L
        const val CACHE_ENTRIES = 24
        const val FRAME_WIDTH = 320
        const val FRAME_HEIGHT = 180
    }
}
