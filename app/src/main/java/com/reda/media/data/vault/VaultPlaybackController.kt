package com.reda.media.data.vault

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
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
) {

    private var player: ExoPlayer? = null

    /** Where each vault file stopped in this session, so it resumes instead of restarting. */
    private val positions = mutableMapOf<String, Long>()

    private val stateInternal = MutableStateFlow(VaultPlaybackState())
    val state: StateFlow<VaultPlaybackState> = stateInternal.asStateFlow()

    fun exoPlayer(): ExoPlayer? = player

    fun savedPosition(id: String): Long = positions[id] ?: 0L

    /** Remembers where the current file stopped. */
    fun rememberPosition() {
        val id = stateInternal.value.itemId ?: return
        player?.let { positions[id] = it.currentPosition }
    }

    fun play(item: VaultItem) {
        if (stateInternal.value.itemId == item.id && player != null) return
        release()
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
        created.setMediaItem(MediaItem.fromUri(VaultDataSource.uriFor(item.id)))
        created.prepare()
        created.playWhenReady = true
        player = created
        stateInternal.value = VaultPlaybackState(
            itemId = item.id,
            title = item.displayName,
            durationMs = 0L,
            isPlaying = true,
            minimized = false,
        )
    }

    fun setMinimized(minimized: Boolean) {
        rememberPosition()
        stateInternal.value = stateInternal.value.copy(minimized = minimized)
    }

    fun togglePlayPause() {
        val active = player ?: return
        if (active.isPlaying) active.pause() else active.play()
    }

    fun close() {
        rememberPosition()
        release()
        stateInternal.value = VaultPlaybackState()
    }

    private fun release() {
        player?.release()
        player = null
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
