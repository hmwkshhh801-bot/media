package com.example.wasaeti.domain.models

/**
 * The counts the home screen shows. A zero here means the app has not indexed any
 * file of that kind yet, not that a scan failed: the indexers arrive with the video,
 * photo and music phases.
 */
data class HomeSummary(
    val videoCount: Int = 0,
    val photoCount: Int = 0,
    val audioCount: Int = 0,
    val favoriteCount: Int = 0,
    val recentCount: Int = 0,
    val vaultCount: Int = 0,
) {
    val totalCount: Int get() = videoCount + photoCount + audioCount

    companion object {
        val Empty = HomeSummary()
    }
}
