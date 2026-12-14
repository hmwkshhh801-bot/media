package com.example.wasaeti.data.media

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce

/**
 * Tells the grids when the phone's media library changed, so a photo or a video added or
 * deleted outside the app appears without restarting it.
 */
@Singleton
class MediaChangeNotifier @Inject constructor(
    @param:ApplicationContext context: Context,
) {

    private val context = context

    /**
     * Nothing is registered until a screen actually listens, so the app's startup does
     * no work here and cannot fail because of it.
     */
    val changes: Flow<Long> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(++counter)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
            context.contentResolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }
        awaitClose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    // Copying or deleting many files fires this once per file. Waiting for the burst to
    // settle means one refresh instead of dozens, which is what made the grid shake.
    }.debounce(500)

    private var counter = 0L
}
