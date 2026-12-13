package com.reda.media.domain.repositories

import com.reda.media.domain.models.HomeSummary
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for media counts shown in the app. Later phases add the
 * query methods for videos, photos, songs, favorites and recent files here; the
 * screens never read MediaStore themselves.
 */
interface MediaRepository {
    fun observeHomeSummary(): Flow<HomeSummary>

    /** Re-reads the index. Safe to call whenever a screen becomes visible again. */
    suspend fun refresh()
}
