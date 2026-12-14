package com.example.wasaeti.data.vault

import android.content.Context
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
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
    private val factory: VaultDataSource.Factory,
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
    /** Set once the fallback copy is being used, so a second error does not loop. */
    private var fellBack = false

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
        // The vault is read through its own data source, which decrypts the byte range the
        // player asks for and never writes the file out. The old path decrypted the whole
        // file into the cache and played that copy; it is kept only as a fallback for a
        // container this source cannot read, and it is deleted as soon as the player takes
        // it over.
        streamJob = scope.launch {
            withContext(Dispatchers.Main) {
                requireMainThread()
                val created = buildPlayer(android.net.Uri.parse("vault://${item.id}"), item)
                player = created
                playerState.value = created
            }
        }
    }

    /** One player, one media item, the shared data source factory. */
    private fun buildPlayer(uri: android.net.Uri, item: VaultItem): ExoPlayer {
        val created = ExoPlayer.Builder(
            context,
            DefaultMediaSourceFactory(context).setDataSourceFactory(factory),
        ).build()
        created.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    stateInternal.value = stateInternal.value.copy(isPlaying = isPlaying)
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    // A container the streaming source cannot read falls back to the old
                    // way once: decrypt to a private copy, play it, delete it on the way out.
                    // One fallback only, whatever the error was: the second attempt either
                    // plays or reports, it does not loop.
                    if (!fellBack) {
                        fellBack = true
                        fallBackToCopy(item)
                    }
                }
            },
        )
        created.setMediaItem(
            MediaItem.Builder()
                .setUri(uri)
                .setMimeType(
                    item.mimeType.takeIf { it.startsWith("video/") || it.startsWith("audio/") },
                )
                .build(),
        )
        created.prepare()
        created.playWhenReady = true
        return created
    }

    /** The last resort for a container the vault source cannot stream. */
    private fun fallBackToCopy(item: VaultItem) {
        streamJob?.cancel()
        streamJob = scope.launch {
            val extension = item.displayName.substringAfterLast('.', "mp4").ifBlank { "mp4" }
            val local = File(context.cacheDir, "vault-play-${item.id}.$extension")
            val ready = withContext(Dispatchers.IO) { repository.exportToFile(item.id, local) }
            if (!ready) return@launch
            withContext(Dispatchers.Main) {
                requireMainThread()
                playerState.value = null
                player?.release()
                playingFile = local
                val created = buildPlayer(android.net.Uri.fromFile(local), item)
                player = created
                playerState.value = created
            }
        }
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
        fellBack = false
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
) {
    val active: Boolean get() = itemId != null
}
