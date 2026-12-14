package com.example.wasaeti.data.repositories

import android.app.PendingIntent
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.example.wasaeti.data.datastore.SettingsKeys
import com.example.wasaeti.data.media.MediaCounts
import com.example.wasaeti.data.media.MediaStoreDataSource
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.HomeSummary
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.domain.models.PhotoSort
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import com.example.wasaeti.domain.repositories.MediaRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Reads through [MediaStoreDataSource] and keeps only tiny things in memory: the row
 * counts, the favourite ids and the saved playback positions. The media itself is
 * always paged from the provider.
 */
@Singleton
class MediaRepositoryImpl @Inject constructor(
    private val mediaStore: MediaStoreDataSource,
    private val dataStore: DataStore<Preferences>,
) : MediaRepository {

    private val counts = MutableStateFlow(MediaCounts(videos = 0, photos = 0))

    private val preferences = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override fun observeHomeSummary(): Flow<HomeSummary> =
        combine(counts, favouriteVideos, favouritePhotos) { counts, videos, photos ->
            HomeSummary(
                videoCount = counts.videos,
                photoCount = counts.photos,
                audioCount = 0,
                favoriteCount = videos.size + photos.size,
                recentCount = 0,
                vaultCount = 0,
            )
        }

    override suspend fun refreshCounts() {
        counts.value = mediaStore.counts()
    }

    override fun videos(
        sort: VideoSort,
        bucketId: String?,
        sinceSeconds: Long?,
    ): Flow<PagingData<VideoItem>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            initialLoadSize = PAGE_SIZE + PAGE_SIZE / 2,
            prefetchDistance = PAGE_SIZE / 2,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = { mediaStore.videoPagingSource(sort, bucketId, sinceSeconds) },
    ).flow

    override fun photos(sort: PhotoSort, bucketId: String?): Flow<PagingData<PhotoItem>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            initialLoadSize = PAGE_SIZE + PAGE_SIZE / 2,
            prefetchDistance = PAGE_SIZE / 2,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = { mediaStore.photoPagingSource(sort, bucketId) },
    ).flow

    override suspend fun albums(): List<Album> = mediaStore.albums()

    override suspend fun video(id: Long): VideoItem? = mediaStore.videoById(id)

    override suspend fun photo(id: Long): PhotoItem? = mediaStore.photoById(id)

    override suspend fun orderedVideoIds(sort: VideoSort): List<Long> =
        mediaStore.orderedVideoIds(sort)

    override suspend fun orderedPhotoIds(sort: PhotoSort, bucketId: String?): List<Long> =
        mediaStore.orderedPhotoIds(sort, bucketId)

    override val favouriteVideos: Flow<Set<Long>> = preferences.map { preferences ->
        preferences[SettingsKeys.FAVOURITE_VIDEOS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    override val favouritePhotos: Flow<Set<Long>> = preferences.map { preferences ->
        preferences[SettingsKeys.FAVOURITE_PHOTOS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    override suspend fun toggleVideoFavourite(id: Long) = toggle(SettingsKeys.FAVOURITE_VIDEOS, id)

    override suspend fun togglePhotoFavourite(id: Long) = toggle(SettingsKeys.FAVOURITE_PHOTOS, id)

    private suspend fun toggle(
        key: androidx.datastore.preferences.core.Preferences.Key<Set<String>>,
        id: Long,
    ) {
        dataStore.edit { preferences ->
            val current = preferences[key].orEmpty()
            val value = id.toString()
            preferences[key] = if (current.contains(value)) current - value else current + value
        }
    }

    override fun playbackPosition(videoId: Long): Flow<Long> = preferences.map { preferences ->
        val prefix = "$videoId:"
        preferences[SettingsKeys.PLAYBACK_POSITIONS]
            .orEmpty()
            .firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)
            ?.toLongOrNull()
            ?: 0L
    }

    override suspend fun savePlaybackPosition(videoId: Long, positionMs: Long) {
        dataStore.edit { preferences ->
            val prefix = "$videoId:"
            val current = preferences[SettingsKeys.PLAYBACK_POSITIONS].orEmpty()
            preferences[SettingsKeys.PLAYBACK_POSITIONS] =
                current.filterNot { it.startsWith(prefix) }.toSet() + "$prefix$positionMs"
            // Remembered so the videos tab can offer to continue the last thing watched.
            if (positionMs > 0L) preferences[SettingsKeys.LAST_WATCHED_VIDEO] = videoId
        }
    }

    override suspend fun videoBuckets(): List<Album> = mediaStore.videoBuckets()

    override val lastWatchedVideoId: Flow<Long?> = preferences.map { preferences ->
        preferences[SettingsKeys.LAST_WATCHED_VIDEO]
    }

    override fun deleteRequest(uris: List<Uri>): PendingIntent? = mediaStore.deleteRequest(uris)

    override suspend fun deleteDirectly(uri: Uri): Boolean = mediaStore.deleteDirectly(uri)

    private companion object {
        const val PAGE_SIZE = 60
    }
}
