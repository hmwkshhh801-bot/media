package com.example.wasaeti.domain.models

/**
 * What the app is allowed to read right now.
 * [FULL] means every photo and video on the device is visible, [PARTIAL] means the
 * user picked specific items on Android 14+, [DENIED] means nothing is readable and
 * [UNKNOWN] is the state before the first check finishes.
 */
enum class MediaPermissionStatus {
    UNKNOWN,
    FULL,
    PARTIAL,
    DENIED,
    ;

    val canRead: Boolean get() = this == FULL || this == PARTIAL
}
