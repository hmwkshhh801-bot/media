package com.example.wasaeti.domain.models

import android.net.Uri

/** One song on the phone. */
data class Song(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSeconds: Long = 0L,
    val albumId: Long = 0L,
)
