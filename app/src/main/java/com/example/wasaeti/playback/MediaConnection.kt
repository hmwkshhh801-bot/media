package com.example.wasaeti.playback

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

/**
 * One connection to the playback session, shared by the whole app.
 *
 * Every screen used to open its own controller when it appeared and release it when it
 * went away. That connect/disconnect happened on every move between sections, and the
 * player screen could not draw anything until it finished, which is a large part of what
 * felt like the app hanging. The session itself lives in [PlaybackService] and outlives
 * every screen, so the connection is made once and kept: screens only attach their own
 * listeners and detach them again.
 *
 * Everything here runs on the main thread, because a Media3 controller may only be used
 * there.
 */
object MediaConnection {

    private var controller: MediaController? = null
    private var connecting = false
    private val waiting = mutableListOf<(MediaController?) -> Unit>()

    /** The live controller, or null while the first connection is still being made. */
    fun current(): MediaController? = controller

    fun connect(context: Context, onReady: (MediaController?) -> Unit) {
        val ready = controller
        if (ready != null) {
            onReady(ready)
            return
        }
        waiting.add(onReady)
        if (connecting) return
        connecting = true
        val app = context.applicationContext
        val token = SessionToken(
            app,
            ComponentName(app, PlaybackService::class.java),
        )
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                val connected = runCatching { future.get() }.getOrNull()
                controller = connected
                connecting = false
                val callbacks = waiting.toList()
                waiting.clear()
                callbacks.forEach { it(connected) }
            },
            ContextCompat.getMainExecutor(app),
        )
    }

    /**
     * Drops the connection when the app itself is going away. The session lives in the
     * service, so a dead controller has to be thrown away rather than kept: a screen that
     * attaches to it later would listen to nothing and look broken.
     */
    fun release() {
        val current = controller
        controller = null
        connecting = false
        waiting.clear()
        runCatching { current?.release() }
    }
}

/**
 * The shared controller for a screen. It is never released on dispose: the session belongs
 * to the app, and a screen that leaves simply stops listening.
 */
@Composable
fun rememberMediaController(): MediaController? {
    val context = LocalContext.current
    var controller by remember { mutableStateOf(MediaConnection.current()) }
    LaunchedEffect(Unit) {
        MediaConnection.connect(context) { ready -> controller = ready }
    }
    return controller
}
