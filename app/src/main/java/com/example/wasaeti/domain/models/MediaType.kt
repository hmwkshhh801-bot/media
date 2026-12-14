package com.example.wasaeti.domain.models

/**
 * The three media kinds the app handles. The vault stores the same kinds, which is
 * why the value is reused for vault items in later phases.
 */
enum class MediaType {
    VIDEO,
    PHOTO,
    AUDIO,
}
