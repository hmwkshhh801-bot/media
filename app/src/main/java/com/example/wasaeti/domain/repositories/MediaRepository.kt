package com.example.wasaeti.domain.repositories

import android.app.PendingIntent
import android.net.Uri
import androidx.paging.PagingData
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.HomeSummary
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.domain.models.PhotoSort
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for everything the app reads from the device: paged video
 * and photo lists, albums, favourites and playback positions. Screens never touch
 * MediaStore or DataStore themselves.
 */
interface MediaRepository {

    fun observeHomeSummary(): Flow<HomeSummary>

    /** Re-reads the row counts. Safe to call whenever a screen becomes visible again. */
    suspend fun refreshCounts()

    fun videos(
        sort: VideoSort,
        bucketId: String? = null,
        sinceSeconds: Long? = null,
    ): Flow<PagingData<VideoItem>>

    /** Video folders, for the المجلدات chip. */
    suspend fun videoBuckets(): List<Album>

    /** The last video the user played, so the videos tab can offer to continue it. */
    val lastWatchedVideoId: Flow<Long?>

    fun photos(sort: PhotoSort, bucketId: String?): Flow<PagingData<PhotoItem>>

    suspend fun albums(): List<Album>

    suspend fun video(id: Long): VideoItem?

    suspend fun photo(id: Long): PhotoItem?

    /** The whole video library in order, so the player can move to the next video. */
    suspend fun orderedVideoIds(sort: VideoSort): List<Long>

    /** One album (or the whole library) in order, for swiping in the viewer. */
    suspend fun orderedPhotoIds(sort: PhotoSort, bucketId: String?): List<Long>

    val favouriteVideos: Flow<Set<Long>>

    val favouritePhotos: Flow<Set<Long>>

    suspend fun toggleVideoFavourite(id: Long)

    suspend fun togglePhotoFavourite(id: Long)

    /** Saved position in milliseconds, or 0 when the video was never played. */
    fun playbackPosition(videoId: Long): Flow<Long>

    suspend fun savePlaybackPosition(videoId: Long, positionMs: Long)

    /** The consent screen Android 11+ requires before a media row is deleted. */
    fun deleteRequest(uris: List<Uri>): PendingIntent?

    suspend fun deleteDirectly(uri: Uri): Boolean
}
