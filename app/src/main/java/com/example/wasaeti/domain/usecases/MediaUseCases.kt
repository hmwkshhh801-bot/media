package com.example.wasaeti.domain.usecases

import android.app.PendingIntent
import android.net.Uri
import androidx.paging.PagingData
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.domain.models.PhotoSort
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import com.example.wasaeti.domain.repositories.MediaRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** One use case per action the screens can take, so no view model touches the repository directly. */

class ObserveVideosUseCase @Inject constructor(private val repository: MediaRepository) {
    operator fun invoke(
        sort: VideoSort,
        bucketId: String? = null,
        sinceSeconds: Long? = null,
    ): Flow<PagingData<VideoItem>> = repository.videos(sort, bucketId, sinceSeconds)
}

class ObservePhotosUseCase @Inject constructor(private val repository: MediaRepository) {
    operator fun invoke(sort: PhotoSort, bucketId: String?): Flow<PagingData<PhotoItem>> =
        repository.photos(sort, bucketId)
}

class ObserveAlbumsUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(): List<Album> = repository.albums()
}

class ObserveVideoFoldersUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(): List<Album> = repository.videoBuckets()
}

class ObserveLastWatchedVideoUseCase @Inject constructor(private val repository: MediaRepository) {
    operator fun invoke(): Flow<Long?> = repository.lastWatchedVideoId
}

class LoadVideoUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(id: Long): VideoItem? = repository.video(id)
}

class LoadPhotoUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(id: Long): PhotoItem? = repository.photo(id)
}

class OrderedVideoIdsUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(sort: VideoSort): List<Long> = repository.orderedVideoIds(sort)
}

class OrderedPhotoIdsUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(sort: PhotoSort, bucketId: String?): List<Long> =
        repository.orderedPhotoIds(sort, bucketId)
}

class ObserveVideoFavouritesUseCase @Inject constructor(private val repository: MediaRepository) {
    operator fun invoke(): Flow<Set<Long>> = repository.favouriteVideos
}

class ObservePhotoFavouritesUseCase @Inject constructor(private val repository: MediaRepository) {
    operator fun invoke(): Flow<Set<Long>> = repository.favouritePhotos
}

class ToggleVideoFavouriteUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(id: Long) = repository.toggleVideoFavourite(id)
}

class TogglePhotoFavouriteUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(id: Long) = repository.togglePhotoFavourite(id)
}

class ObservePlaybackPositionUseCase @Inject constructor(private val repository: MediaRepository) {
    operator fun invoke(videoId: Long): Flow<Long> = repository.playbackPosition(videoId)
}

class SavePlaybackPositionUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke(videoId: Long, positionMs: Long) =
        repository.savePlaybackPosition(videoId, positionMs)
}

class DeleteMediaUseCase @Inject constructor(private val repository: MediaRepository) {
    fun request(uris: List<Uri>): PendingIntent? = repository.deleteRequest(uris)

    suspend fun deleteNow(uri: Uri): Boolean = repository.deleteDirectly(uri)
}

class RefreshMediaCountsUseCase @Inject constructor(private val repository: MediaRepository) {
    suspend operator fun invoke() = repository.refreshCounts()
}
