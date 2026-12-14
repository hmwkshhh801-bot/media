package com.example.wasaeti.domain.models

import android.provider.MediaStore

/**
 * Sort orders offered in the videos and photos sections. [column] is the MediaStore
 * column the query sorts on, so sorting happens in the provider, never in memory.
 */
enum class VideoSort(val column: String) {
    DATE(MediaStore.Video.Media.DATE_ADDED),
    NAME(MediaStore.Video.Media.DISPLAY_NAME),
    SIZE(MediaStore.Video.Media.SIZE),
    DURATION(MediaStore.Video.Media.DURATION),
}

enum class PhotoSort(val column: String) {
    DATE(MediaStore.Images.Media.DATE_ADDED),
    NAME(MediaStore.Images.Media.DISPLAY_NAME),
    SIZE(MediaStore.Images.Media.SIZE),
}
