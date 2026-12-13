package com.reda.media.data.repositories

import com.reda.media.di.IoDispatcher
import com.reda.media.domain.models.HomeSummary
import com.reda.media.domain.repositories.MediaRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Holds the counts in memory and will be filled by the MediaStore indexers added in
 * the video, photo and music phases. Nothing here reads a file yet, so the app
 * reports zero files instead of inventing numbers.
 */
@Singleton
class MediaRepositoryImpl @Inject constructor(
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : MediaRepository {

    private val summary = MutableStateFlow(HomeSummary.Empty)

    override fun observeHomeSummary(): Flow<HomeSummary> = summary.asStateFlow()

    override suspend fun refresh() {
        withContext(ioDispatcher) {
            // No indexer is attached yet: there is no MediaStore row to count.
            summary.value = HomeSummary.Empty
        }
    }
}
