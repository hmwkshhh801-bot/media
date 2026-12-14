package com.example.wasaeti.data.media

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.domain.models.PhotoSort
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.VideoSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Every MediaStore read lives here. Queries are paged in the provider itself
 * (limit/offset), run on [Dispatchers.IO] and return metadata only, so no screen ever
 * loads a whole library into memory and no bitmap is decoded off the main thread.
 */
class MediaStoreDataSource(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver

    fun videoPagingSource(
        sort: VideoSort,
        bucketId: String? = null,
        sinceSeconds: Long? = null,
    ): PagingSource<Int, VideoItem> = VideoPagingSource(resolver, sort, bucketId, sinceSeconds)

    /** Video folders, with the newest video as the cover. Same one-pass trick as photos. */
    suspend fun videoBuckets(): List<Album> = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media._ID,
        )
        val buckets = LinkedHashMap<String, Album>()
        runCatching {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val bucketIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val nameIndex =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val bucketId = cursor.getString(bucketIndex) ?: continue
                    val name = cursor.getString(nameIndex) ?: ""
                    val id = cursor.getLong(idIndex)
                    val existing = buckets[bucketId]
                    buckets[bucketId] = Album(
                        bucketId = bucketId,
                        name = name,
                        photoCount = (existing?.photoCount ?: 0) + 1,
                        coverUri = existing?.coverUri ?: ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ),
                    )
                }
            }
        }
        buckets.values.toList()
    }

    fun photoPagingSource(sort: PhotoSort, bucketId: String?): PagingSource<Int, PhotoItem> =
        PhotoPagingSource(resolver, sort, bucketId)

    suspend fun videoById(id: Long): VideoItem? = withContext(Dispatchers.IO) {
        val projection = VIDEO_PROJECTION
        resolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Video.Media._ID} = ?",
            arrayOf(id.toString()),
            null,
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.toVideo() else null }
    }

    suspend fun photoById(id: Long): PhotoItem? = withContext(Dispatchers.IO) {
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            PHOTO_PROJECTION,
            "${MediaStore.Images.Media._ID} = ?",
            arrayOf(id.toString()),
            null,
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.toPhoto() else null }
    }

    /** Ids of the whole video library in the current sort order, used for next/previous. */
    suspend fun orderedVideoIds(sort: VideoSort): List<Long> = withContext(Dispatchers.IO) {
        val ids = ArrayList<Long>()
        resolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Video.Media._ID),
            null,
            null,
            "${sort.column} DESC",
        )?.use { cursor ->
            while (cursor.moveToNext()) ids.add(cursor.getLong(0))
        }
        ids
    }

    // The ordered id list is the same for every open in a short window; rescanning the
    // whole library each time a player or the viewer opens was wasted work.
    private var orderedVideoCache: Pair<String, List<Long>>? = null
    private var orderedVideoCacheAt = 0L
    private var orderedPhotoCache: Pair<String, List<Long>>? = null
    private var orderedPhotoCacheAt = 0L
    private val cacheTtlMs = 20_000L

    /** Ids of one album (or of every photo) in order, used by the swipeable viewer. */
    suspend fun orderedPhotoIds(sort: PhotoSort, bucketId: String?): List<Long> {
        val key = "${sort.name}:${bucketId.orEmpty()}"
        val now = System.currentTimeMillis()
        val cached = orderedPhotoCache
        if (cached != null && cached.first == key && now - orderedPhotoCacheAt < cacheTtlMs) {
            return cached.second
        }
        val fresh = queryOrderedPhotoIds(sort, bucketId)
        orderedPhotoCache = key to fresh
        orderedPhotoCacheAt = now
        return fresh
    }

    private suspend fun queryOrderedPhotoIds(sort: PhotoSort, bucketId: String?): List<Long> =
        withContext(Dispatchers.IO) {
            val ids = ArrayList<Long>()
            val selection = if (bucketId == null) null else "${MediaStore.Images.Media.BUCKET_ID} = ?"
            val selectionArgs = if (bucketId == null) null else arrayOf(bucketId)
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                selection,
                selectionArgs,
                "${sort.column} DESC",
            )?.use { cursor ->
                while (cursor.moveToNext()) ids.add(cursor.getLong(0))
            }
            ids
        }

    /**
     * Folders of images with a cover and a count. One metadata-only pass, because
     * MediaStore has no cheap "group by bucket" query; no bitmap is touched.
     */
    /** Every song on the phone, by title. Metadata only, no artwork decoded. */
    suspend fun songs(): List<com.example.wasaeti.domain.models.Song> = withContext(Dispatchers.IO) {
        val songs = ArrayList<com.example.wasaeti.domain.models.Song>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.ALBUM_ID,
        )
        runCatching {
            resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                // Everything a person could call audio: songs and their own recordings,
                // but not ringtones, notification sounds or alarms.
                "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR (" +
                    "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
                    "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
                    "${MediaStore.Audio.Media.IS_ALARM} = 0))",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val albumIdIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    songs.add(
                        com.example.wasaeti.domain.models.Song(
                            id = id,
                            uri = ContentUris.withAppendedId(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                                id,
                            ),
                            title = cursor.getString(titleIndex) ?: "",
                            artist = cursor.getString(artistIndex) ?: "",
                            album = cursor.getString(albumIndex) ?: "",
                            durationMs = cursor.getLong(durationIndex),
                            dateAddedSeconds = cursor.getLong(dateIndex),
                            albumId = cursor.getLong(albumIdIndex),
                        ),
                    )
                }
            }
        }
        songs
    }

    suspend fun albums(): List<Album> = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media._ID,
        )
        val buckets = LinkedHashMap<String, Album>()
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val bucketIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val bucketId = cursor.getString(bucketIndex) ?: continue
                val name = cursor.getString(nameIndex) ?: ""
                val id = cursor.getLong(idIndex)
                val existing = buckets[bucketId]
                buckets[bucketId] = if (existing == null) {
                    Album(
                        bucketId = bucketId,
                        name = name,
                        photoCount = 1,
                        coverUri = ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ),
                    )
                } else {
                    existing.copy(photoCount = existing.photoCount + 1)
                }
            }
        }
        buckets.values.toList()
    }

    /** Row counts for the home screen. Only the id column is read. */
    suspend fun counts(): MediaCounts = withContext(Dispatchers.IO) {
        val videos = resolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Video.Media._ID),
            null,
            null,
            null,
        )?.use { it.count } ?: 0
        val photos = resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            null,
            null,
            null,
        )?.use { it.count } ?: 0
        MediaCounts(videos = videos, photos = photos)
    }

    /**
     * Deleting a media row the app does not own needs the user's consent screen on
     * Android 11+. Returns that request; on Android 10 the row is deleted directly.
     */
    fun deleteRequest(uris: List<Uri>): PendingIntent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            MediaStore.createDeleteRequest(resolver, uris)
        } else {
            null
        }

    suspend fun deleteDirectly(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            resolver.delete(uri, null, null) > 0
        } catch (error: Exception) {
            false
        }
    }

    private fun Cursor.toVideo(): VideoItem {
        val id = getLong(getColumnIndexOrThrow(MediaStore.Video.Media._ID))
        return VideoItem(
            id = id,
            uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
            name = getString(getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)) ?: "",
            durationMs = getLong(getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)),
            sizeBytes = getLong(getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)),
            dateAddedSeconds = getLong(getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)),
            width = getInt(getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)),
            height = getInt(getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)),
        )
    }

    private fun Cursor.toPhoto(): PhotoItem {
        val id = getLong(getColumnIndexOrThrow(MediaStore.Images.Media._ID))
        return PhotoItem(
            id = id,
            uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
            name = getString(getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)) ?: "",
            sizeBytes = getLong(getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)),
            dateAddedSeconds = getLong(getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)),
            bucketId = getString(getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)) ?: "",
            bucketName = getString(
                getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME),
            ) ?: "",
        )
    }

    private class VideoPagingSource(
        private val resolver: ContentResolver,
        private val sort: VideoSort,
        private val bucketId: String? = null,
        private val sinceSeconds: Long? = null,
    ) : PagingSource<Int, VideoItem>() {

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, VideoItem> =
            withContext(Dispatchers.IO) {
                val offset = params.key ?: 0
                val limit = params.loadSize
                try {
                    val items = ArrayList<VideoItem>(limit)
                    val clauses = ArrayList<String>(2)
                    val args = ArrayList<String>(2)
                    bucketId?.let {
                        clauses.add("${MediaStore.Video.Media.BUCKET_ID} = ?")
                        args.add(it)
                    }
                    sinceSeconds?.let {
                        clauses.add("${MediaStore.Video.Media.DATE_ADDED} >= ?")
                        args.add(it.toString())
                    }
                    resolver.queryPage(
                        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        projection = VIDEO_PROJECTION,
                        sortColumn = sort.column,
                        limit = limit,
                        offset = offset,
                        selection = clauses.takeIf { it.isNotEmpty() }?.joinToString(" AND "),
                        selectionArgs = args.takeIf { it.isNotEmpty() }?.toTypedArray(),
                    )?.use { cursor ->
                        val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val nameIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                        val durationIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                        val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                        val dateIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                        val widthIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                        val heightIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idIndex)
                            items.add(
                                VideoItem(
                                    id = id,
                                    uri = ContentUris.withAppendedId(
                                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                        id,
                                    ),
                                    name = cursor.getString(nameIndex) ?: "",
                                    durationMs = cursor.getLong(durationIndex),
                                    sizeBytes = cursor.getLong(sizeIndex),
                                    dateAddedSeconds = cursor.getLong(dateIndex),
                                    width = cursor.getInt(widthIndex),
                                    height = cursor.getInt(heightIndex),
                                ),
                            )
                        }
                    }
                    page(items, offset, limit)
                } catch (error: Exception) {
                    LoadResult.Error(error)
                }
            }

        override fun getRefreshKey(state: PagingState<Int, VideoItem>): Int? =
            state.anchorPosition?.let { anchor ->
                (anchor - state.config.pageSize / 2).coerceAtLeast(0)
            }
    }

    private class PhotoPagingSource(
        private val resolver: ContentResolver,
        private val sort: PhotoSort,
        private val bucketId: String?,
    ) : PagingSource<Int, PhotoItem>() {

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PhotoItem> =
            withContext(Dispatchers.IO) {
                val offset = params.key ?: 0
                val limit = params.loadSize
                try {
                    val items = ArrayList<PhotoItem>(limit)
                    resolver.queryPage(
                        collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        projection = PHOTO_PROJECTION,
                        sortColumn = sort.column,
                        limit = limit,
                        offset = offset,
                        selection = if (bucketId == null) {
                            null
                        } else {
                            "${MediaStore.Images.Media.BUCKET_ID} = ?"
                        },
                        selectionArgs = if (bucketId == null) null else arrayOf(bucketId),
                    )?.use { cursor ->
                        val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                        val nameIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                        val dateIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                        val bucketIndex =
                            cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                        val bucketNameIndex = cursor.getColumnIndexOrThrow(
                            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                        )
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idIndex)
                            items.add(
                                PhotoItem(
                                    id = id,
                                    uri = ContentUris.withAppendedId(
                                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                        id,
                                    ),
                                    name = cursor.getString(nameIndex) ?: "",
                                    sizeBytes = cursor.getLong(sizeIndex),
                                    dateAddedSeconds = cursor.getLong(dateIndex),
                                    bucketId = cursor.getString(bucketIndex) ?: "",
                                    bucketName = cursor.getString(bucketNameIndex) ?: "",
                                ),
                            )
                        }
                    }
                    page(items, offset, limit)
                } catch (error: Exception) {
                    LoadResult.Error(error)
                }
            }

        override fun getRefreshKey(state: PagingState<Int, PhotoItem>): Int? =
            state.anchorPosition?.let { anchor ->
                (anchor - state.config.pageSize / 2).coerceAtLeast(0)
            }
    }

    companion object {
        private val VIDEO_PROJECTION = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
        )

        private val PHOTO_PROJECTION = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        )

        private fun <T : Any> page(items: List<T>, offset: Int, limit: Int): PagingSource.LoadResult.Page<Int, T> =
            PagingSource.LoadResult.Page(
                data = items,
                prevKey = if (offset == 0) null else (offset - limit).coerceAtLeast(0),
                nextKey = if (items.size < limit) null else offset + limit,
            )
    }
}

/** Row counts for the home screen. */
data class MediaCounts(val videos: Int, val photos: Int)

/**
 * Asks the provider for one page only. Android 11+ gets the documented query
 * arguments; Android 10 gets the same page through the sort-order limit that
 * MediaProvider has supported for years.
 */
private fun ContentResolver.queryPage(
    collection: Uri,
    projection: Array<String>,
    sortColumn: String,
    limit: Int,
    offset: Int,
    selection: String? = null,
    selectionArgs: Array<String>? = null,
): Cursor? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    val args = Bundle().apply {
        putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
        putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
        putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(sortColumn))
        putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
        if (selection != null) {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
        }
    }
    query(collection, projection, args, null)
} else {
    query(collection, projection, selection, selectionArgs, "$sortColumn DESC LIMIT $limit OFFSET $offset")
}
