package com.example.wasaeti.ui.player

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Saves the frame the player is standing on as a picture in the phone's gallery.
 * The frame is read from the file itself, never from the screen, so it comes out at the
 * video's own resolution and without the controls drawn on it.
 */
suspend fun saveCurrentFrame(
    context: Context,
    video: Uri,
    positionMs: Long,
): Boolean = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, video)
        val frame = retriever.getFrameAtTime(
            positionMs * 1000L,
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
        ) ?: return@withContext false
        val name = "wasaeti-${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/وسائطي",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val target = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        val written = runCatching {
            resolver.openOutputStream(target)?.use { out ->
                frame.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            } ?: false
        }.getOrDefault(false)
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(target, values, null, null)
        if (!written) resolver.delete(target, null, null)
        written
    } catch (error: Exception) {
        false
    } finally {
        runCatching { retriever.release() }
    }
}
