package com.example.wasaeti.domain.models

import android.net.Uri

/** One image row from MediaStore. Metadata only, never a decoded bitmap. */
data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val bucketId: String,
    val bucketName: String,
)
