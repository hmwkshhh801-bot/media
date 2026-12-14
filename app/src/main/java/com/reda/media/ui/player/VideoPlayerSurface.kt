package com.reda.media.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.reda.media.R
import com.reda.media.ui.components.formatDuration
import kotlinx.coroutines.delay

/**
 * One video surface and one set of controls, used by every video player in the app: the normal
 * player's vault twin and the vault player. It works with anything that implements Media3's
 * [Player], so a media-session controller and the vault's own player both fit, and a fix here
 * reaches all of them.
 */
@Composable
fun VideoPlayerSurface(
    player: Player?,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    startPositionMs: Long = 0L,
    seekStepMs: Long = 10_000L,
    onSavePosition: (Long) -> Unit = {},
    onMinimize: (() -> Unit)? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onReady: (Player) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1f) }
    var locked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(true) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var subtitleCount by remember { mutableStateOf(0) }
    var subtitleIndex by remember { mutableStateOf(-1) }
    var playerView by remember { mutableStateOf<PlayerView?>(null) }

    DisposableEffect(player) {
        val active = player ?: return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) onSavePosition(active.currentPosition)
            }

            override fun onPlayerError(playbackError: androidx.media3.common.PlaybackException) {
                error = true
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                subtitleCount = tracks.groups.count { it.type == C.TRACK_TYPE_TEXT }
            }
        }
        active.addListener(listener)
        onReady(active)
        if (startPositionMs > 0L) active.seekTo(startPositionMs)
        subtitleCount = active.currentTracks.groups.count { it.type == C.TRACK_TYPE_TEXT }
        onDispose {
            onSavePosition(active.currentPosition)
            active.removeListener(listener)
        }
    }

    LaunchedEffect(player) {
        val active = player ?: return@LaunchedEffect
        while (true) {
            if (active.isPlaying) {
                positionMs = active.currentPosition
                durationMs = active.duration.coerceAtLeast(0L)
            }
            delay(500)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, dragPosition, locked) {
        if (controlsVisible && isPlaying && dragPosition == null && !locked) {
            delay(3_500)
            controlsVisible = false
        }
    }

    LaunchedEffect(fullscreen) { applyFullscreen(context, view, fullscreen) }

    DisposableEffect(Unit) {
        onDispose {
            applyFullscreen(context, view, true)
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    (android.view.LayoutInflater.from(ctx)
                        .inflate(R.layout.view_player, null, false) as PlayerView).apply {
                        this.player = player
                        useController = false
                        keepScreenOn = true
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        playerView = this
                    }
                },
                update = { view ->
                    view.player = player
                    view.resizeMode = resizeMode
                },
                onRelease = { view ->
                    view.player = null
                    if (playerView === view) playerView = null
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        PlayerGestureLayer(
            enabled = !locked,
            seekStepMs = seekStepMs,
            currentPositionMs = positionMs,
            durationMs = durationMs,
            onTap = { if (!locked) controlsVisible = !controlsVisible },
            onSeekPreview = { dragPosition = it.toFloat() },
            onSeekCommit = { target ->
                dragPosition = null
                player?.seekTo(target)
                positionMs = target
            },
            onSeekCancel = { dragPosition = null },
        )

        if (locked) {
            IconButton(
                onClick = {
                    locked = false
                    controlsVisible = true
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = stringResource(R.string.player_unlock),
                    tint = Color.White,
                )
            }
        }

        if (controlsVisible && !locked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onMinimize != null) {
                        IconButton(onClick = onMinimize) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.vault_pip),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = { locked = true }) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.player_lock),
                            tint = Color.White,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (onPrevious != null) {
                        IconButton(onClick = onPrevious) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = stringResource(R.string.player_previous),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = {
                        player?.let { it.seekTo((it.currentPosition - seekStepMs).coerceAtLeast(0L)) }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = stringResource(R.string.player_back_10),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .pointerInput(player) {
                                detectTapGestures {
                                    player?.let { it ->
                                        if (it.isPlaying) it.pause() else it.play()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.player_pause else R.string.cd_play,
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    IconButton(onClick = {
                        player?.let {
                            val limit = if (durationMs > 0) durationMs else Long.MAX_VALUE
                            it.seekTo((it.currentPosition + seekStepMs).coerceAtMost(limit))
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = stringResource(R.string.player_forward_10),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    if (onNext != null) {
                        IconButton(onClick = onNext) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = stringResource(R.string.player_next),
                                tint = Color.White,
                            )
                        }
                    }
                }

                Column {
                    if (error) {
                        Text(
                            text = stringResource(R.string.player_error),
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatDuration((dragPosition ?: positionMs.toFloat()).toLong()),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Slider(
                            value = if (durationMs > 0) {
                                ((dragPosition ?: positionMs.toFloat()) / durationMs).coerceIn(0f, 1f)
                            } else {
                                0f
                            },
                            onValueChange = { fraction ->
                                dragPosition = (fraction * durationMs)
                            },
                            onValueChangeFinished = {
                                dragPosition?.let { player?.seekTo(it.toLong()) }
                                dragPosition = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                            ),
                        )
                        Text(
                            text = formatDuration(durationMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SpeedChip(speed = speed, onSpeed = {
                            speed = nextSpeed(speed)
                            player?.setPlaybackSpeed(speed)
                        })
                        if (subtitleCount > 0) {
                            IconButton(onClick = {
                                val active = player ?: return@IconButton
                                val groups = active.currentTracks.groups
                                    .filter { it.type == C.TRACK_TYPE_TEXT }
                                if (groups.isEmpty()) return@IconButton
                                val next = if (subtitleIndex + 1 >= groups.size) -1 else subtitleIndex + 1
                                subtitleIndex = next
                                val parameters = active.trackSelectionParameters
                                    .buildUpon()
                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, next < 0)
                                if (next >= 0) {
                                    parameters.setOverrideForType(
                                        TrackSelectionOverride(
                                            groups[next].mediaTrackGroup,
                                            0,
                                        ),
                                    )
                                }
                                active.trackSelectionParameters = parameters.build()
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Subtitles,
                                    contentDescription = stringResource(R.string.player_subtitles),
                                    tint = if (subtitleIndex >= 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White
                                    },
                                )
                            }
                        }
                        IconButton(onClick = {
                            resizeMode = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT ->
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL
                                AspectRatioFrameLayout.RESIZE_MODE_FILL ->
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                            playerView?.resizeMode = resizeMode
                        }) {
                            Icon(
                                imageVector = Icons.Filled.AspectRatio,
                                contentDescription = stringResource(R.string.player_aspect),
                                tint = Color.White,
                            )
                        }
                        Box(modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val activity = context as? Activity ?: return@IconButton
                            activity.requestedOrientation =
                                if (activity.resources.configuration.orientation ==
                                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                ) {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                        }) {
                            Icon(
                                imageVector = Icons.Filled.ScreenRotation,
                                contentDescription = stringResource(R.string.player_orientation),
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = { fullscreen = !fullscreen }) {
                            Icon(
                                imageVector = if (fullscreen) {
                                    Icons.Filled.FullscreenExit
                                } else {
                                    Icons.Filled.Fullscreen
                                },
                                contentDescription = stringResource(R.string.player_fullscreen),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedChip(speed: Float, onSpeed: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.18f),
        onClick = onSpeed,
    ) {
        Text(
            text = if (speed == 1f) "1x" else "${speed}x",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private fun nextSpeed(current: Float): Float {
    val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    val index = speeds.indexOf(current)
    return speeds[(index + 1) % speeds.size]
}

/** Hides the bars in fullscreen and puts them back on exit. */
internal fun applyFullscreen(context: Context, view: android.view.View, fullscreen: Boolean) {
    val window = (context as? Activity)?.window ?: return
    WindowCompat.setDecorFitsSystemWindows(window, !fullscreen)
    val controller = WindowInsetsControllerCompat(window, view)
    if (fullscreen) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}
