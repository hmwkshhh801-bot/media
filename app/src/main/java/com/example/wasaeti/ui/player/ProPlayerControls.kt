package com.example.wasaeti.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.wasaeti.R
import kotlin.math.roundToInt
import com.example.wasaeti.ui.components.formatDuration
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** The picture colour used for the progress bar and every active element. */
// The green his reference draws: sampled from the bar and knob of image one (24, 216, 152).
// His purple: the app's own primary, the colour his screenshots draw on the knob and the
// bar. The green of the older reference is gone; the later instruction wins.
val PlayerAccent = Color(0xFF7C3AED)

/** How the picture is presented inside the screen. */
enum class PlayerAspect(
    val labelRes: Int,
    val literal: String? = null,
    val ratio: Float? = null,
    val resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    val fillWidth: Boolean = false,
    val fillHeight: Boolean = false,
) {
    FIT_H(R.string.aspect_fit_h, fillWidth = true),
    FIT_V(R.string.aspect_fit_v, fillHeight = true),
    FILL(R.string.aspect_fill, resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ORIGINAL(R.string.aspect_original),
    STRETCH(R.string.aspect_stretch, resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL),
    R16_9(0, literal = "16:9", ratio = 16f / 9f),
    R18_9(0, literal = "18:9", ratio = 18f / 9f),
    R20_9(0, literal = "20:9", ratio = 20f / 9f),
    R21_9(0, literal = "21:9", ratio = 21f / 9f),
    R19_5_9(0, literal = "19.5:9", ratio = 19.5f / 9f),
    R4_3(0, literal = "4:3", ratio = 4f / 3f),
    R2_39(0, literal = "2.39:1", ratio = 2.39f),
    R2_35(0, literal = "2.35:1", ratio = 2.35f),
    R2_21(0, literal = "2.21:1", ratio = 2.21f),
    R1_85(0, literal = "1.85:1", ratio = 1.85f),
    ZOOM(0, literal = "Zoom", resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
}

@Composable
fun PlayerAspect.label(): String =
    if (labelRes != 0) stringResource(labelRes) else literal.orEmpty()

/** A frame from the film for the little preview above the thumb while scrubbing. */
data class ScrubPreview(val frame: Bitmap?, val positionMs: Long)

/**
 * The player's control layer, drawn the way his reference shows it: the back chevron and the
 * file name with the quality and ratio chips and the gear on the top edge, the brightness
 * slider on the picture's own edge, and one control row along the bottom with the volume
 * slider, rewind, play, forward, subtitles, speed, lock, rotate, fullscreen and the menu.
 */
@Composable
fun ProPlayerControls(
    title: String,
    resolutionLabel: String,
    onQuality: () -> Unit,
    isPlaying: Boolean,
    locked: Boolean,
    /** While locked a tap brings the calm message and the unlock control, nothing else. */
    lockedHintVisible: Boolean = false,
    positionMs: Long,
    durationMs: Long,
    scrubPreview: ScrubPreview?,
    dragging: Boolean,
    speed: Float,
    aspect: PlayerAspect,
    fullscreen: Boolean,
    subtitleTracks: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    sleepLabel: String?,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onBack10: () -> Unit,
    onForward10: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSpeed: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onAspect: () -> Unit,
    onMenu: () -> Unit,
    onQueue: () -> Unit,
    onSubtitles: () -> Unit,
    onRotate: () -> Unit,
    onFullscreen: () -> Unit,
    onFloat: () -> Unit,
    brightness: Float,
    volume: Float,
    onBrightness: (Float) -> Unit,
    onVolume: (Float) -> Unit,
    onSeekStart: () -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Over a picture the chrome is always white. Following the theme made it near-black in
    // the light theme, which left the play, rewind and forward buttons invisible on the
    // dark circles behind them.
    val chrome = Color.White
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    // Over a video the bars are always dark and see-through, never the theme's background:
    // in the light theme that was a pale band across the picture.
    val chromeBack = Color.Black.copy(alpha = 0.35f)
    // The seek bar's own geometry, so the preview bubble is placed from the same numbers the
    // knob is drawn from instead of from the screen's width.
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var bubbleHeightPx by remember { mutableFloatStateOf(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // A portrait phone has 336dp of width to work with: the transport, the padlock, the
    // speed chip and the expand icon only fit there at the compact size.
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 500
    val speedLabel = stringResource(R.string.player_speed)
    // His design spec: the two edge rails fade out a moment after the last touch and come
    // back when he taps that edge. They never hide while a finger is on them.
    var railsVisible by remember { mutableStateOf(true) }
    var railTouchedAt by remember { mutableLongStateOf(0L) }
    var railDragging by remember { mutableStateOf(false) }
    LaunchedEffect(railsVisible, railTouchedAt, brightness, volume, railDragging) {
        if (!railsVisible || railDragging) return@LaunchedEffect
        kotlinx.coroutines.delay(2500)
        railsVisible = false
    }
    val railAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (railsVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
        label = "railAlpha",
    )
    val transportGap = if (compact) 2.dp else 12.dp
    val transportSize = if (compact) 30.dp else 48.dp
    val playSize = if (compact) 36.dp else 52.dp
    val gapPx = with(density) { 10.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            // The picture runs under the controls. The chrome only fades the two edges it
            // sits on, so nothing is ever drawn as a box across the middle of the film.
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.22f to Color.Transparent,
                        0.70f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f),
                    ),
                )
            }
            // Every control stays clear of the edges of the status and navigation bars,
            // in both orientations.
            .windowInsetsPadding(
                androidx.compose.foundation.layout.WindowInsets.systemBars
                    .union(androidx.compose.foundation.layout.WindowInsets.displayCutout),
            )
            .padding(12.dp),
    ) {
        if (locked) {
            // Locked, every control is gone. A single tap brings one calm line in the middle
            // and the unlock control where the lock sits, and nothing else on the picture.
            if (lockedHintVisible) {
                Text(
                    text = stringResource(R.string.player_locked_hint),
                    color = chrome,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(chromeBack, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (lockedHintVisible) {
                    FlatIcon(
                        icon = Icons.Filled.LockOpen,
                        description = stringResource(R.string.player_unlock),
                        onClick = onUnlock,
                    )
                }
            }
            return@Box
        }

        // Top row, as his reference has it: the back chevron and the file name on the
        // start side, then the quality chip, the ratio chip and the gear on the far side.
        // A chip only appears when it has a true value for this file.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                // No band behind it: the reference lets the picture run under the top row.
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = chrome,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = chrome,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (resolutionLabel.isNotEmpty()) {
                // A rounded square in the reference, not a pill.
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = chrome.copy(alpha = 0.16f),
                    onClick = onQuality,
                ) {
                    Text(
                        text = resolutionLabel,
                        color = chrome,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            // The far end of the row, in the reference's order: the list glyph, then the
            // three-dot menu. Neither sits in a circle.
            if (onQueue != null) {
                IconButton(onClick = onQueue) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = stringResource(R.string.player_queue),
                        tint = chrome,
                    )
                }
            }
            IconButton(onClick = onMenu) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.player_menu),
                    tint = chrome,
                )
            }
        }

        // The brightness slider rides the picture's own edge, as a thin rail with its icon
        // under it, instead of sharing the icon column: at 360dp of height the icon column
        // plus a slider did not fit and the two ran into each other.
        // Both rails and both sliders sit in a left-to-right space: his reference puts the
        // brightness rail and the picture-shape icon on the picture's left edge and the
        // volume rail with the four icons on its right, in Arabic as well as in English.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
                androidx.compose.ui.unit.LayoutDirection.Ltr,
        ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 56.dp, top = 72.dp, bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlatIcon(
                icon = Icons.Filled.Crop,
                description = stringResource(R.string.player_aspect),
                onClick = onAspect,
            )
        }
        EdgeSlider(
            value = brightness,
            description = stringResource(R.string.player_brightness),
            icon = Icons.Filled.WbSunny,
            onChange = onBrightness,
            alpha = railAlpha,
            onTouch = { railsVisible = true; railTouchedAt = System.currentTimeMillis() },
            onDragging = { railDragging = it },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                // It stops above the seek row and below the top row, so the two never
                // touch each other on a short screen.
                .padding(top = 64.dp, bottom = 108.dp),
        )

        EdgeSlider(
            value = volume,
            description = stringResource(R.string.player_volume),
            icon package com.example.wasaeti.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.wasaeti.R
import kotlin.math.roundToInt
import com.example.wasaeti.ui.components.formatDuration
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** The picture colour used for the progress bar and every active element. */
// The green his reference draws: sampled from the bar and knob of image one (24, 216, 152).
// His purple: the app's own primary, the colour his screenshots draw on the knob and the
// bar. The green of the older reference is gone; the later instruction wins.
val PlayerAccent = Color(0xFF7C3AED)

/** How the picture is presented inside the screen. */
enum class PlayerAspect(
    val labelRes: Int,
    val literal: String? = null,
    val ratio: Float? = null,
    val resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    val fillWidth: Boolean = false,
    val fillHeight: Boolean = false,
) {
    FIT_H(R.string.aspect_fit_h, fillWidth = true),
    FIT_V(R.string.aspect_fit_v, fillHeight = true),
    FILL(R.string.aspect_fill, resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ORIGINAL(R.string.aspect_original),
    STRETCH(R.string.aspect_stretch, resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL),
    R16_9(0, literal = "16:9", ratio = 16f / 9f),
    R18_9(0, literal = "18:9", ratio = 18f / 9f),
    R20_9(0, literal = "20:9", ratio = 20f / 9f),
    R21_9(0, literal = "21:9", ratio = 21f / 9f),
    R19_5_9(0, literal = "19.5:9", ratio = 19.5f / 9f),
    R4_3(0, literal = "4:3", ratio = 4f / 3f),
    R2_39(0, literal = "2.39:1", ratio = 2.39f),
    R2_35(0, literal = "2.35:1", ratio = 2.35f),
    R2_21(0, literal = "2.21:1", ratio = 2.21f),
    R1_85(0, literal = "1.85:1", ratio = 1.85f),
    ZOOM(0, literal = "Zoom", resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
}

@Composable
fun PlayerAspect.label(): String =
    if (labelRes != 0) stringResource(labelRes) else literal.orEmpty()

/** A frame from the film for the little preview above the thumb while scrubbing. */
data class ScrubPreview(val frame: Bitmap?, val positionMs: Long)

/**
 * The player's control layer, drawn the way his reference shows it: the back chevron and the
 * file name with the quality and ratio chips and the gear on the top edge, the brightness
 * slider on the picture's own edge, and one control row along the bottom with the volume
 * slider, rewind, play, forward, subtitles, speed, lock, rotate, fullscreen and the menu.
 */
@Composable
fun ProPlayerControls(
    title: String,
    resolutionLabel: String,
    onQuality: () -> Unit,
    isPlaying: Boolean,
    locked: Boolean,
    /** While locked a tap brings the calm message and the unlock control, nothing else. */
    lockedHintVisible: Boolean = false,
    positionMs: Long,
    durationMs: Long,
    scrubPreview: ScrubPreview?,
    dragging: Boolean,
    speed: Float,
    aspect: PlayerAspect,
    fullscreen: Boolean,
    subtitleTracks: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    sleepLabel: String?,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onBack10: () -> Unit,
    onForward10: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSpeed: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onAspect: () -> Unit,
    onMenu: () -> Unit,
    onQueue: () -> Unit,
    onSubtitles: () -> Unit,
    onRotate: () -> Unit,
    onFullscreen: () -> Unit,
    onFloat: () -> Unit,
    brightness: Float,
    volume: Float,
    onBrightness: (Float) -> Unit,
    onVolume: (Float) -> Unit,
    onSeekStart: () -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Over a picture the chrome is always white. Following the theme made it near-black in
    // the light theme, which left the play, rewind and forward buttons invisible on the
    // dark circles behind them.
    val chrome = Color.White
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    // Over a video the bars are always dark and see-through, never the theme's background:
    // in the light theme that was a pale band across the picture.
    val chromeBack = Color.Black.copy(alpha = 0.35f)
    // The seek bar's own geometry, so the preview bubble is placed from the same numbers the
    // knob is drawn from instead of from the screen's width.
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var bubbleHeightPx by remember { mutableFloatStateOf(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // A portrait phone has 336dp of width to work with: the transport, the padlock, the
    // speed chip and the expand icon only fit there at the compact size.
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 500
    val speedLabel = stringResource(R.string.player_speed)
    // His design spec: the two edge rails fade out a moment after the last touch and come
    // back when he taps that edge. They never hide while a finger is on them.
    var railsVisible by remember { mutableStateOf(true) }
    var railTouchedAt by remember { mutableLongStateOf(0L) }
    var railDragging by remember { mutableStateOf(false) }
    LaunchedEffect(railsVisible, railTouchedAt, brightness, volume, railDragging) {
        if (!railsVisible || railDragging) return@LaunchedEffect
        kotlinx.coroutines.delay(2500)
        railsVisible = false
    }
    val railAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (railsVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
        label = "railAlpha",
    )
    val transportGap = if (compact) 2.dp else 12.dp
    val transportSize = if (compact) 30.dp else 48.dp
    val playSize = if (compact) 36.dp else 52.dp
    val gapPx = with(density) { 10.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            // The picture runs under the controls. The chrome only fades the two edges it
            // sits on, so nothing is ever drawn as a box across the middle of the film.
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.22f to Color.Transparent,
                        0.70f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f),
                    ),
                )
            }
            // Every control stays clear of the edges of the status and navigation bars,
            // in both orientations.
            .windowInsetsPadding(
                androidx.compose.foundation.layout.WindowInsets.systemBars
                    .union(androidx.compose.foundation.layout.WindowInsets.displayCutout),
            )
            .padding(12.dp),
    ) {
        if (locked) {
            // Locked, every control is gone. A single tap brings one calm line in the middle
            // and the unlock control where the lock sits, and nothing else on the picture.
            if (lockedHintVisible) {
                Text(
                    text = stringResource(R.string.player_locked_hint),
                    color = chrome,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(chromeBack, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (lockedHintVisible) {
                    FlatIcon(
                        icon = Icons.Filled.LockOpen,
                        description = stringResource(R.string.player_unlock),
                        onClick = onUnlock,
                    )
                }
            }
            return@Box
        }

        // Top row, as his reference has it: the back chevron and the file name on the
        // start side, then the quality chip, the ratio chip and the gear on the far side.
        // A chip only appears when it has a true value for this file.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                // No band behind it: the reference lets the picture run under the top row.
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = chrome,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = chrome,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (resolutionLabel.isNotEmpty()) {
                // A rounded square in the reference, not a pill.
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = chrome.copy(alpha = 0.16f),
                    onClick = onQuality,
                ) {
                    Text(
                        text = resolutionLabel,
                        color = chrome,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            // The far end of the row, in the reference's order: the list glyph, then the
            // three-dot menu. Neither sits in a circle.
            if (onQueue != null) {
                IconButton(onClick = onQueue) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = stringResource(R.string.player_queue),
                        tint = chrome,
                    )
                }
            }
            IconButton(onClick = onMenu) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.player_menu),
                    tint = chrome,
                )
            }
        }

        // The brightness slider rides the picture's own edge, as a thin rail with its icon
        // under it, instead of sharing the icon column: at 360dp of height the icon column
        // plus a slider did not fit and the two ran into each other.
        // Both rails and both sliders sit in a left-to-right space: his reference puts the
        // brightness rail and the picture-shape icon on the picture's left edge and the
        // volume rail with the four icons on its right, in Arabic as well as in English.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
                androidx.compose.ui.unit.LayoutDirection.Ltr,
        ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 56.dp, top = 72.dp, bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlatIcon(
                icon = Icons.Filled.Crop,
                description = stringResource(R.string.player_aspect),
                onClick = onAspect,
            )
        }
        EdgeSlider(
            value = brightness,
            description = stringResource(R.string.player_brightness),
            icon = Icons.Filled.WbSunny,
            onChange = onBrightness,
            alpha = railAlpha,
            onTouch = { railsVisible = true; railTouchedAt = System.currentTimeMillis() },
            onDragging = { railDragging = it },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                // It stops above the seek row and below the top row, so the two never
                // touch each other on a short screen.
                .padding(top = 64.dp, bottom = 108.dp),
        )

        EdgeSlider(
            value = volume,
            description = stringResource(R.string.player_volume),
            icon = Icons.Filled.VolumeUp,
            onChange = onVolume,
            alpha = railAlpha,
            onTouch = { railsVisible = true; railTouchedAt = System.currentTimeMillis() },
            onDragging = { railDragging = it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(top = 64.dp, bottom = 108.dp),
        )
                // The end rail, stacked the way the reference stacks it: the bare rotate arrow, the
        // padlock, the expand square, the bare menu glyph. The volume slider has its own
        // rail on the picture's edge.
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 56.dp, top = 72.dp, bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlatIcon(
                icon = Icons.Filled.ScreenRotation,
                description = stringResource(R.string.player_rotate),
                onClick = onRotate,
                circle = false,
            )
            FlatIcon(
                icon = Icons.Filled.Lock,
                description = stringResource(R.string.player_lock),
                onClick = onLock,
            )
            FlatIcon(
                icon = Icons.Filled.Fullscreen,
                description = stringResource(R.string.player_aspect),
                onClick = onAspect,
            )
            FlatIcon(
                icon = Icons.Filled.Menu,
                description = stringResource(R.string.player_menu),
                onClick = onMenu,
                circle = false,
            )
        }

        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            if (sleepLabel != null) {
                Text(
                    text = sleepLabel,
                    color = PlayerAccent,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            // The elapsed time, the bar and the total are laid out left to right, the way
            // the reference shows them, and the bubble above the thumb is placed in the same
            // left-to-right space the bar is drawn in. Without this the whole row was mirrored
            // by the Arabic layout, so the elapsed time sat on the right and the preview
            // bubble started from the right edge and then moved further right, off the screen
            // and away from his finger: the preview that went the wrong way.
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // His design spec: the total duration on the left, the current time on the
                // right, both kept left-to-right so the digits never mirror in Arabic.
                Text(
                    text = formatDuration(durationMs),
                    color = chrome,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.widthIn(min = 48.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                ) {
                    ProScrubber(
                        positionMs = if (dragging) {
                            scrubPreview?.positionMs ?: positionMs
                        } else {
                            positionMs
                        },
                        durationMs = durationMs,
                        accent = PlayerAccent,
                        onSeekStart = onSeekStart,
                        onSeek = onSeek,
                        onSeekFinished = onSeekFinished,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { barWidthPx = it.width.toFloat() },
                    )
                    val shown = scrubPreview
                    if (dragging && shown != null && barWidthPx > 0f) {
                        // The bubble is placed from the bar's own width and the very same
                        // fraction the knob is drawn from, then clamped at both ends: it
                        // tracks the knob instead of being a second, independent estimate.
                        val bubbleWidthPx = with(density) { 176.dp.toPx() }
                        val fraction = if (durationMs > 0L) {
                            (shown.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val left = (fraction * barWidthPx - bubbleWidthPx / 2f)
                            .coerceIn(0f, (barWidthPx - bubbleWidthPx).coerceAtLeast(0f))
                        val rise = if (bubbleHeightPx > 0f) {
                            bubbleHeightPx
                        } else {
                            with(density) { 140.dp.toPx() }
                        }
                        ScrubBubble(
                            frame = shown.frame,
                            positionMs = shown.positionMs,
                            deltaMs = shown.positionMs - positionMs,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { IntOffset(left.roundToInt(), -(rise + gapPx).toInt()) }
                                .onSizeChanged { bubbleHeightPx = it.height.toFloat() },
                        )
                    }
                }
                Text(
                    text = formatDuration((if (dragging) scrubPreview?.positionMs else positionMs) ?: positionMs),
                    color = chrome,
                    style = MaterialTheme.typography.labelMedium,
                    // A fixed width for both ends of the row: when the digits change from
                    // 4:04 to 30:32 the bar is not allowed to shrink and slide under the
                    // thumb he is holding.
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.widthIn(min = 48.dp),
                )
            }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
                // One row, three cells: the padlock at the start, the transport in the middle
                // cell that takes whatever is left, and the speed chip with the expand icon at
                // the end. Laid out this way the three cannot be drawn on top of each other,
                // which is what happened in portrait when the transport was centred over the
                // whole width and the end of the row was drawn over it.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                FlatIcon(
                    icon = Icons.Filled.LockOpen,
                    description = stringResource(R.string.player_lock),
                    onClick = onLock,
                    circle = false,
                    modifier = Modifier
                        .size(if (compact) 30.dp else 38.dp),
                )
                // The transport group sits in the middle of the row, in the reference's
                // order: ten back, previous, play, next, ten forward.
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(transportGap, Alignment.CenterHorizontally),
                ) {
                    StepButton(
                        icon = Icons.Filled.Replay10,
                        description = stringResource(R.string.player_back_10),
                        onClick = onBack10,
                        size = transportSize,
                    )
                    if (hasPrevious) {
                        SkipButton(
                            icon = Icons.Filled.SkipPrevious,
                            description = stringResource(R.string.player_previous),
                            enabled = true,
                            onClick = onPrevious,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(playSize)
                            .background(Color.White, CircleShape)
                            .clickable {
                                haptics.tick()
                                onTogglePlay()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.player_pause else R.string.cd_play,
                            ),
                            tint = PlayerAccent,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    if (hasNext) {
                        SkipButton(
                            icon = Icons.Filled.SkipNext,
                            description = stringResource(R.string.player_next),
                            enabled = true,
                            onClick = onNext,
                        )
                    }
                    StepButton(
                        icon = Icons.Filled.Forward10,
                        description = stringResource(R.string.player_forward_10),
                        onClick = onForward10,
                        size = transportSize,
                    )
                }

                // The end of the row: the speed chip, the picture size and the tools menu,
                // the same three the reference keeps at the bottom right.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chrome.copy(alpha = 0.14f),
                        onClick = onSpeed,
                        // Its own description, so the measurement table sees the speed
                        // control as a control and can prove where it sits.
                        modifier = Modifier.semantics {
                            contentDescription = speedLabel
                        },
                    ) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.1fX", speed),
                            color = chrome,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .widthIn(min = if (compact) 30.dp else 52.dp)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                    FlatIcon(
                        icon = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        description = stringResource(R.string.player_fullscreen),
                        onClick = onFullscreen,
                        modifier = Modifier.size(if (compact) 30.dp else 38.dp),
                    )
                }
                }
            }
        }
    }
}

/** A small translucent chip that shows a real value and opens the panel behind it. */
@Composable
private fun ChromeChip(text: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.45f),
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 3.dp),
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** The aspect's own name, from its literal or its string resource. */
@Composable
private fun aspectText(aspect: PlayerAspect): String =
    aspect.literal ?: stringResource(aspect.labelRes)

/** A quiet icon button for the toolbar: no disc, no background, full touch target. */
@Composable
private fun FlatIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    circle: Boolean = true,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(38.dp)
            .then(
                if (circle) {
                    Modifier.background(Color(0xFF46464A), CircleShape)
                } else {
                    Modifier
                },
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun CircleIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(Color(0xFF7C3AED), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 48.dp,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    IconButton(
        onClick = {
            haptics.tick()
            onClick()
        },
        modifier = Modifier.size(size),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun SkipButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    IconButton(
        onClick = {
            haptics.tick()
            onClick()
        },
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.32f),
            modifier = Modifier.size(28.dp),
        )
    }
}

/** The progress bar: a thin track, a green played part, and a round thumb you can drag. */
@Composable
private fun ProScrubber(
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    onSeekStart: () -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = when {
        dragFraction != null -> dragFraction!!
        durationMs > 0L -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(modifier = modifier.height(38.dp), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L) {
                            onSeekStart()
                            onSeek((offset.x / size.width).coerceIn(0f, 1f))
                            onSeekFinished()
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (durationMs > 0L) {
                                onSeekStart()
                                dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                onSeek(dragFraction!!)
                            }
                        },
                        onDragEnd = {
                            dragFraction = null
                            onSeekFinished()
                        },
                        onDragCancel = {
                            dragFraction = null
                            onSeekFinished()
                        },
                        onHorizontalDrag = { change, _ ->
                            if (durationMs > 0L) {
                                val next = (change.position.x / size.width).coerceIn(0f, 1f)
                                dragFraction = next
                                onSeek(n= Icons.Filled.VolumeUp,
            onChange = onVolume,
            alpha = railAlpha,
            onTouch = { railsVisible = true; railTouchedAt = System.currentTimeMillis() },
            onDragging = { railDragging = it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(top = 64.dp, bottom = 108.dp),
        )
                // The end rail, stacked the way the reference stacks it: the bare rotate arrow, the
        // padlock, the expand square, the bare menu glyph. The volume slider has its own
        // rail on the picture's edge.
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 56.dp, top = 72.dp, bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlatIcon(
                icon = Icons.Filled.ScreenRotation,
                description = stringResource(R.string.player_rotate),
                onClick = onRotate,
                circle = false,
            )
            FlatIcon(
                icon = Icons.Filled.Lock,
                description = stringResource(R.string.player_lock),
                onClick = onLock,
            )
            FlatIcon(
                icon = Icons.Filled.Fullscreen,
                description = stringResource(R.string.player_aspect),
                onClick = onAspect,
            )
            FlatIcon(
                icon = Icons.Filled.Menu,
                description = stringResource(R.string.player_menu),
                onClick = onMenu,
                circle = false,
            )
        }

        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            if (sleepLabel != null) {
                Text(
                    text = sleepLabel,
                    color = PlayerAccent,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            // The elapsed time, the bar and the total are laid out left to right, the way
            // the reference shows them, and the bubble above the thumb is placed in the same
            // left-to-right space the bar is drawn in. Without this the whole row was mirrored
            // by the Arabic layout, so the elapsed time sat on the right and the preview
            // bubble started from the right edge and then moved further right, off the screen
            // and away from his finger: the preview that went the wrong way.
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // His design spec: the total duration on the left, the current time on the
                // right, both kept left-to-right so the digits never mirror in Arabic.
                Text(
                    text = formatDuration(durationMs),
                    color = chrome,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.widthIn(min = 48.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                ) {
                    ProScrubber(
                        positionMs = if (dragging) {
                            scrubPreview?.positionMs ?: positionMs
                        } else {
                            positionMs
                        },
                        durationMs = durationMs,
                        accent = PlayerAccent,
                        onSeekStart = onSeekStart,
                        onSeek = onSeek,
                        onSeekFinished = onSeekFinished,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { barWidthPx = it.width.toFloat() },
                    )
                    val shown = scrubPreview
                    if (dragging && shown != null && barWidthPx > 0f) {
                        // The bubble is placed from the bar's own width and the very same
                        // fraction the knob is drawn from, then clamped at both ends: it
                        // tracks the knob instead of being a second, independent estimate.
                        val bubbleWidthPx = with(density) { 176.dp.toPx() }
                        val fraction = if (durationMs > 0L) {
                            (shown.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val left = (fraction * barWidthPx - bubbleWidthPx / 2f)
                            .coerceIn(0f, (barWidthPx - bubbleWidthPx).coerceAtLeast(0f))
                        val rise = if (bubbleHeightPx > 0f) {
                            bubbleHeightPx
                        } else {
                            with(density) { 140.dp.toPx() }
                        }
                        ScrubBubble(
                            frame = shown.frame,
                            positionMs = shown.positionMs,
                            deltaMs = shown.positionMs - positionMs,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { IntOffset(left.roundToInt(), -(rise + gapPx).toInt()) }
                                .onSizeChanged { bubbleHeightPx = it.height.toFloat() },
                        )
                    }
                }
                Text(
                    text = formatDuration((if (dragging) scrubPreview?.positionMs else positionMs) ?: positionMs),
                    color = chrome,
                    style = MaterialTheme.typography.labelMedium,
                    // A fixed width for both ends of the row: when the digits change from
                    // 4:04 to 30:32 the bar is not allowed to shrink and slide under the
                    // thumb he is holding.
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.widthIn(min = 48.dp),
                )
            }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
                // One row, three cells: the padlock at the start, the transport in the middle
                // cell that takes whatever is left, and the speed chip with the expand icon at
                // the end. Laid out this way the three cannot be drawn on top of each other,
                // which is what happened in portrait when the transport was centred over the
                // whole width and the end of the row was drawn over it.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                FlatIcon(
                    icon = Icons.Filled.LockOpen,
                    description = stringResource(R.string.player_lock),
                    onClick = onLock,
                    circle = false,
                    modifier = Modifier
                        .size(if (compact) 30.dp else 38.dp),
                )
                // The transport group sits in the middle of the row, in the reference's
                // order: ten back, previous, play, next, ten forward.
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(transportGap, Alignment.CenterHorizontally),
                ) {
                    StepButton(
                        icon = Icons.Filled.Replay10,
                        description = stringResource(R.string.player_back_10),
                        onClick = onBack10,
                        size = transportSize,
                    )
                    if (hasPrevious) {
                        SkipButton(
                            icon = Icons.Filled.SkipPrevious,
                            description = stringResource(R.string.player_previous),
                            enabled = true,
                            onClick = onPrevious,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(playSize)
                            .background(Color.White, CircleShape)
                            .clickable {
                                haptics.tick()
                                onTogglePlay()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.player_pause else R.string.cd_play,
                            ),
                            tint = PlayerAccent,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    if (hasNext) {
                        SkipButton(
                            icon = Icons.Filled.SkipNext,
                            description = stringResource(R.string.player_next),
                            enabled = true,
                            onClick = onNext,
                        )
                    }
                    StepButton(
                        icon = Icons.Filled.Forward10,
                        description = stringResource(R.string.player_forward_10),
                        onClick = onForward10,
                        size = transportSize,
                    )
                }

                // The end of the row: the speed chip, the picture size and the tools menu,
                // the same three the reference keeps at the bottom right.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chrome.copy(alpha = 0.14f),
                        onClick = onSpeed,
                        // Its own description, so the measurement table sees the speed
                        // control as a control and can prove where it sits.
                        modifier = Modifier.semantics {
                            contentDescription = speedLabel
                        },
                    ) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.1fX", speed),
                            color = chrome,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .widthIn(min = if (compact) 30.dp else 52.dp)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                    FlatIcon(
                        icon = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        description = stringResource(R.string.player_fullscreen),
                        onClick = onFullscreen,
                        modifier = Modifier.size(if (compact) 30.dp else 38.dp),
                    )
                }
                }
            }
        }
    }
}

/** A small translucent chip that shows a real value and opens the panel behind it. */
@Composable
private fun ChromeChip(text: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.45f),
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 3.dp),
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** The aspect's own name, from its literal or its string resource. */
@Composable
private fun aspectText(aspect: PlayerAspect): String =
    aspect.literal ?: stringResource(aspect.labelRes)

/** A quiet icon button for the toolbar: no disc, no background, full touch target. */
@Composable
private fun FlatIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    circle: Boolean = true,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(38.dp)
            .then(
                if (circle) {
                    Modifier.background(Color(0xFF46464A), CircleShape)
                } else {
                    Modifier
                },
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun CircleIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(Color(0xFF7C3AED), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 48.dp,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    IconButton(
        onClick = {
            haptics.tick()
            onClick()
        },
        modifier = Modifier.size(size),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun SkipButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    IconButton(
        onClick = {
            haptics.tick()
            onClick()
        },
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.32f),
            modifier = Modifier.size(28.dp),
        )
    }
}

/** The progress bar: a thin track, a green played part, and a round thumb you can drag. */
@Composable
private fun ProScrubber(
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    onSeekStart: () -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = when {
        dragFraction != null -> dragFraction!!
        durationMs > 0L -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(modifier = modifier.height(38.dp), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L) {
                            onSeekStart()
                            onSeek((offset.x / size.width).coerceIn(0f, 1f))
                            onSeekFinished()
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (durationMs > 0L) {
                                onSeekStart()
                                dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                onSeek(dragFraction!!)
                            }
                        },
                        onDragEnd = {
                            dragFraction = null
                            onSeekFinished()
                        },
                        onDragCancel = {
                            dragFraction = null
                            onSeekFinished()
                        },
                        onHorizontalDrag = { change, _ ->
                            if (durationMs > 0L) {
                                val next = (change.position.x / size.width).coerceIn(0f, 1f)
                                dragFraction = next
                                onSeek(next)
  ext)
                            }
                        },
                    )
                },
        ) {
            drawTrack(fraction, accent)
        }
    }
}

private fun DrawScope.drawTrack(fraction: Float, accent: Color) {
    val height = 5.dp.toPx()
    val thumb = 11.dp.toPx()
    val top = (size.height - height) / 2f
    val width = size.width
    drawRoundRect(
        color = Color.White.copy(alpha = 0.32f),
        topLeft = Offset(0f, top),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(0f, top),
        size = Size(width * fraction, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
    )
    drawCircle(
        color = accent,
        radius = thumb,
        center = Offset(width * fraction, size.height / 2f),
    )
    drawCircle(
        color = Color.White,
        radius = thumb * 0.45f,
        center = Offset(width * fraction, size.height / 2f),
    )
}

/** The little picture and time that ride above the thumb while scrubbing. */
@Composable
fun ScrubBubble(
    frame: Bitmap?,
    positionMs: Long,
    deltaMs: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.82f),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val image: ImageBitmap? = frame?.asImageBitmap()
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .height(74.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                if (image != null) {
                    androidx.compose.foundation.Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Text(
                text = buildString {
                    append(formatDuration(positionMs))
                    val sign = if (deltaMs >= 0) "+" else "-"
                    append("[$sign${formatDuration(kotlin.math.abs(deltaMs))}]")
                },
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** A dark translucent sheet that sits over the picture, like the reference menus. */
@Composable
fun PlayerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(bottom = 14.dp),
            )
            Box(modifier = Modifier.clickable(enabled = false) { }) {
                content()
            }
        }
    }
}

/** One option in a sheet: the chosen one is green. */
@Composable
fun SheetOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        color = if (selected) PlayerAccent else Color.White,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
    )
}

/**
 * One real edge slider: a thin rail, a knob that sits where the value is, the number under it
 * and the icon that says which control it is. Brightness and volume are the same control in
 * two places, so they share this one drawing and both are wired to the system control behind
 * them: dragging really changes the screen's brightness and really changes the media volume.
 */
@Composable
private fun EdgeSlider(
    value: Float,
    description: String,
    icon: ImageVector,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    onTouch: () -> Unit = {},
    onDragging: (Boolean) -> Unit = {},
) {
    val accent = PlayerAccent
    val shown = value.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(44.dp)
            .alpha(alpha),
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .weight(1f, fill = true)
                .heightIn(min = 56.dp, max = 140.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            onTouch()
                            onDragging(true)
                            onChange((1f - (offset.y / size.height)).coerceIn(0f, 1f))
                        },
                        onDragEnd = { onDragging(false) },
                        onDragCancel = { onDragging(false) },
                    ) { change, _ ->
                        change.consume()
                        onChange((1f - (change.position.y / size.height)).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onTouch()
                        onChange((1f - (offset.y / size.height)).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val railWidth = 4.dp.toPx()
                val knob = 9.dp.toPx()
                val top = knob
                val bottom = size.height - knob
                val x = size.width / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(x - railWidth / 2f, top),
                    size = Size(railWidth, bottom - top),
                    cornerRadius = CornerRadius(railWidth / 2f),
                )
                val filled = (bottom - top) * shown
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x - railWidth / 2f, bottom - filled),
                    size = Size(railWidth, filled),
                    cornerRadius = CornerRadius(railWidth / 2f),
                )
                drawCircle(color = Color.White, radius = knob, center = Offset(x, bottom - filled))
                drawCircle(color = accent, radius = knob * 0.55f, center = Offset(x, bottom - filled))
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Text(
            text = "${(shown * 100).toInt()}%",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

/** A horizontal slider with an icon on its end, used for volume and brightness. */
@Composable
fun LevelSlider(
    value: Float,
    icon: ImageVector,
    description: String,
    accent: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var current by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val next = (offset.x / size.width).coerceIn(0f, 1f)
                        current = next
                        onChange(next)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        val next = (change.position.x / size.width).coerceIn(0f, 1f)
                        current = next
                        onChange(next)
                    }
                },
        ) {
            val height = 4.dp.toPx()
            val top = (size.height - height) / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.32f),
                topLeft = Offset(0f, top),
                size = Size(size.width, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(0f, top),
                size = Size(size.width * current, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
            )
            drawCircle(
                color = accent,
                radius = 9.dp.toPx(),
                center = Offset(size.width * current, size.height / 2f),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** The row of round buttons inside a sheet. */
@Composable
fun SheetIconRow(
    items: List<Triple<ImageVector, String, () -> Unit>>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        items.forEach { (icon, description, onClick) ->
            CircleIcon(icon = icon, description = description, onClick = onClick)
        }
    }
}

/** A labelled icon used in the extra menu. */
@Composable
fun MenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) PlayerAccent else Color.White,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = if (selected) PlayerAccent else Color.White,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** The icons the extra menu offers, kept here so the player screen stays readable. */
object PlayerMenuIcons {
    val favourite: ImageVector = Icons.Filled.Favorite
    val notFavourite: ImageVector = Icons.Filled.FavoriteBorder
    val share: ImageVector = Icons.Filled.Share
    val delete: ImageVector = Icons.Filled.Delete
    val subtitles: ImageVector = Icons.Filled.Subtitles
    val volume: ImageVector = Icons.Filled.VolumeUp
    val brightness: ImageVector = Icons.Filled.WbSunny
    val queue: ImageVector = Icons.Filled.PlaylistPlay
    val float: ImageVector = Icons.Filled.PictureInPictureAlt
    val sleep: ImageVector = Icons.Filled.Bedtime
    val enhancer: ImageVector = Icons.Filled.AutoAwesome
    val pip: ImageVector = Icons.Filled.PictureInPictureAlt
    val repeat: ImageVector = Icons.Filled.Repeat
    val screenshot: ImageVector = Icons.Filled.PhotoCamera
    val rotateScreen: ImageVector = Icons.Filled.ScreenRotation
    val background: ImageVector = Icons.Filled.PlayArrow
    val fullscreen: ImageVector = Icons.Filled.Fullscreen
    val menu: ImageVector = Icons.Filled.MoreVert
    val spacerHeight = 10.dp
}

/** A small gap used inside sheets. */
@Composable
fun SheetGap() {
    Spacer(modifier = Modifier.height(PlayerMenuIcons.spacerHeight))
}

/** Kept for callers that only need the accent as a plain colour. */
val PlayerAccentColor: Color = PlayerAccent
                          }
                        },
                    )
                },
        ) {
            drawTrack(fraction, accent)
        }
    }
}

private fun DrawScope.drawTrack(fraction: Float, accent: Color) {
    val height = 5.dp.toPx()
    val thumb = 11.dp.toPx()
    val top = (size.height - height) / 2f
    val width = size.width
    drawRoundRect(
        color = Color.White.copy(alpha = 0.32f),
        topLeft = Offset(0f, top),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(0f, top),
        size = Size(width * fraction, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
    )
    drawCircle(
        color = accent,
        radius = thumb,
        center = Offset(width * fraction, size.height / 2f),
    )
    drawCircle(
        color = Color.White,
        radius = thumb * 0.45f,
        center = Offset(width * fraction, size.height / 2f),
    )
}

/** The little picture and time that ride above the thumb while scrubbing. */
@Composable
fun ScrubBubble(
    frame: Bitmap?,
    positionMs: Long,
    deltaMs: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.82f),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val image: ImageBitmap? = frame?.asImageBitmap()
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .height(74.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                if (image != null) {
                    androidx.compose.foundation.Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Text(
                text = buildString {
                    append(formatDuration(positionMs))
                    val sign = if (deltaMs >= 0) "+" else "-"
                    append("[$sign${formatDuration(kotlin.math.abs(deltaMs))}]")
                },
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** A dark translucent sheet that sits over the picture, like the reference menus. */
@Composable
fun PlayerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(bottom = 14.dp),
            )
            Box(modifier = Modifier.clickable(enabled = false) { }) {
                content()
            }
        }
    }
}

/** One option in a sheet: the chosen one is green. */
@Composable
fun SheetOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        color = if (selected) PlayerAccent else Color.White,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
    )
}

/**
 * One real edge slider: a thin rail, a knob that sits where the value is, the number under it
 * and the icon that says which control it is. Brightness and volume are the same control in
 * two places, so they share this one drawing and both are wired to the system control behind
 * them: dragging really changes the screen's brightness and really changes the media volume.
 */
@Composable
private fun EdgeSlider(
    value: Float,
    description: String,
    icon: ImageVector,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    onTouch: () -> Unit = {},
    onDragging: (Boolean) -> Unit = {},
) {
    val accent = PlayerAccent
    val shown = value.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(44.dp)
            .alpha(alpha),
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .weight(1f, fill = true)
                .heightIn(min = 56.dp, max = 140.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            onTouch()
                            onDragging(true)
                            onChange((1f - (offset.y / size.height)).coerceIn(0f, 1f))
                        },
                        onDragEnd = { onDragging(false) },
                        onDragCancel = { onDragging(false) },
                    ) { change, _ ->
                        change.consume()
                        onChange((1f - (change.position.y / size.height)).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onTouch()
                        onChange((1f - (offset.y / size.height)).coerceIn(0f, 1f))
                    }
                }
                // The slider's own touch area carries the description, so the measurement
                // sees the whole rail and not only the little icon under it. Without this a
                // rail could sit on top of an icon and the table would still read zero.
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val railWidth = 4.dp.toPx()
                val knob = 9.dp.toPx()
                val top = knob
                val bottom = size.height - knob
                val x = size.width / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(x - railWidth / 2f, top),
                    size = Size(railWidth, bottom - top),
                    cornerRadius = CornerRadius(railWidth / 2f),
                )
                val filled = (bottom - top) * shown
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x - railWidth / 2f, bottom - filled),
                    size = Size(railWidth, filled),
                    cornerRadius = CornerRadius(railWidth / 2f),
                )
                drawCircle(color = Color.White, radius = knob, center = Offset(x, bottom - filled))
                drawCircle(color = accent, radius = knob * 0.55f, center = Offset(x, bottom - filled))
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Text(
            text = "${(shown * 100).toInt()}%",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

/** A horizontal slider with an icon on its end, used for volume and brightness. */
@Composable
fun LevelSlider(
    value: Float,
    icon: ImageVector,
    description: String,
    accent: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var current by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val next = (offset.x / size.width).coerceIn(0f, 1f)
                        current = next
                        onChange(next)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        val next = (change.position.x / size.width).coerceIn(0f, 1f)
                        current = next
                        onChange(next)
                    }
                },
        ) {
            val height = 4.dp.toPx()
            val top = (size.height - height) / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.32f),
                topLeft = Offset(0f, top),
                size = Size(size.width, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(0f, top),
                size = Size(size.width * current, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
            )
            drawCircle(
                color = accent,
                radius = 9.dp.toPx(),
                center = Offset(size.width * current, size.height / 2f),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** The row of round buttons inside a sheet. */
@Composable
fun SheetIconRow(
    items: List<Triple<ImageVector, String, () -> Unit>>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        items.forEach { (icon, description, onClick) ->
            CircleIcon(icon = icon, description = description, onClick = onClick)
        }
    }
}

/** A labelled icon used in the extra menu. */
@Composable
fun MenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) PlayerAccent else Color.White,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = if (selected) PlayerAccent else Color.White,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** The icons the extra menu offers, kept here so the player screen stays readable. */
object PlayerMenuIcons {
    val favourite: ImageVector = Icons.Filled.Favorite
    val notFavourite: ImageVector = Icons.Filled.FavoriteBorder
    val share: ImageVector = Icons.Filled.Share
    val delete: ImageVector = Icons.Filled.Delete
    val subtitles: ImageVector = Icons.Filled.Subtitles
    val volume: ImageVector = Icons.Filled.VolumeUp
    val brightness: ImageVector = Icons.Filled.WbSunny
    val queue: ImageVector = Icons.Filled.PlaylistPlay
    val float: ImageVector = Icons.Filled.PictureInPictureAlt
    val sleep: ImageVector = Icons.Filled.Bedtime
    val enhancer: ImageVector = Icons.Filled.AutoAwesome
    val pip: ImageVector = Icons.Filled.PictureInPictureAlt
    val repeat: ImageVector = Icons.Filled.Repeat
    val screenshot: ImageVector = Icons.Filled.PhotoCamera
    val rotateScreen: ImageVector = Icons.Filled.ScreenRotation
    val background: ImageVector = Icons.Filled.PlayArrow
    val fullscreen: ImageVector = Icons.Filled.Fullscreen
    val menu: ImageVector = Icons.Filled.MoreVert
    val spacerHeight = 10.dp
}

/** A small gap used inside sheets. */
@Composable
fun SheetGap() {
    Spacer(modifier = Modifier.height(PlayerMenuIcons.spacerHeight))
}

/** Kept for callers that only need the accent as a plain colour. */
val PlayerAccentColor: Color = PlayerAccent
