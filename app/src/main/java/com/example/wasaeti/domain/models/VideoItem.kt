package com.example.wasaeti.domain.models

import android.net.Uri

/**
 * One video row from MediaStore. It carries metadata only: no bitmap and no file
 * path, so a page of these stays small even when the phone holds thousands of videos.
 */
data class VideoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val width: Int = 0,
    val height: Int = 0,
) {
    val isPlayable: Boolean get() = durationMs > 0L
}
