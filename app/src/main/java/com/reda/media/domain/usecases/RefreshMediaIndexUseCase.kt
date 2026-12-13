package com.reda.media.domain.usecases

import com.reda.media.domain.repositories.MediaRepository
import javax.inject.Inject

/** Asks the repository to re-read its index, for example when home becomes visible. */
class RefreshMediaIndexUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke() = mediaRepository.refresh()
}
