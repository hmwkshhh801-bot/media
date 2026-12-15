package com.example.wasaeti.ui.screens.video

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.wasaeti.ui.components.rememberGuardedBack
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.core.content.ContextCompat
import android.content.ComponentName
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.ui.PlayerView
import com.example.wasaeti.R
import com.example.wasaeti.ui.player.PlayerGestureLayer
import com.example.wasaeti.ui.player.rememberVideoZoom
import com.example.wasaeti.ui.player.videoZoom
import com.example.wasaeti.ui.player.PlayerAspect
import com.example.wasaeti.ui.player.ProPlayerControls
import com.example.wasaeti.ui.player.ScrubPreview
import com.example.wasaeti.ui.player.AspectSheet
import com.example.wasaeti.ui.player.SleepSheet
import com.example.wasaeti.ui.player.EnhancerSheet
import com.example.wasaeti.ui.player.MoreSheet
import com.example.wasaeti.ui.player.ENHANCER_OFF
import com.example.wasaeti.ui.player.SLEEP_END_OF_VIDEO
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.ui.components.formatDuration
import com.example.wasaeti.ui.player.AspectRatioOption
import com.example.wasaeti.ui.player.AspectRatioSheet
import com.example.wasaeti.ui.player.SeekPreviewLoader
import com.example.wasaeti.ui.player.AudioTrackOption
import com.example.wasaeti.ui.player.AudioTrackSheet
import com.example.wasaeti.ui.player.readAudioTracks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * Full screen player. The picture is drawn by Media3, the controls are drawn here so
 * they match the app: tap to show, they fade after a few seconds, and every button does
 * its job. Seeking shows a live frame from the target scene above the bar.
 */
@Composable
fun VideoPlayerScreen(
    onBack: () -> Unit,
    onOpenVideo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VideoPlayerViewModel = hiltViewModel(),
) {
    val guardedBack = rememberGuardedBack(onBack)
    val context = LocalContext.current
    val view = LocalView.current
    val video by viewModel.video.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val startPosition by viewModel.startPosition.collectAsStateWithLifecycle()
    val neighbours by viewModel.neighbours.collectAsStateWithLifecycle()
    val missing by viewModel.missing.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()

    // One shared connection to the playback session for the whole app. Opening this
    // screen used to connect a fresh controller and drop it on the way out, which is a
    // large part of the stall he saw when moving between sections with a video open.
    val mediaController = com.example.wasaeti.playback.rememberMediaController()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    // Pinch to zoom, the same one the vault player uses: two fingers grow the picture and
    // one finger then moves it instead of scrubbing.
    val zoom = rememberVideoZoom()
    LaunchedEffect(video) { zoom.reset() }
    var speed by remember { mutableStateOf(1f) }
    var volume by remember { mutableStateOf(1f) }
    var locked by remember { mutableStateOf(false) }
    // A tap on a locked picture says one calm line, then it goes away by itself.
    var lockHintVisible by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var aspect by remember { mutableStateOf(PlayerAspect.FIT_H) }
    var softwareDecoder by remember { mutableStateOf(false) }
    var enhancer by remember { mutableStateOf(ENHANCER_OFF) }
    var enhancerAll by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepLeft by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableFloatStateOf(readScreenBrightness(context)) }
    var showSleep by remember { mutableStateOf(false) }
    var showEnhancer by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showCustomSleep by remember { mutableStateOf(false) }
    var showFloatPrompt by remember { mutableStateOf(false) }
    var autoRotate by remember { mutableStateOf(com.example.wasaeti.ui.player.PlayerPrefs.autoRotate(context)) }
    var backgroundPlayback by remember {
        mutableStateOf(com.example.wasaeti.ui.player.PlayerPrefs.backgroundPlayback(context))
    }

    // The orientation comes from the file's own real dimensions, read while the screen is
    // still being built, so the picture is never laid out in the wrong shape first and then
    // flipped under him. A file the player cannot measure falls back to the phone's own
    // rotation, and a file that reports its size later still corrects it below.
    val fileOrientation = remember(video?.id) {
        readFileOrientation(context, video?.uri)
    }
    LaunchedEffect(fileOrientation) {
        val activity = context as? Activity ?: return@LaunchedEffect
        if (orientation != OrientationMode.AUTO) return@LaunchedEffect
        activity.requestedOrientation = fileOrientation
    }

    // The floating window needs the draw-over-other-apps permission; the player asks for
    // it once and then remembers the answer the system keeps.
    fun openFloating() {
        if (!com.example.wasaeti.playback.FloatingPlayer.canShow(context)) {
            showFloatPrompt = true
            return
        }
        // Only leave the player once the small window is really on screen. Leaving first
        // was the black screen he described: the window failed and nothing was left to show.
        val shown = runCatching {
            com.example.wasaeti.playback.FloatingPlayer.show(context)
            com.example.wasaeti.playback.FloatingPlayer.showing()
        }.getOrDefault(false)
        if (shown) {
            guardedBack()
        } else {
            showFloatPrompt = true
        }
    }
    var showAspectSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(true) }
    var orientation by remember { mutableStateOf(OrientationMode.AUTO) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    var previewFrame by remember { mutableStateOf<Bitmap?>(null) }
    var videoTracks by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var audioTracks by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var showAudioTracks by remember { mutableStateOf(false) }
    var mirror by remember { mutableStateOf(false) }
    var abStart by remember { mutableStateOf<Long?>(null) }
    var abEnd by remember { mutableStateOf<Long?>(null) }
    // The height the player itself reports, so the quality chip tells the truth about the
    // file that is open even when MediaStore has no size for it.
    var playedHeight by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    var playbackEnded by remember { mutableStateOf(false) }

    // The two sliders over the picture, reading the phone's real values on the way in.
    var screenBrightness by remember {
        mutableFloatStateOf(com.example.wasaeti.ui.player.readBrightnessValue(context))
    }
    var mediaVolume by remember {
        mutableFloatStateOf(com.example.wasaeti.ui.player.readVolumeValue(context))
    }
    DisposableEffect(Unit) {
        // The phone's own brightness comes back when the player closes.
        onDispose { com.example.wasaeti.ui.player.restoreBrightness(context) }
    }
    // Written once the drag settles, not on every frame.
    LaunchedEffect(screenBrightness) {
        kotlinx.coroutines.delay(120)
        com.example.wasaeti.ui.player.writeBrightnessValue(context, screenBrightness)
    }
    LaunchedEffect(mediaVolume) {
        kotlinx.coroutines.delay(120)
        com.example.wasaeti.ui.player.writeVolumeValue(context, mediaVolume)
    }

    val previewLoader = remember(video?.uri) { video?.let { SeekPreviewLoader(context, it.uri) } }
    DisposableEffect(previewLoader) { onDispose { previewLoader?.release() } }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> if (result.resultCode == Activity.RESULT_OK) guardedBack() }

    DisposableEffect(mediaController) {
        val player = mediaController ?: return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) viewModel.savePlaybackPosition((mediaController?.currentPosition ?: 0L))
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.height > 0) playedHeight = videoSize.height
                // The video's own shape decides the orientation: a portrait file opens
                // portrait and a landscape one opens landscape, whatever way the phone is
                // being held. The phone's setting comes back when the player closes.
                val activity = context as? Activity
                if (activity != null && videoSize.width > 0 && videoSize.height > 0) {
                    activity.requestedOrientation = if (videoSize.width > videoSize.height) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                videoTracks = readVideoTracks(tracks)
                audioTracks = readAudioTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                // Name the real reason instead of a generic failure: a file whose format
                // this phone cannot open says which format it is.
                val format = video?.name?.substringAfterLast('.', "").orEmpty().uppercase()
                val unsupported = error.errorCode ==
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED
                errorMessage = if (unsupported && format.isNotEmpty()) {
                    context.getString(R.string.player_unsupported_format) + " (" + format + ")"
                } else {
                    context.getString(R.string.player_error)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playbackEnded = true
            }
        }
        player.addListener(listener)
        onDispose {
            // Leaving the video hands the orientation back to the phone.
            (context as? Activity)?.requestedOrientation =
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            viewModel.savePlaybackPosition(player.currentPosition)
            player.removeListener(listener)
            // Leaving closes the video: the picture and the sound stop with it, unless he
            // turned background playback on himself. Read at the moment he leaves.
            if (!com.example.wasaeti.ui.player.PlayerPrefs.backgroundPlayback(context)) {
                // Stop the picture and the sound, but keep the item in the player: clearing
                // it left the next screen with an empty player and nothing to draw, which is
                // the black screen he saw after using the player's own actions.
                runCatching {
                    player.pause()
                    player.stop()
                }
            }
        }
    }

    LaunchedEffect(video?.id, startPosition, mediaController) {
        val item = video ?: return@LaunchedEffect
        val player = mediaController ?: return@LaunchedEffect
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        if (startPosition > 0L) player.seekTo(startPosition)
        player.playWhenReady = true
    }

    LaunchedEffect(mediaController) {
        val player = mediaController ?: return@LaunchedEffect
        while (true) {
            if (player.isPlaying) {
                // Only the second that is showing goes into state, so the screen is not
                // recomposed twice a second while he is just watching.
                val next = player.currentPosition
                val a = abStart
                val b = abEnd
                if (a != null && b != null && next >= b) player.seekTo(a)
                if (next / 1000L != positionMs / 1000L) positionMs = next
                val total = player.duration.coerceAtLeast(0L)
                if (total != durationMs) durationMs = total
            }
            delay(250)
        }
    }

    // The sleep timer counts down and then pauses, so a film never plays on all night.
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
        mediaController?.pause()
        sleepMinutes = null
    }

    // A finished file hands over to the next one in the folder, so watching does not stop.
    LaunchedEffect(playbackEnded, neighbours) {
        if (!playbackEnded) return@LaunchedEffect
        playbackEnded = false
        neighbours.nextId?.let(onOpenVideo)
    }

    LaunchedEffect(mediaController) {
        val player = mediaController ?: return@LaunchedEffect
        while (true) {
            delay(5_000)
            if (player.isPlaying) viewModel.savePlaybackPosition(player.currentPosition)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, dragPosition, locked) {
        if (controlsVisible && isPlaying && dragPosition == null && !locked) {
            delay(3_500)
            controlsVisible = false
        }
    }

    // Decoding a frame is slow, so it happens off the main thread and only after the finger
    // has settled for a moment; otherwise scrubbing stutters.
    LaunchedEffect(dragPosition) {
        val target = dragPosition
        if (target == null) {
            previewFrame = null
            return@LaunchedEffect
        }
        delay(45)
        val next = withContext(Dispatchers.Default) {
            previewLoader?.frameAt(target.toLong())
        }
        // A frame that cannot be decoded keeps the one already on screen: the bubble never
        // goes blank while he is still dragging.
        if (next != null) previewFrame = next
    }

    LaunchedEffect(fullscreen) { applySystemBars(context, view, !fullscreen) }

    // Upright, the design keeps the picture in a 16:9 box at the top and puts the tools
    // under it; sideways, the picture keeps the whole screen.
    // There is no portrait detail page any more: opening a video is the player, the whole
    // screen, in the file's own orientation. Every tool that page carried is in the player's
    // own menu or chrome, so nothing is lost by removing it.
    var repeatMode by remember { mutableStateOf(androidx.media3.common.Player.REPEAT_MODE_OFF) }
    var screenshotSaved by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    // The snapshot is a real file in the gallery, so the screen says so or says it failed.
    LaunchedEffect(screenshotSaved) {
        val saved = screenshotSaved ?: return@LaunchedEffect
        android.widget.Toast.makeText(
            context,
            context.getString(
                if (saved) R.string.player_screenshot_saved else R.string.player_screenshot_failed,
            ),
            android.widget.Toast.LENGTH_SHORT,
        ).show()
        screenshotSaved = null
    }

    DisposableEffect(Unit) {
        onDispose {
            applySystemBars(context, view, true)
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { ctx ->
                    // Inflated from a layout that asks for a texture surface: a plain
                    // SurfaceView is its own window and can show over other screens
                    // while a route changes.
                    (android.view.LayoutInflater.from(ctx)
                        .inflate(R.layout.view_player, null, false) as PlayerView).apply {
                        player = mediaController
                        useController = false
                        keepScreenOn = true
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        resizeMode = aspect.resizeMode
                    }
                },
                onRelease = { view -> view.player = null },
                update = { playerView ->
                    playerView.player = mediaController
                    playerView.resizeMode = aspect.resizeMode
                },
                modifier = frameModifier(aspect, video)
                    .graphicsLayer { scaleX = if (mirror) -1f else 1f }
                    .videoZoom(zoom),
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
        PlayerGestureLayer(
            enabled = !locked,
            currentPositionMs = positionMs,
            durationMs = durationMs,
            isPlaying = isPlaying,
            zoomed = zoom.zoomed,
            onTap = { if (!locked) controlsVisible = !controlsVisible },
            onTogglePlay = {
                mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
            },
            onSeekPreview = { dragPosition = it.toFloat() },
            onSeekCommit = { target ->
                dragPosition = null
                mediaController?.seekTo(target)
                positionMs = target
            },
            onSeekCancel = { dragPosition = null },
            onPan = { dx, dy -> zoom.panBy(dx, dy) },
            onZoom = { factor, dx, dy -> zoom.zoomBy(factor, dx, dy) },
        )
        }

        errorMessage?.let { message ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                TextButton(onClick = {
                    // The honest way out of a format this player cannot open: hand the file
                    // to an app that can, instead of leaving him on a black screen.
                    val current = video
                    if (current != null) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW)
                                    .setDataAndType(current.uri, "video/*")
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                            )
                        }
                    }
                }) {
                    Text(text = stringResource(R.string.player_open_elsewhere), color = Color.White)
                }
                TextButton(onClick = onBack) {
                    Text(text = stringResource(R.string.action_back), color = Color.White)
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
        // Locked, nothing is drawn until he taps the picture.
        LaunchedEffect(locked, lockHintVisible) {
            if (locked && lockHintVisible) {
                delay(3000)
                lockHintVisible = false
            }
        }
        if (locked) {
            Box(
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
                brightness = screenBrightness,
                volume = mediaVolume,
                onBrightness = { value -> screenBrightness = value },
                onVolume = { value -> mediaVolume = value },
                title = video?.name.orEmpty(),
                // A quality chip only when the file really carries more than one track.
                resolutionLabel = if (
                    videoTracks.count { it.group.type == C.TRACK_TYPE_VIDEO } > 1 ||
                    videoTracks.sumOf { it.group.length } > 1
                ) {
                    qualityLabel(video, playedHeight)
                } else {
                    ""
                },
                isPlaying = isPlaying,
                locked = locked,
                lockedHintVisible = lockHintVisible,
                positionMs = positionMs,
                durationMs = durationMs,
                scrubPreview = ScrubPreview(
                    frame = previewFrame,
                    positionMs = dragPosition?.toLong() ?: positionMs,
                ),
                dragging = dragPosition != null,
                speed = speed,
                aspect = aspect,
                fullscreen = fullscreen,
                subtitleTracks = videoTracks.count { it.group.type == C.TRACK_TYPE_TEXT },
                hasPrevious = neighbours.previousId != null,
                hasNext = neighbours.nextId != null,
                sleepLabel = when {
                    sleepMinutes == null -> null
                    sleepMinutes == SLEEP_END_OF_VIDEO -> stringResource(R.string.player_sleep_end)
                    else -> stringResource(R.string.music_sleep_left, sleepLeft.coerceAtLeast(0))
                },
                onBack = guardedBack,
                onTogglePlay = {
                    val player = mediaController ?: return@ProPlayerControls
                    if (player.isPlaying) player.pause() else player.play()
                },
                onBack10 = {
                    mediaController?.seekTo(((mediaController?.currentPosition ?: 0L) - 10_000).coerceAtLeast(0L))
                },
                onForward10 = {
                    val limit = if (durationMs > 0) durationMs else Long.MAX_VALUE
                    mediaController?.seekTo(((mediaController?.currentPosition ?: 0L) + 10_000).coerceAtMost(limit))
                },
                onPrevious = { neighbours.previousId?.let(onOpenVideo) },
                onNext = { neighbours.nextId?.let(onOpenVideo) },
                onSpeed = {
                    speed = nextSpeed(speed)
                    mediaController?.setPlaybackSpeed(speed)
                },
                onLock = {
                    locked = true
                    controlsVisible = false
                    lockHintVisible = false
                },
                onUnlock = {
                    locked = false
                    controlsVisible = true
                    lockHintVisible = false
                },
                onQuality = { showSettings = true },
                onAspect = { showAspectSheet = true },
                onMenu = { showMenu = true },
                onQueue = {
                    viewModel.loadQueue()
                    showQueue = true
                },
                onSubtitles = { cycleSubtitles(mediaController) },
                onRotate = { orientation = orientation.next(); applyOrientation(context, orientation) },
                onFullscreen = { fullscreen = !fullscreen },
                onFloat = { openFloating() },
                onSeekStart = { },
                onSeek = { fraction -> dragPosition = fraction * durationMs },
                onSeekFinished = {
                    dragPosition?.let { target -> mediaController?.seekTo(target.toLong()) }
                    dragPosition = null
                },
            )
        }
        }

        if (showAspectSheet) {
            AspectSheet(
                selected = aspect,
                softwareDecoder = softwareDecoder,
                onSelect = { option ->
                    aspect = option
                    showAspectSheet = false
                },
                onDecoder = { software ->
                    softwareDecoder = software
                    sendPlayerCommand(
                        mediaController,
                        com.example.wasaeti.playback.PlaybackService.COMMAND_DECODER,
                        com.example.wasaeti.playback.PlaybackService.ARG_SOFTWARE to software,
                    )
                    showAspectSheet = false
                },
                onDismiss = { showAspectSheet = false },
            )
        }

        // The quality badge and the settings button used to set flags that nothing drew,
        // so both were dead buttons. The panel they were meant to open is rendered here.
        if (showSettings) {
            PlayerSettingsPanel(
                tracks = videoTracks,
                aspect = aspect,
                speed = speed,
                locked = locked,
                fullscreen = fullscreen,
                orientation = orientation,
                onSelectTrack = { choice ->
                    val controller = mediaController
                    if (controller != null) {
                        runCatching {
                            val builder = controller.trackSelectionParameters.buildUpon()
                            if (choice == null) {
                                // "Auto" has to mean auto: the override is cleared instead of
                                // being left on the last quality he picked.
                                builder.clearOverridesOfType(androidx.media3.common.C.TRACK_TYPE_VIDEO)
                            } else {
                                builder.setOverrideForType(
                                    androidx.media3.common.TrackSelectionOverride(
                                        choice.group.mediaTrackGroup,
                                        choice.trackIndex,
                                    ),
                                )
                            }
                            controller.trackSelectionParameters = builder.build()
                        }
                    }
                    showSettings = false
                },
                onAspect = {
                    showSettings = false
                    showAspectSheet = true
                },
                onSpeed = {
                    speed = nextSpeed(speed)
                    mediaController?.setPlaybackSpeed(speed)
                },
                onToggleLock = {
                    locked = !locked
                    showSettings = false
                },
                onFullscreen = { fullscreen = !fullscreen },
                onOrientation = { mode ->
                    orientation = mode
                    applyOrientation(context, mode)
                },
                onDismiss = { showSettings = false },
            )
        }

        if (showVolume) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showVolume = false },
                contentAlignment = Alignment.Center,
            ) {
                VolumePanel(
                    volume = mediaVolume,
                    onChange = { value ->
                        mediaVolume = value
                        com.example.wasaeti.ui.player.writeVolumeValue(context, value)
                    },
                    onDismiss = { showVolume = false },
                )
            }
        }

        if (showQueue) {
            QueuePanel(
                items = queue,
                onOpen = { id ->
                    showQueue = false
                    onOpenVideo(id)
                },
                onDismiss = { showQueue = false },
            )
        }

        if (showSleep) {
            SleepSheet(
                sleepMinutes = sleepMinutes,
                volume = volume,
                brightness = brightness,
                onSleep = {
                    sleepMinutes = it
                    showSleep = false
                },
                onCustom = {
                    showSleep = false
                    showCustomSleep = true
                },
                onVolume = {
                    volume = it
                    mediaController?.volume = it
                },
                onBrightness = {
                    brightness = it
                    writeScreenBrightness(context, it)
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
                    sendPlayerCommand(
                        mediaController,
                        com.example.wasaeti.playback.PlaybackService.COMMAND_ENHANCER,
                        com.example.wasaeti.playback.PlaybackService.ARG_PRESET to preset,
                    )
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
                        val active = mediaController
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
                isFavourite = favourites.contains(viewModel.videoId),
                hasSubtitles = videoTracks.any { it.group.type == C.TRACK_TYPE_TEXT },
                mirror = mirror,
                onMirror = { mirror = !mirror; showMenu = false },
                abRepeat = abEnd != null,
                onAbRepeat = {
                    val now = mediaController?.currentPosition ?: 0L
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
                autoRotate = autoRotate,
                onAutoRotate = {
                    autoRotate = !autoRotate
                    com.example.wasaeti.ui.player.PlayerPrefs.setAutoRotate(context, autoRotate)
                },
                background = backgroundPlayback,
                onBackground = {
                    backgroundPlayback = !backgroundPlayback
                    com.example.wasaeti.ui.player.PlayerPrefs.setBackgroundPlayback(context, backgroundPlayback)
                },
                onFavourite = {
                    viewModel.toggleFavourite()
                    showMenu = false
                },
                onSubtitles = {
                    cycleSubtitles(mediaController)
                    showMenu = false
                },
                onQueue = {
                    showMenu = false
                    viewModel.loadQueue()
                    showQueue = true
                },
                onRepeat = {
                    showMenu = false
                    repeatMode = when (repeatMode) {
                        androidx.media3.common.Player.REPEAT_MODE_OFF ->
                            androidx.media3.common.Player.REPEAT_MODE_ONE
                        androidx.media3.common.Player.REPEAT_MODE_ONE ->
                            androidx.media3.common.Player.REPEAT_MODE_ALL
                        else -> androidx.media3.common.Player.REPEAT_MODE_OFF
                    }
                    mediaController?.repeatMode = repeatMode
                },
                repeatOn = repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF,
                onScreenshot = {
                    showMenu = false
                    val current = video
                    if (current != null) {
                        scope.launch {
                            screenshotSaved = com.example.wasaeti.ui.player.saveCurrentFrame(
                                context,
                                current.uri,
                                positionMs,
                            )
                        }
                    }
                },
                onFloat = {
                    showMenu = false
                    openFloating()
                },
                onDismiss = { showMenu = false },
            )
        }

        if (showFloatPrompt) {
            AlertDialog(
                onDismissRequest = { showFloatPrompt = false },
                title = { Text(text = stringResource(R.string.player_float)) },
                text = { Text(text = stringResource(R.string.player_float_permission)) },
                confirmButton = {
                    TextButton(onClick = {
                        showFloatPrompt = false
                        runCatching {
                            context.startActivity(
                                com.example.wasaeti.playback.FloatingPlayer.permissionIntent(context),
                            )
                        }
                    }) { Text(text = stringResource(R.string.player_on)) }
                },
                dismissButton = {
                    TextButton(onClick = { showFloatPrompt = false }) {
                        Text(text = stringResource(R.string.close))
                    }
                },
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

        if (missing) {
            Text(
                text = stringResource(R.string.player_missing),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            )
        }

    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(text = stringResource(R.string.delete_title)) },
            text = { Text(text = stringResource(R.string.delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        val request = viewModel.deleteRequest()
                        if (request != null) {
                            deleteLauncher.launch(
                                IntentSenderRequest.Builder(request.intentSender).build(),
                            )
                        } else {
                            viewModel.deleteDirectly { deleted -> if (deleted) guardedBack() }
                        }
                    },
                ) { Text(text = stringResource(R.string.delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
    }
}


@Composable
private fun PlayPauseButton(isPlaying: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(
                if (isPlaying) R.string.player_pause else R.string.cd_play,
            ),
            tint = accent,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
private fun SeekRow(
    positionMs: Long,
    durationMs: Long,
    currentPositionMs: Long,
    previewFrame: Bitmap?,
    dragFraction: Float?,
    onSeekStart: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val fraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = formatDuration(positionMs),
            style = MaterialTheme.typography.labelMedium,
            color = accent,
        )
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            Box {
                Slider(
                    value = fraction,
                    onValueChange = { value ->
                        onSeekStart(value * durationMs)
                        onSeek(value * durationMs)
                    },
                    onValueChangeFinished = onSeekFinished,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.30f),
                    ),
                )
                val shown = dragFraction
                if (shown != null && previewFrame != null) {
                    val cardWidthPx = with(LocalDensity.current) { 168.dp.toPx() }
                    val cardHeightPx = with(LocalDensity.current) { 128.dp.toPx() }
                    Box(
                        modifier = Modifier.offset {
                            IntOffset(
                                x = (shown * widthPx - cardWidthPx / 2f).toInt(),
                                y = (-cardHeightPx - 12).toInt(),
                            )
                        },
                    ) {
                        SeekPreviewCard(
                            frame = previewFrame,
                            targetMs = positionMs,
                            deltaMs = positionMs - currentPositionMs,
                        )
                    }
                }
            }
        }
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

@Composable
private fun SeekPreviewCard(frame: Bitmap, targetMs: Long, deltaMs: Long) {
    Column(
        modifier = Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.92f))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            bitmap = frame.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
        Text(
            text = "${formatDuration(targetMs)}[${formatDelta(deltaMs)}]",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

@Composable
private fun VolumePanel(
    volume: Float,
    onChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(260.dp),
        color = Color.Black.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color.White,
                )
                Text(
                    text = stringResource(R.string.player_volume),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                )
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.close), color = Color.White)
                }
            }
            Slider(
                value = volume,
                onValueChange = onChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                ),
            )
        }
    }
}

@Composable
private fun PlayerSettingsPanel(
    tracks: List<TrackChoice>,
    aspect: PlayerAspect,
    speed: Float,
    locked: Boolean,
    fullscreen: Boolean,
    orientation: OrientationMode,
    onSelectTrack: (TrackChoice?) -> Unit,
    onAspect: () -> Unit,
    onSpeed: () -> Unit,
    onToggleLock: () -> Unit,
    onFullscreen: () -> Unit,
    onOrientation: (OrientationMode) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(300.dp),
            color = Color.Black.copy(alpha = 0.95f),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.player_settings),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.close), color = Color.White)
                    }
                }

                SettingsRow(
                    label = stringResource(R.string.player_quality),
                    value = stringResource(R.string.player_quality_auto),
                    onClick = { onSelectTrack(null) },
                )
                tracks.forEach { track ->
                    SettingsRow(
                        label = track.label,
                        value = "",
                        onClick = { onSelectTrack(track) },
                    )
                }
                SettingsRow(
                    label = stringResource(R.string.player_aspect),
                    value = stringResource(aspect.labelRes),
                    onClick = onAspect,
                )
                SettingsRow(
                    label = stringResource(R.string.player_speed),
                    value = formatSpeed(speed),
                    onClick = onSpeed,
                )
                SettingsRow(
                    label = stringResource(R.string.player_lock),
                    value = if (locked) stringResource(R.string.player_locked) else "",
                    onClick = onToggleLock,
                )
                SettingsRow(
                    label = stringResource(R.string.player_fullscreen),
                    value = if (fullscreen) stringResource(R.string.player_on) else "",
                    onClick = onFullscreen,
                )
                Text(
                    text = stringResource(R.string.player_orientation),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
                OrientationMode.entries.forEach { mode ->
                    SettingsRow(
                        label = stringResource(mode.labelRes),
                        value = if (mode == orientation) stringResource(R.string.player_on) else "",
                        onClick = { onOrientation(mode) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun QueuePanel(
    items: List<VideoItem>,
    onOpen: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(300.dp),
            color = Color.Black.copy(alpha = 0.95f),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.player_queue),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.close), color = Color.White)
                    }
                }
                if (items.isEmpty()) {
                    Text(
                        text = stringResource(R.string.player_queue_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
                items.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpen(item.id) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 2,
                        )
                        Text(
                            text = formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}

private data class TrackChoice(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
)

private enum class OrientationMode(val labelRes: Int) {
    AUTO(R.string.player_orientation_auto),
    PORTRAIT(R.string.player_orientation_portrait),
    LANDSCAPE(R.string.player_orientation_landscape),
    ;

    fun next(): OrientationMode = entries[(ordinal + 1) % entries.size]
}

private fun readVideoTracks(tracks: Tracks): List<TrackChoice> {
    val result = mutableListOf<TrackChoice>()
    tracks.groups.forEach { group ->
        if (group.type == C.TRACK_TYPE_VIDEO || group.type == C.TRACK_TYPE_TEXT) {
            for (index in 0 until group.length) {
                val format = group.getTrackFormat(index)
                val label = when {
                    group.type == C.TRACK_TYPE_TEXT ->
                        format.label ?: format.language ?: "Track ${index + 1}"
                    format.width > 0 && format.height > 0 -> "${format.width}×${format.height}"
                    else -> format.label ?: "Track ${index + 1}"
                }
                result.add(TrackChoice(group = group, trackIndex = index, label = label))
            }
        }
    }
    return result
}

private fun frameModifier(aspect: PlayerAspect, video: VideoItem?): Modifier {
    val videoRatio = if (video != null && video.width > 0 && video.height > 0) {
        video.width.toFloat() / video.height.toFloat()
    } else {
        16f / 9f
    }
    return when {
        aspect.ratio != null -> Modifier
            .fillMaxWidth()
            .aspectRatio(aspect.ratio)

        aspect.fillHeight -> Modifier
            .fillMaxHeight()
            .aspectRatio(videoRatio)

        aspect.fillWidth || aspect == PlayerAspect.ORIGINAL ->
            Modifier.fillMaxWidth().aspectRatio(videoRatio)

        else -> Modifier.fillMaxSize()
    }
}

/**
 * The truth about the file that is open: 4K, 2K, FHD, HD or the file's own height. The
 * player's own report wins, because a MediaStore row can be missing its size.
 */
private fun qualityLabel(video: VideoItem?, playedHeight: Int): String {
    val height = if (playedHeight > 0) playedHeight else video?.height ?: 0
    if (height <= 0) return ""
    return when {
        height >= 2000 -> "4K"
        height >= 1400 -> "2K"
        height >= 1000 -> "FHD"
        height >= 700 -> "HD"
        else -> "${height}p"
    }
}

private fun formatSpeed(speed: Float): String = String.format(java.util.Locale.US, "%.2fX", speed)

private fun formatDelta(deltaMs: Long): String {
    val sign = if (deltaMs < 0) "-" else "+"
    return sign + formatDuration(abs(deltaMs))
}

private fun nextSpeed(current: Float): Float {
    val index = SPEEDS.indexOfFirst { it == current }
    return SPEEDS[(index + 1).mod(SPEEDS.size)]
}

/** Shrinks the whole app into the system's picture-in-picture window when it can. */
private fun enterPip(context: Context) {
    val activity = context as? Activity ?: return
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
    runCatching {
        activity.enterPictureInPictureMode(
            android.app.PictureInPictureParams.Builder()
                .setAspectRatio(android.util.Rational(16, 9))
                .build(),
        )
    }
}

/**
 * The orientation the file itself asks for, read from its own metadata before the player is
 * laid out. Zero size means the file could not be measured here (a vault item is only
 * readable through its own controller), so the phone's rotation is left alone.
 */
private fun readFileOrientation(context: Context, uri: android.net.Uri?): Int {
    if (uri == null) return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    val size = runCatching {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val width = retriever
                .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val height = retriever
                .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val rotation = retriever
                .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            if (width <= 0 || height <= 0) {
                null
            } else if (rotation == 90 || rotation == 270) {
                height to width
            } else {
                width to height
            }
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull() ?: return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    return if (size.first > size.second) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    }
}

private fun applyOrientation(context: Context, mode: OrientationMode) {
    val activity = context as? Activity ?: return
    activity.requestedOrientation = when (mode) {
        OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
}

private fun applySystemBars(context: Context, view: android.view.View, barsVisible: Boolean) {
    val window = (context as? Activity)?.window ?: return
    val controller = WindowCompat.getInsetsController(window, view)
    if (barsVisible) {
        controller.show(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

private fun shareVideo(context: Context, video: VideoItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/*"
        putExtra(Intent.EXTRA_STREAM, video.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

/** Sends one of the player's own commands to the service that owns the decoder and effects. */
private fun sendPlayerCommand(
    controller: MediaController?,
    action: String,
    vararg extras: Pair<String, Any>,
) {
    val active = controller ?: return
    val args = android.os.Bundle().apply {
        extras.forEach { (key, value) ->
            when (value) {
                is Boolean -> putBoolean(key, value)
                is String -> putString(key, value)
                is Int -> putInt(key, value)
            }
        }
    }
    runCatching {
        active.sendCustomCommand(SessionCommand(action, android.os.Bundle.EMPTY), args)
    }
}

/** Moves to the next subtitle track, or turns them off after the last one. */
private fun cycleSubtitles(controller: MediaController?) {
    val player = controller ?: return
    val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    if (groups.isEmpty()) return
    val current = player.trackSelectionParameters.overrides.keys
        .firstOrNull { key -> groups.any { it.mediaTrackGroup == key } }
    val index = groups.indexOfFirst { it.mediaTrackGroup == current }
    val next = if (index + 1 >= groups.size) -1 else index + 1
    val parameters = player.trackSelectionParameters
        .buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, next < 0)
    if (next >= 0) {
        parameters.setOverrideForType(
            androidx.media3.common.TrackSelectionOverride(groups[next].mediaTrackGroup, 0),
        )
    }
    player.trackSelectionParameters = parameters.build()
}

private fun readScreenBrightness(context: Context): Float {
    val activity = context as? Activity ?: return 0.5f
    val value = activity.window?.attributes?.screenBrightness ?: -1f
    return if (value < 0f) 0.5f else value.coerceIn(0.01f, 1f)
}

private fun writeScreenBrightness(context: Context, value: Float) {
    val activity = context as? Activity ?: return
    runCatching {
        val attributes = activity.window.attributes
        attributes.screenBrightness = value.coerceIn(0.01f, 1f)
        activity.window.attributes = attributes
    }
}
