package com.reda.media.domain.usecases

import com.reda.media.domain.models.HomeSummary
import com.reda.media.domain.repositories.MediaRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Keeps the home screen counts live without letting the view model touch the repository. */
class ObserveHomeSummaryUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    operator fun invoke(): Flow<HomeSummary> = mediaRepository.observeHomeSummary()
}
