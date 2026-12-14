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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.MutableSharedFlow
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
     * One registration for the whole app. Every listener used to open its own pair of
     * MediaStore observers, so four of them ran at once and each library change was
     * announced four times; the flow is shared now and the observer is registered once,
     * the first time anything listens.
     */
    private val shared = kotlinx.coroutines.flow.MutableSharedFlow<Long>(replay = 1, extraBufferCapacity = 8)

    val changes: Flow<Long> = shared
        .onStart { ensureRegistered() }
        .debounce(500)

    private var registered = false

    private fun ensureRegistered() {
        if (registered) return
        registered = true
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
    }

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            shared.tryEmit(++counter)
        }
    }

    private var counter = 0L
}
