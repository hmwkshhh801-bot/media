package com.example.wasaeti.data.vault

import android.content.Context
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.example.wasaeti.playback.MediaConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One player for vault media, owned above the screens so playback survives moving
 * between the full screen player and the small in-app window.
 */
@Singleton
class VaultPlaybackController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: VaultRepository,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // The session the whole app plays through. The vault used to build its own ExoPlayer
    // here, which meant two decoders and two players alive whenever a vault file was open
    // while anything else played.
    private var player: MediaController? = null
    private var playingFile: File? = null
    private var vaultUri: android.net.Uri? = null
    private var listening = false

    init {
        // A previous run of the app can leave a decrypted copy behind if Android killed it
        // mid-playback. They are working files only, so every one of them goes at startup.
        scope.launch {
            runCatching {
                context.cacheDir.listFiles()
                    ?.filter { it.name.startsWith("vault-play-") }
                    ?.forEach { stale -> runCatching { stale.delete() } }
            }
        }
    }

    /** Where each vault file stopped in this session, so it resumes instead of restarting. */
    private val positions = mutableMapOf<String, Long>()

    private val stateInternal = MutableStateFlow(VaultPlaybackState())
    val state: StateFlow<VaultPlaybackState> = stateInternal.asStateFlow()

    fun sharedPlayer(): Player? = player

    fun savedPosition(id: String): Long = positions[id] ?: 0L

    /** Remembers where the current file stopped. */
    fun rememberPosition() {
        requireMainThread()
        val id = stateInternal.value.itemId ?: return
        player?.let { positions[id] = it.currentPosition }
    }

    /**
     * Media3 only allows a player to be touched on the main thread. Decryption is slow, so
     * it happens on a worker, and every player call comes back to the main thread first.
     */
    private fun requireMainThread() {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "The player may only be touched on the main thread"
        }
    }

    /** The player itself, so a screen can attach its surface the moment it exists. */
    // The decrypt-to-cache job. Leaving the player while it is still running used to let
    // it finish in the background and then build a player nobody was watching: work after
    // the page was gone and a hidden player holding a decoder.
    private var streamJob: kotlinx.coroutines.Job? = null
    private val playerState = MutableStateFlow<Player?>(null)
    val playerFlow: kotlinx.coroutines.flow.StateFlow<Player?> = playerState.asStateFlow()

    fun play(item: VaultItem) {
        requireMainThread()
        if (stateInternal.value.itemId == item.id && player != null) return
        release()
        stateInternal.value = VaultPlaybackState(
            itemId = item.id,
            title = item.displayName,
            durationMs = 0L,
            isPlaying = true,
            minimized = false,
        )
        // The vault plays from a decrypted working copy: the file is decrypted into the
        // app's own cache, the player is handed a real file, and the copy is deleted the
        // moment playback stops, another file is opened, the vault locks, or the app
        // starts. The decrypt-on-read source is still in the tree but nothing uses it: on
        // his phone it refused every vault video, and a player that always works beats a
        // clever one that shows him an error on every file he owns.
        streamJob = scope.launch {
            val extension = item.displayName.substringAfterLast('.', "mp4").ifBlank { "mp4" }
            val local = File(context.cacheDir, "vault-play-${item.id}.$extension")
            val ready = withContext(Dispatchers.IO) { repository.exportToFile(item.id, local) }
            withContext(Dispatchers.Main) {
                requireMainThread()
                if (!ready) {
                    runCatching { local.delete() }
                    stateInternal.value = stateInternal.value.copy(
                        isPlaying = false,
                        failed = true,
                    )
                    return@withContext
                }
                playingFile = local
                attachShared(android.net.Uri.fromFile(local), item)
            }
        }
    }

    /**
     * One player for the whole app: the vault hands its decrypted file to the same session
     * the video and music screens drive, so a vault film and a song can never be two
     * decoders running at once.
     */
    private fun attachShared(uri: android.net.Uri, item: VaultItem) {
        vaultUri = uri
        MediaConnection.connect(context) { controller ->
            if (controller == null) {
                stateInternal.value = stateInternal.value.copy(isPlaying = false, failed = true)
                return@connect
            }
            player = controller
            if (!listening) {
                listening = true
                controller.addListener(
                    object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            if (isOurs(controller)) {
                                stateInternal.value = stateInternal.value.copy(isPlaying = isPlaying)
                            }
                        }

                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            // Something else took the session. The decrypted copy is no
                            // longer in use, so it goes now rather than sitting in the cache.
                            if (!isOurs(controller)) {
                                discardWorkingCopy()
                                stateInternal.value = VaultPlaybackState()
                            }
                        }
                    },
                )
            }
            controller.setMediaItem(MediaItem.Builder().setUri(uri).build())
            controller.prepare()
            controller.playWhenReady = true
            playerState.value = controller
        }
    }

    private fun isOurs(controller: Player): Boolean {
        val mine = vaultUri ?: return false
        return controller.currentMediaItem?.localConfiguration?.uri == mine
    }

    private fun discardWorkingCopy() {
        val stale = playingFile ?: return
        playingFile = null
        scope.launch { withContext(Dispatchers.IO) { runCatching { stale.delete() } } }
    }

    fun setMinimized(minimized: Boolean) {
        rememberPosition()
        stateInternal.value = stateInternal.value.copy(minimized = minimized)
    }

    fun togglePlayPause() {
        requireMainThread()
        val active = player ?: return
        if (active.isPlaying) active.pause() else active.play()
    }

    fun close() {
        rememberPosition()
        release()
        stateInternal.value = VaultPlaybackState()
    }

    private fun release() {
        requireMainThread()
        streamJob?.cancel()
        streamJob = null
        playerState.value = null
        // The session itself belongs to the app and is never released here: only the vault's
        // own media item is taken off it. Releasing the controller would kill whatever else
        // is playing, which is exactly what a second player used to avoid.
        val active = player
        if (active != null && isOurs(active)) {
            active.stop()
            active.clearMediaItems()
        }
        player = null
        vaultUri = null
        // The decrypted copy is a working file only; it never outlives the playback, and
        // it is deleted off the main thread so leaving never waits on the disk.
        discardWorkingCopy()
    }
}

/** What the vault screen needs to know about the current vault playback. */
data class VaultPlaybackState(
    val itemId: String? = null,
    val title: String = "",
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val minimized: Boolean = false,
    /** The working copy could not be made, so there is nothing to play. */
    val failed: Boolean = false,
) {
    val active: Boolean get() = itemId != null
}
