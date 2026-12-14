package com.example.wasaeti.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.effect.LanczosResample
import androidx.media3.effect.RgbAdjustment
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.example.wasaeti.MainActivity

/**
 * Keeps playback running while the app is not on screen, with the standard media
 * notification and lock-screen controls. It also owns the two things only the player
 * itself can change: which decoder is used, and the picture enhancer.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    /** True while the software decoder is chosen; the hardware one is the default. */
    private var softwareDecoder = false

    /** The picture enhancer preset: off, 4k, 2k, 1080, vivid, warm, cool. */
    private var enhancer = ENHANCER_OFF

    private val callback = object : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
                .add(SessionCommand(COMMAND_DECODER, Bundle.EMPTY))
                .add(SessionCommand(COMMAND_ENHANCER, Bundle.EMPTY))
                .add(SessionCommand(COMMAND_STATE, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                COMMAND_DECODER -> setDecoder(args.getBoolean(ARG_SOFTWARE))
                COMMAND_ENHANCER -> setEnhancer(args.getString(ARG_PRESET) ?: ENHANCER_OFF)
                COMMAND_STATE -> Unit
            }
            val extras = Bundle().apply {
                putBoolean(ARG_SOFTWARE, softwareDecoder)
                putString(ARG_PRESET, enhancer)
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, extras))
        }
    }

    override fun onCreate() {
        super.onCreate()
        val player = buildPlayer()
        mediaSession = MediaSession.Builder(this, player)
            .setCallback(callback)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()
    }

    private fun buildPlayer(): ExoPlayer {
        val renderers = DefaultRenderersFactory(this)
            // A file the hardware decoder cannot handle still plays instead of failing.
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(if (softwareDecoder) softwareSelector else MediaCodecSelector.DEFAULT)
        return ExoPlayer.Builder(this, renderers)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    /**
     * Switches decoder by building a fresh player with the other codec selector and handing
     * the session over at the same position, so nothing is lost and the sound keeps going.
     */
    private fun setDecoder(useSoftware: Boolean) {
        val session = mediaSession ?: return
        if (useSoftware == softwareDecoder) return
        val previous = session.player as? ExoPlayer ?: return
        val items = (0 until previous.mediaItemCount).map { previous.getMediaItemAt(it) }
        val index = previous.currentMediaItemIndex
        val position = previous.currentPosition
        val playing = previous.playWhenReady
        val speed = previous.playbackParameters.speed
        val repeat = previous.repeatMode
        val shuffle = previous.shuffleModeEnabled

        softwareDecoder = useSoftware
        val fresh = buildPlayer()
        fresh.repeatMode = repeat
        fresh.shuffleModeEnabled = shuffle
        session.player = fresh
        if (items.isNotEmpty()) {
            fresh.setMediaItems(items, index, position)
            fresh.prepare()
        }
        fresh.setPlaybackSpeed(speed)
        fresh.playWhenReady = playing
        applyEnhancer(fresh)
        previous.release()
    }

    private fun setEnhancer(preset: String) {
        enhancer = preset
        val player = mediaSession?.player as? ExoPlayer ?: return
        applyEnhancer(player)
    }

    private fun applyEnhancer(player: ExoPlayer) {
        player.setVideoEffects(effectsFor(enhancer))
    }

    private fun effectsFor(preset: String): List<Effect> = when (preset) {
        ENHANCER_4K -> listOf(LanczosResample.scaleToFit(3840, 2160))
        ENHANCER_2K -> listOf(LanczosResample.scaleToFit(2560, 1440))
        ENHANCER_1080 -> listOf(LanczosResample.scaleToFit(1920, 1080))
        ENHANCER_VIVID -> listOf(
            RgbAdjustment.Builder().setRedScale(1.06f).setGreenScale(1.05f).setBlueScale(1.02f).build(),
        )
        ENHANCER_WARM -> listOf(
            RgbAdjustment.Builder().setRedScale(1.10f).setGreenScale(1.00f).setBlueScale(0.90f).build(),
        )
        ENHANCER_COOL -> listOf(
            RgbAdjustment.Builder().setRedScale(0.92f).setGreenScale(1.00f).setBlueScale(1.10f).build(),
        )
        else -> emptyList()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        /** The media id the player uses for a local video, so the session can rebuild it. */
        fun mediaItemFor(uri: String, title: String): MediaItem =
            MediaItem.Builder().setUri(uri).setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder().setTitle(title).build(),
            ).build()

        const val COMMAND_DECODER = "com.example.wasaeti.SET_DECODER"
        const val COMMAND_ENHANCER = "com.example.wasaeti.SET_ENHANCER"
        const val COMMAND_STATE = "com.example.wasaeti.GET_STATE"
        const val ARG_SOFTWARE = "software"
        const val ARG_PRESET = "preset"

        const val ENHANCER_OFF = "off"
        const val ENHANCER_4K = "4k"
        const val ENHANCER_2K = "2k"
        const val ENHANCER_1080 = "1080"
        const val ENHANCER_VIVID = "vivid"
        const val ENHANCER_WARM = "warm"
        const val ENHANCER_COOL = "cool"

        /** Picks a decoder that does the work in software, falling back to whatever exists. */
        private val softwareSelector = MediaCodecSelector { mimeType, secure, tunneling ->
            val all = runCatching {
                MediaCodecUtil.getDecoderInfos(mimeType, secure, tunneling)
            }.getOrDefault(emptyList())
            val software = all.filter { it.softwareOnly }
            if (software.isNotEmpty()) software else all
        }
    }
}
