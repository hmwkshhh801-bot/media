package com.example.wasaeti.data.vault

import android.content.Context
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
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
    private var player: ExoPlayer? = null
    private var playingFile: File? = null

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

    fun exoPlayer(): ExoPlayer? = player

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
    private val playerState = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow: kotlinx.coroutines.flow.StateFlow<ExoPlayer?> = playerState.asStateFlow()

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
                val created = buildPlayer(android.net.Uri.fromFile(local), item)
                player = created
                playerState.value = created
            }
        }
    }

    /**
     * One player, one real file. The mime type is deliberately not forced: the file is a
     * real file on disk now, so the extractor is chosen by looking at the bytes. Telling
     * Media3 what to expect from a stored label is how a playable file gets refused.
     */
    private fun buildPlayer(uri: android.net.Uri, item: VaultItem): ExoPlayer {
        val created = ExoPlayer.Builder(context).build()
        created.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    stateInternal.value = stateInternal.value.copy(isPlaying = isPlaying)
                }
            },
        )
        created.setMediaItem(MediaItem.Builder().setUri(uri).build())
        created.prepare()
        created.playWhenReady = true
        return created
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
        player?.release()
        player = null
        // The decrypted copy is a working file only; it never outlives the playback, and
        // it is deleted off the main thread so leaving never waits on the disk.
        val stale = playingFile
        playingFile = null
        if (stale != null) {
            scope.launch { withContext(Dispatchers.IO) { runCatching { stale.delete() } } }
        }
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
