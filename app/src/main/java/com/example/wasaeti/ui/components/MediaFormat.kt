package com.example.wasaeti.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Human readable duration: m:ss under an hour, h:mm:ss above. */
fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/** File size with one decimal above a megabyte, kilobytes below it. */
fun formatSize(sizeBytes: Long): String = when {
    sizeBytes >= 1024L * 1024L * 1024L ->
        String.format(Locale.US, "%.1f GB", sizeBytes / (1024.0 * 1024.0 * 1024.0))

    sizeBytes >= 1024L * 1024L ->
        String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))

    sizeBytes >= 1024L -> String.format(Locale.US, "%d KB", sizeBytes / 1024L)
    else -> String.format(Locale.US, "%d B", sizeBytes)
}

/** Date of a MediaStore timestamp, in the device's locale. */
fun formatDate(dateAddedSeconds: Long): String {
    if (dateAddedSeconds <= 0L) return ""
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return formatter.format(Date(dateAddedSeconds * 1000L))
}
