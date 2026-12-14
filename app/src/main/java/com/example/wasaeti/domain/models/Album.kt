package com.example.wasaeti.domain.models

import android.net.Uri

/** A folder of images: the bucket MediaStore reports, with one cover and a count. */
data class Album(
    val bucketId: String,
    val name: String,
    val photoCount: Int,
    val coverUri: Uri?,
)
