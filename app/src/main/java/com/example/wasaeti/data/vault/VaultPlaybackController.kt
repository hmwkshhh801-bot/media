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
    private var exportJob: kotlinx.coroutines.Job? = null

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
        // The encrypted file is opened by decrypting it into a private copy the player can
        // read as an ordinary file. That is what makes every container it can already play
        // (including the phone's own camera recordings) play from the vault too.
        exportJob = scope.launch {
            val extension = item.displayName.substringAfterLast('.', "mp4").ifBlank { "mp4" }
            val local = File(context.cacheDir, "vault-play-${item.id}.$extension")
            var handedToPlayer = false
            try {
            val ready = withContext(Dispatchers.IO) { repository.exportToFile(item.id, local) }
            if (!ready) return@launch
            withContext(Dispatchers.Main) {
                requireMainThread()
                playingFile = local
                val created = ExoPlayer.Builder(
                    context,
                    DefaultMediaSourceFactory(context).setDataSourceFactory(factory),
                ).build()
                created.addListener(
                    object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            stateInternal.value = stateInternal.value.copy(isPlaying = isPlaying)
                        }
                    },
                )
                created.setMediaItem(
                    MediaItem.Builder()
                        .setUri(android.net.Uri.fromFile(local))
                        // Only a type the player understands is passed on; anything else is
                        // left out so ExoPlayer works it out from the file's own extension.
                        .setMimeType(
                            item.mimeType.takeIf {
                                it.startsWith("video/") || it.startsWith("audio/")
                            },
                        )
                        .build(),
                )
                created.prepare()
                created.playWhenReady = true
                player = created
                // The screen watches this: the player is only created after the encrypted
                // copy is ready, and until it was published the surface had nothing to
                // draw - sound with a black picture.
                playerState.value = created
                handedToPlayer = true
            }
            } finally {
                // A decrypt that was cancelled - back pressed, the vault locked, another
                // video opened - leaves half a file behind. It is removed here, and only
                // when the player never took it over.
                if (!handedToPlayer) {
                    withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                        runCatching { local.delete() }
                    }
                }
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
        exportJob?.cancel()
        exportJob = null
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
