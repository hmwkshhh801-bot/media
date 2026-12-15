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

/** The picture colour used for the progress bar and every active element. */
// The green his reference draws: sampled from the bar and knob of image one (24, 216, 152).
val PlayerAccent = Color(0xFF18D898)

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
    val gapPx = with(density) { 10.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Every control stays clear of the edges and of the status and navigation bars,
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

        // Volume on the start edge and brightness on the end edge, each on its own side of
        // the picture as the reference draws them, instead of crammed into the bottom row.
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            FlatIcon(
                icon = Icons.Filled.Crop,
                description = stringResource(R.string.player_aspect),
                onClick = onAspect,
            )
            VerticalLevel(
                value = volume,
                description = stringResource(R.string.player_volume),
                icon = Icons.Filled.VolumeUp,
                onChange = onVolume,
            )
        }

        // The end rail, stacked the way the reference stacks it: rotate at the top, then
        // the lock, then the picture-shape control, with the brightness slider under them.
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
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
            // The small empty ring his image draws between the lock and the expand square.
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(1.5.dp, chrome.copy(alpha = 0.7f), CircleShape),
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
            VerticalLevel(
                value = brightness,
                description = stringResource(R.string.player_brightness),
                icon = Icons.Filled.WbSunny,
                onChange = onBrightness,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(chromeBack)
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
                Text(
                    text = formatDuration((if (dragging) scrubPreview?.positionMs else positionMs) ?: positionMs),
                    color = chrome,
                    style = MaterialTheme.typography.labelMedium,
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
                    text = formatDuration(durationMs),
                    color = chrome,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                FlatIcon(
                    icon = Icons.Filled.LockOpen,
                    description = stringResource(R.string.player_lock),
                    onClick = onLock,
                    circle = false,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                // The transport group sits in the middle of the row, in the reference's
                // order: ten back, previous, play, next, ten forward.
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StepButton(
                        icon = Icons.Filled.Replay10,
                        description = stringResource(R.string.player_back_10),
                        onClick = onBack10,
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
                            .size(52.dp)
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
                            tint = Color(0xFF111318),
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
                    )
                }

                // The end of the row: the speed chip, the picture size and the tools menu,
                // the same three the reference keeps at the bottom right.
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chrome.copy(alpha = 0.14f),
                        onClick = onSpeed,
                    ) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.1fX", speed),
                            color = chrome,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                    FlatIcon(
                        icon = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        description = stringResource(R.string.player_fullscreen),
                        onClick = onFullscreen,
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
private fun StepButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    IconButton(
        onClick = {
            haptics.tick()
            onClick()
        },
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
 * A short vertical slider with its icon under it, drawn over the picture. Dragging up
 * raises the level; the value is read from the real system on the way in.
 */
@Composable
private fun VerticalLevel(
    value: Float,
    description: String,
    icon: ImageVector,
    onChange: (Float) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(112.dp)
                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val fraction = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                        onChange(fraction.coerceIn(0.01f, 1f))
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(value.coerceIn(0f, 1f))
                    .background(PlayerAccent.copy(alpha = 0.55f), RoundedCornerShape(50)),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(18.dp),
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
