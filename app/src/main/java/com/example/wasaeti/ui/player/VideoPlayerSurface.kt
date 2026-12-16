package com.example.wasaeti.ui.player

import android.app.Activity
import android.graphics.Bitmap
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.effect.LanczosResample
import androidx.media3.effect.RgbAdjustment
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.wasaeti.R
import kotlinx.coroutines.delay

/**
 * One video surface and one set of controls for every player in the app: the gallery player
 * and the vault player. It works with anything that implements Media3's [Player], so the
 * vault's own encrypted player and the media-session controller both fit, and a fix here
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
    autoRotate: Boolean = true,
    onSavePosition: (Long) -> Unit = {},
    onMinimize: (() -> Unit)? = null,
    onPip: (() -> Unit)? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onReady: (Player) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current

    var isPlaying by remember { mutableStateOf(false) }
    // The film's own width/height, so the chrome can stop where the picture stops and the
    // loading state can be drawn instead of a black void.
    var videoAspect by remember { mutableFloatStateOf(0f) }
    // Which edge rail his finger is on: 0 none, 1 brightness, 2 volume. The rails are not
    // on the screen unless this says so.
    var activeRail by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1f) }
    var locked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    // A tap on a locked picture says one calm line, then it goes away by itself.
    var lockHintVisible by remember { mutableStateOf(false) }
    // The orientation is set once per file, from the picture itself, not from the extension.
    var orientationSet by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(true) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    // The frame under the finger. The gallery player had one; the vault player showed a
    // time with no picture, which is exactly the "detached thumbnail" he described.
    var previewFrame by remember { mutableStateOf<Bitmap?>(null) }
    var previewLoader by remember { mutableStateOf<SeekPreviewLoader?>(null) }
    LaunchedEffect(player) {
        val uri = player?.currentMediaItem?.localConfiguration?.uri
        previewLoader?.release()
        previewLoader = uri?.let { runCatching { SeekPreviewLoader(context, it) }.getOrNull() }
    }
    LaunchedEffect(dragPosition) {
        val target = dragPosition
        if (target == null) {
            previewFrame = null
            return@LaunchedEffect
        }
        // A frame that cannot be decoded keeps the one already on screen: the bubble never
        // goes blank or stale from another file while he is still dragging.
        val next = previewLoader?.frameAt(target.toLong())
        if (next != null) previewFrame = next
    }
    DisposableEffect(Unit) {
        onDispose { previewLoader?.release() }
    }
    var error by remember { mutableStateOf(false) }
    // A new player is a fresh start: without this the error from the previous attempt stayed
    // on screen over the next one, which is how a working picture looked broken.
    LaunchedEffect(player) { error = false }
    var aspect by remember { mutableStateOf(PlayerAspect.FIT_H) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var enhancer by remember { mutableStateOf(ENHANCER_OFF) }
    var enhancerAll by remember { mutableStateOf(false) }
    var subtitleCount by remember { mutableIntStateOf(0) }
    // The file's own audio tracks, and the sheet that picks one. Both stay empty and hidden
    // for a file with a single track: no control that cannot do anything.
    var audioTracks by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var showAudioTracks by remember { mutableStateOf(false) }
    // Mirror flips the picture only; the chrome never mirrors.
    var mirror by remember { mutableStateOf(false) }
    // A-B repeat: two points inside the file, and the loop between them.
    var abStart by remember { mutableStateOf<Long?>(null) }
    var abEnd by remember { mutableStateOf<Long?>(null) }
    var resolution by remember { mutableStateOf("") }
    var sleepMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepLeft by remember { mutableIntStateOf(0) }
    // Pinch to zoom: the picture grows under two fingers, and while it is grown a single
    // finger moves it instead of scrubbing.
    val zoom = rememberVideoZoom()
    LaunchedEffect(player) { zoom.reset() }
    var brightness by remember { mutableFloatStateOf(readBrightnessValue(context)) }
    var volume by remember { mutableFloatStateOf(readVolumeValue(context)) }
    // Brightness belongs to the screen while the player is open and to the phone after it.
    DisposableEffect(Unit) {
        onDispose { restoreBrightness(context) }
    }

    // The sliders move continuously; the system is told once the finger settles instead of
    // on every frame, which was a binder call per frame on the main thread.
    LaunchedEffect(brightness) {
        delay(120)
        writeBrightnessValue(context, brightness)
    }
    LaunchedEffect(volume) {
        delay(120)
        writeVolumeValue(context, volume)
    }
    var showAspect by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showEnhancer by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showCustomSleep by remember { mutableStateOf(false) }
    var autoRotateOn by remember { mutableStateOf(PlayerPrefs.autoRotate(context)) }
    var backgroundOn by remember { mutableStateOf(PlayerPrefs.backgroundPlayback(context)) }

    // The background switch has to mean something: with it off, leaving the app pauses the
    // picture instead of letting it play on behind the home screen.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        if (!PlayerPrefs.backgroundPlayback(context)) player?.pause()
    }

    DisposableEffect(player) {
        val active = player ?: return@DisposableEffect onDispose { }
        orientationSet = false
        // A player that is already playing (he comes back to a session that never stopped)
        // does not send a format event, so the screen stayed portrait with a landscape film
        // and the chrome sat over the black bars. The size is read here as well.
        applyOrientationFromSize(context, active.videoSize, autoRotateOn)
        if (active.videoSize.height > 0) orientationSet = true
        if (active.videoSize.height > 0) {
            videoAspect = active.videoSize.width.toFloat() / active.videoSize.height.toFloat()
        }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) onSavePosition(active.currentPosition)
            }

            override fun onPlayerError(playbackError: androidx.media3.common.PlaybackException) {
                error = true
            }

            override fun onMediaItemTransition(
                mediaItem: androidx.media3.common.MediaItem?,
                reason: Int,
            ) {
                // A different film has a different shape: let it decide its own orientation.
                orientationSet = false
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.height > 0) {
                    videoAspect = videoSize.width.toFloat() / videoSize.height.toFloat()
                }
                if (videoSize.height > 0 && !orientationSet) {
                    orientationSet = true
                    applyOrientationFromSize(context, videoSize, autoRotateOn)
                }
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                subtitleCount = tracks.groups.count { it.type == C.TRACK_TYPE_TEXT }
                audioTracks = readAudioTracks(tracks)
                val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
                val video = videoGroups.firstOrNull()
                if (video != null && video.length > 0) {
                    val format = video.getTrackFormat(0)
                    // A quality chip only when this file really carries more than one: one
                    // track means no quality control at all, never a fake list.
                    val moreThanOne = videoGroups.size > 1 || videoGroups.sumOf { it.length } > 1
                    resolution = if (!moreThanOne) {
                        ""
                    } else {
                        when {
                            format.height >= 2000 -> "4K"
                            format.height >= 1400 -> "2K"
                            format.height >= 1000 -> "FHD"
                            format.height >= 700 -> "HD"
                            format.height > 0 -> "${format.height}p"
                            else -> ""
                        }
                    }
                    if (!orientationSet) {
                        orientationSet = true
                        applyVideoOrientation(context, format, autoRotateOn)
                    }
                }
            }
        }
        active.addListener(listener)
        onReady(active)
        if (startPositionMs > 0L) active.seekTo(startPositionMs)
        // The video's own shape decides how it is shown; the phone's rotation setting
        // decides which way up. This used to run unconditionally and wipe the landscape
        // request that had just been made, which is why a wide film stayed in portrait.
        if (!orientationSet) {
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            onSavePosition(active.currentPosition)
            active.removeListener(listener)
            // The phone goes back to its own orientation setting on the way out.
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(player) {
        val active = player ?: return@LaunchedEffect
        while (true) {
            if (active.isPlaying) {
                // Only the second that is actually showing is written to state: updating on
                // every poll recomposed the whole screen several times a second.
                val next = active.currentPosition
                val a = abStart
                val b = abEnd
                if (a != null && b != null && next >= b) active.seekTo(a)
                if (next / 1000L != positionMs / 1000L) positionMs = next
                val total = active.duration.coerceAtLeast(0L)
                if (total != durationMs) durationMs = total
            }
            delay(250)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, dragPosition, locked) {
        if (controlsVisible && isPlaying && dragPosition == null && !locked) {
            delay(3_500)
            controlsVisible = false
        }
    }

    LaunchedEffect(sleepMinutes) {
        val minutes = sleepMinutes
        if (minutes == null || minutes <= 0) {
            sleepLeft = 0
            return@LaunchedEffect
        }
        sleepLeft = minutes
        while (sleepLeft > 0) {
            delay(60_000)
            sleepLeft -= 1
        }
        player?.pause()
        sleepMinutes = null
    }

    LaunchedEffect(fullscreen) { applyFullscreen(context, view, fullscreen) }

    DisposableEffect(Unit) {
        onDispose {
            applyFullscreen(context, view, true)
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (player != null) {
                AndroidView(
                    factory = { ctx ->
                        (android.view.LayoutInflater.from(ctx)
                            .inflate(R.layout.view_player, null, false) as PlayerView).apply {
                            this.player = player
                            useController = false
                            keepScreenOn = true
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                        }
                    },
                    update = { view -> view.player = player; view.resizeMode = resizeMode },
                    onRelease = { view -> view.player = null },
                    modifier = surfaceModifier(aspect)
                        .graphicsLayer { scaleX = if (mirror) -1f else 1f }
                        .videoZoom(zoom),
                )
            }
        }

        // While there is no picture yet the screen used to be a black void with the chrome
        // floating in it. A film that has not loaded says so.
        if (player == null || videoAspect == 0f) {
            androidx.compose.material3.CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp),
            )
        }

        PlayerGestureLayer(
            enabled = !locked,
            currentPositionMs = positionMs,
            durationMs = durationMs,
            isPlaying = isPlaying,
            zoomed = zoom.zoomed,
            onTap = { if (!locked) controlsVisible = !controlsVisible },
            onTogglePlay = { player?.let { if (it.isPlaying) it.pause() else it.play() } },
            onSeekPreview = { dragPosition = it.toFloat() },
            onSeekCommit = { target ->
                dragPosition = null
                player?.seekTo(target)
                positionMs = target
            },
            onSeekCancel = { dragPosition = null },
            onPan = { dx, dy -> zoom.panBy(dx, dy) },
            onZoom = { factor, dx, dy -> zoom.zoomBy(factor, dx, dy) },
            onBrightnessLevel = { value -> brightness = value; activeRail = 1 },
            onVolumeLevel = { value -> volume = value; activeRail = 2 },
        )

        // Locked, nothing is drawn until he taps the picture.
        LaunchedEffect(locked, lockHintVisible) {
            if (locked && lockHintVisible) {
                kotlinx.coroutines.delay(3000)
                lockHintVisible = false
            }
        }
        if (locked) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { lockHintVisible = !lockHintVisible }
                    },
            )
        }

        AnimatedVisibility(
            visible = controlsVisible || (locked && lockHintVisible),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            ProPlayerControls(
                title = title,
                videoAspect = videoAspect,
                activeRail = activeRail,
                resolutionLabel = resolution,
                onQuality = { showMenu = true },
                isPlaying = isPlaying,
                locked = locked,
                lockedHintVisible = lockHintVisible,
                positionMs = positionMs,
                durationMs = durationMs,
                brightness = brightness,
                volume = volume,
                onBrightness = { value -> brightness = value },
                onVolume = { value -> volume = value },
                scrubPreview = dragPosition?.let { ScrubPreview(previewFrame, it.toLong()) },
                dragging = dragPosition != null,
                speed = speed,
                aspect = aspect,
                fullscreen = fullscreen,
                subtitleTracks = subtitleCount,
                hasPrevious = onPrevious != null,
                hasNext = onNext != null,
                sleepLabel = when {
                    sleepMinutes == null -> null
                    sleepMinutes == SLEEP_END_OF_VIDEO -> stringResource(R.string.player_sleep_end)
                    else -> stringResource(R.string.music_sleep_left, sleepLeft.coerceAtLeast(0))
                },
                onBack = onBack,
                onTogglePlay = {
                    player?.let { if (it.isPlaying) it.pause() else it.play() }
                },
                onBack10 = { player?.seekTo((player.currentPosition - seekStepMs).coerceAtLeast(0L)) },
                onForward10 = {
                    val limit = if (durationMs > 0) durationMs else Long.MAX_VALUE
                    player?.seekTo((player.currentPosition + seekStepMs).coerceAtMost(limit))
                },
                onPrevious = { onPrevious?.invoke() },
                onNext = { onNext?.invoke() },
                onSpeed = {
                    speed = nextSpeedValue(speed)
                    player?.setPlaybackSpeed(speed)
                },
                onLock = { locked = true; controlsVisible = false; lockHintVisible = false },
                onUnlock = { locked = false; controlsVisible = true; lockHintVisible = false },
                onAspect = { showAspect = true },
                onMenu = { showMenu = true },
                onQueue = { showMenu = true },
                onSubtitles = { cycleTextTracks(player) },
                onRotate = {
                    val activity = context as? Activity ?: return@ProPlayerControls
                    activity.requestedOrientation =
                        if (activity.resources.configuration.orientation ==
                            android.content.res.Configuration.ORIENTATION_LANDSCAPE
                        ) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                },
                onFullscreen = { fullscreen = !fullscreen },
                onFloat = { onMinimize?.invoke() },
                onSeekStart = { },
                onSeek = { fraction -> dragPosition = fraction * durationMs },
                onSeekFinished = {
                    dragPosition?.let { player?.seekTo(it.toLong()) }
                    dragPosition = null
                },
            )
        }

        if (showAspect) {
            AspectSheet(
                selected = aspect,
                softwareDecoder = false,
                // The vault plays through its own encrypted source, so the decoder is
                // fixed there; the row is hidden instead of shown doing nothing.
                showDecoder = false,
                onSelect = { option ->
                    aspect = option
                    resizeMode = option.resizeMode
                    showAspect = false
                },
                onDecoder = { showAspect = false },
                onDismiss = { showAspect = false },
            )
        }

        if (showSleep) {
            SleepSheet(
                sleepMinutes = sleepMinutes,
                volume = volume,
                brightness = brightness,
                onSleep = { sleepMinutes = it; showSleep = false },
                onCustom = { showSleep = false; showCustomSleep = true },
                onVolume = {
                    volume = it
                    player?.volume = it
                },
                onBrightness = {
                    brightness = it
                    writeBrightnessValue(context, it)
                },
                onDismiss = { showSleep = false },
            )
        }

        if (showEnhancer) {
            EnhancerSheet(
                preset = enhancer,
                applyToAll = enhancerAll,
                onPreset = { preset ->
                    enhancer = preset
                    (player as? ExoPlayer)?.setVideoEffects(effectsForPreset(preset))
                },
                onApplyToAll = { enhancerAll = it },
                onDismiss = { showEnhancer = false },
            )
        }

        if (showMenu) {
            if (showAudioTracks) {
                AudioTrackSheet(
                    tracks = audioTracks,
                    selected = audioTracks.indexOfFirst { it.group.isTrackSelected(it.index) },
                    onPick = { index ->
                        val option = audioTracks.getOrNull(index)
                        val active = player
                        if (option != null && active != null) {
                            active.trackSelectionParameters = active.trackSelectionParameters
                                .buildUpon()
                                .setOverrideForType(
                                    androidx.media3.common.TrackSelectionOverride(
                                        option.group.mediaTrackGroup,
                                        option.index,
                                    ),
                                )
                                .build()
                        }
                        showAudioTracks = false
                    },
                    onDismiss = { showAudioTracks = false },
                )
            }
            MoreSheet(
                isFavourite = false,
                hasSubtitles = subtitleCount > 0,
                autoRotate = autoRotateOn,
                onAutoRotate = {
                    autoRotateOn = !autoRotateOn
                    PlayerPrefs.setAutoRotate(context, autoRotateOn)
                },
                background = backgroundOn,
                onBackground = {
                    backgroundOn = !backgroundOn
                    PlayerPrefs.setBackgroundPlayback(context, backgroundOn)
                },
                onFavourite = null,
                mirror = mirror,
                onMirror = { mirror = !mirror; showMenu = false },
                abRepeat = abEnd != null,
                onAbRepeat = {
                    val now = player?.currentPosition ?: 0L
                    val start = abStart
                    when {
                        start == null -> abStart = now
                        abEnd == null && now > start -> abEnd = now
                        else -> { abStart = null; abEnd = null }
                    }
                    showMenu = false
                },
                onAudioTracks = if (audioTracks.size > 1) {
                    { showAudioTracks = true; showMenu = false }
                } else {
                    null
                },
                onSubtitles = { cycleTextTracks(player); showMenu = false },
                onQueue = null,
                onSleep = { showSleep = true },
                onEnhancer = { showEnhancer = true },
                onPip = onPip,
                onFloat = onMinimize?.let { minimize ->
                    { showMenu = false; minimize() }
                },
                onDismiss = { showMenu = false },
            )
        }

        if (showCustomSleep) {
            var minutes by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showCustomSleep = false },
                title = { Text(text = stringResource(R.string.player_sleep_custom_title)) },
                text = {
                    androidx.compose.material3.OutlinedTextField(
                        value = minutes,
                        onValueChange = { typed -> minutes = typed.filter { it.isDigit() }.take(3) },
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val value = minutes.toIntOrNull()
                        if (value != null && value > 0) sleepMinutes = value
                        showCustomSleep = false
                    }) { Text(text = stringResource(R.string.player_on)) }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomSleep = false }) {
                        Text(text = stringResource(R.string.close))
                    }
                },
            )
        }

        if (error) {
            Text(
                text = stringResource(R.string.player_error),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            )
        }
    }
}

/**
 * The picture's own shape decides which way up the player opens. The track's rotation
 * metadata is folded in, so a file recorded sideways still opens the right way up, and a
 * portrait clip opens portrait instead of being stretched across a landscape screen.
 */
/**
 * Turns the phone to match the film, from the size the player reports. Wide film goes
 * landscape, tall film goes portrait, and a film with no size yet decides nothing.
 */
private fun applyOrientationFromSize(
    context: android.content.Context,
    size: androidx.media3.common.VideoSize,
    autoRotate: Boolean,
) {
    val activity = context as? Activity ?: return
    if (!autoRotate) return
    if (size.width <= 0 || size.height <= 0) return
    activity.requestedOrientation = if (size.height > size.width) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    } else {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
    // His 3:01am rule: the film's own shape decides how it opens, and after that the phone
    // is his again. Once the turn has had time to happen the request is released, so
    // rotating it back by hand is respected instead of being overruled.
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
        {
            if ((activity as? Activity)?.requestedOrientation !=
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        },
        1500L,
    )
}

private fun applyVideoOrientation(
    context: android.content.Context,
    format: androidx.media3.common.Format,
    autoRotate: Boolean,
) {
    val activity = context as? Activity ?: return
    if (!autoRotate) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        return
    }
    val turned = format.rotationDegrees % 180 != 0
    val width = if (turned) format.height else format.width
    val height = if (turned) format.width else format.height
    if (width <= 0 || height <= 0) return
    activity.requestedOrientation = if (height > width) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    } else {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
}

private fun surfaceModifier(aspect: PlayerAspect): Modifier = when {
    aspect.ratio != null -> Modifier.fillMaxWidth().aspectRatio(aspect.ratio)
    aspect.fillHeight -> Modifier.fillMaxHeight()
    else -> Modifier.fillMaxSize()
}

private fun nextSpeedValue(current: Float): Float {
    val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    val index = speeds.indexOf(current)
    return speeds[(index + 1) % speeds.size]
}

private fun cycleTextTracks(player: Player?) {
    val active = player ?: return
    val groups = active.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    if (groups.isEmpty()) return
    val current = active.trackSelectionParameters.overrides.keys
        .firstOrNull { key -> groups.any { it.mediaTrackGroup == key } }
    val index = groups.indexOfFirst { it.mediaTrackGroup == current }
    val next = if (index + 1 >= groups.size) -1 else index + 1
    val parameters = active.trackSelectionParameters
        .buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, next < 0)
    if (next >= 0) {
        parameters.setOverrideForType(
            androidx.media3.common.TrackSelectionOverride(groups[next].mediaTrackGroup, 0),
        )
    }
    active.trackSelectionParameters = parameters.build()
}

private fun effectsForPreset(preset: String): List<androidx.media3.common.Effect> = when (preset) {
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

internal fun readBrightnessValue(context: Context): Float {
    val activity = context as? Activity ?: return 0.5f
    val value = activity.window?.attributes?.screenBrightness ?: -1f
    return if (value < 0f) 0.5f else value.coerceIn(0.01f, 1f)
}

/** Back to the phone's own setting, so leaving the player does not leave it dimmed. */
internal fun restoreBrightness(context: Context) {
    val activity = context as? Activity ?: return
    runCatching {
        val attributes = activity.window.attributes
        attributes.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        activity.window.attributes = attributes
    }
}

internal fun readVolumeValue(context: Context): Float {
    val manager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        ?: return 0.5f
    val max = manager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    return (manager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / max)
        .coerceIn(0f, 1f)
}

internal fun writeVolumeValue(context: Context, value: Float) {
    val manager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        ?: return
    val max = manager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    runCatching {
        manager.setStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            (value.coerceIn(0f, 1f) * max).toInt(),
            0,
        )
    }
}

internal fun writeBrightnessValue(context: Context, value: Float) {
    val activity = context as? Activity ?: return
    runCatching {
        val attributes = activity.window.attributes
        attributes.screenBrightness = value.coerceIn(0.01f, 1f)
        activity.window.attributes = attributes
    }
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
