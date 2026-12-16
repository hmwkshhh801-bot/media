package com.example.wasaeti.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R
import com.example.wasaeti.ui.components.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The touch layer both players sit under: a tap shows or hides the controls, a double tap
 * starts or pauses, a horizontal drag scrubs with a live preview, a vertical drag changes
 * the brightness on the left half and the volume on the right half, and two fingers pinch
 * the picture larger. While the picture is enlarged a single finger moves it instead of
 * scrubbing, so the pinch does not fight the seek.
 * It draws its own small indicator so a gesture always shows what it is changing.
 */
@Composable
fun PlayerGestureLayer(
    enabled: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    zoomed: Boolean,
    onTap: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    onSeekCancel: () -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    /** The live level of a vertical drag, so the edge rail can follow his finger. */
    onBrightnessLevel: (Float) -> Unit = {},
    onVolumeLevel: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    var indicator by remember { mutableStateOf<GestureIndicator?>(null) }
    val brightnessLabel = stringResource(R.string.player_brightness)
    val volumeLabel = stringResource(R.string.player_volume)

    // Read through the newest value instead of restarting the gesture detectors: a drag has
    // to start from the position showing now, not from the one that was showing when the
    // layer was built, which is what made a scrub jump back to an old second.
    val positionNow by rememberUpdatedState(currentPositionMs)
    val durationNow by rememberUpdatedState(durationMs)
    val playingNow by rememberUpdatedState(isPlaying)
    val zoomedNow by rememberUpdatedState(zoomed)
    val onTapNow by rememberUpdatedState(onTap)
    val onTogglePlayNow by rememberUpdatedState(onTogglePlay)
    val onSeekPreviewNow by rememberUpdatedState(onSeekPreview)
    val onSeekCommitNow by rememberUpdatedState(onSeekCommit)
    val onSeekCancelNow by rememberUpdatedState(onSeekCancel)
    val onPanNow by rememberUpdatedState(onPan)
    val onZoomNow by rememberUpdatedState(onZoom)
    val onBrightnessLevelNow by rememberUpdatedState(onBrightnessLevel)
    val onVolumeLevelNow by rememberUpdatedState(onVolumeLevel)

    LaunchedEffect(indicator) {
        if (indicator != null) {
            delay(900)
            indicator = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onTapNow() },
                    onDoubleTap = {
                        onTogglePlayNow()
                        indicator = GestureIndicator.PlayPause(!playingNow)
                    },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var axis = GestureAxis.NONE
                var dx = 0f
                var dy = 0f
                var startPosition = 0L
                var startValue = 0f
                var target = 0L
                val slop = 16.dp.toPx()

                detectDragGestures(
                    onDragStart = { start ->
                        axis = GestureAxis.NONE
                        dx = 0f
                        dy = 0f
                        startPosition = positionNow
                        target = positionNow
                        startValue = if (start.x < size.width / 2f) {
                            readBrightness(context)
                        } else {
                            readVolume(context)
                        }
                    },
                    onDragEnd = {
                        when (axis) {
                            GestureAxis.SEEK -> onSeekCommitNow(target)
                            GestureAxis.BRIGHTNESS, GestureAxis.VOLUME, GestureAxis.PAN -> Unit
                            GestureAxis.NONE -> onSeekCancelNow()
                        }
                        axis = GestureAxis.NONE
                        indicator = null
                    },
                    onDragCancel = {
                        if (axis == GestureAxis.SEEK) onSeekCancelNow()
                        axis = GestureAxis.NONE
                        indicator = null
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dx += dragAmount.x
                        dy += dragAmount.y
                        if (axis == GestureAxis.NONE) {
                            if (abs(dx) + abs(dy) < slop) return@detectDragGestures
                            axis = when {
                                // An enlarged picture moves under the finger; a seek here
                                // would jump the video every time he repositions it.
                                zoomedNow -> GestureAxis.PAN
                                abs(dx) > abs(dy) -> GestureAxis.SEEK
                                change.position.x < size.width / 2f -> GestureAxis.BRIGHTNESS
                                else -> GestureAxis.VOLUME
                            }
                        }
                        when (axis) {
                            GestureAxis.SEEK -> {
                                if (durationNow <= 0L) return@detectDragGestures
                                val span = durationNow.coerceAtLeast(1L).toFloat()
                                target = (startPosition + (dx / size.width.toFloat()) * span)
                                    .toLong()
                                    .coerceIn(0L, durationNow)
                                onSeekPreviewNow(target)
                                indicator = GestureIndicator.Seek(target, durationNow)
                            }
                            GestureAxis.BRIGHTNESS -> {
                                val value = (startValue - dy / size.height.toFloat()).coerceIn(0.01f, 1f)
                                writeBrightness(context, value)
                                // His 2:43am spec: no centre panel and no hint text. The
                                // rail on the edge is the whole indicator.
                                onBrightnessLevelNow(value)
                            }
                            GestureAxis.VOLUME -> {
                                val value = (startValue - dy / size.height.toFloat()).coerceIn(0f, 1f)
                                writeVolume(context, value)
                                onVolumeLevelNow(value)
                            }
                            GestureAxis.PAN -> onPanNow(dragAmount.x, dragAmount.y)
                            GestureAxis.NONE -> Unit
                        }
                    },
                )
            }
            // Declared last so it sees the pointers first and can claim a two-finger pinch
            // before the drag detector turns it into a seek.
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (zoomChange != 1f || pan != Offset.Zero) {
                                onZoomNow(zoomChange, pan.x, pan.y)
                            }
                            event.changes.forEach { change ->
                                if (change.pressed) change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    )

    AnimatedVisibility(
        visible = indicator != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            val shown = indicator
            if (shown != null) {
                Row(
                    modifier = Modifier
                        .background(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (shown) {
                        is GestureIndicator.Seek -> {
                            Icon(
                                imageVector = if (shown.targetMs >= positionNow) {
                                    Icons.Filled.FastForward
                                } else {
                                    Icons.Filled.FastRewind
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "${formatDuration(shown.targetMs)} / ${formatDuration(shown.durationMs)}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        is GestureIndicator.Level -> {
                            Icon(
                                imageVector = shown.icon,
                                contentDescription = shown.label,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "${shown.label} ${(shown.value * 100).roundToInt()}%",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        is GestureIndicator.PlayPause -> {
                            Icon(
                                imageVector = if (shown.playing) {
                                    Icons.Filled.PlayArrow
                                } else {
                                    Icons.Filled.Pause
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The scale and the offset of an enlarged picture, kept for the whole visit to the player.
 * The offset is held inside the picture, so it can never be dragged off the screen and
 * leave him looking at black.
 */
@Stable
class VideoZoom internal constructor() {

    var scale by mutableFloatStateOf(MIN)
        private set
    var offsetX by mutableFloatStateOf(0f)
        private set
    var offsetY by mutableFloatStateOf(0f)
        private set

    private var widthPx by mutableIntStateOf(0)
    private var heightPx by mutableIntStateOf(0)

    val zoomed: Boolean get() = scale > MIN + 0.01f

    fun onSize(width: Int, height: Int) {
        widthPx = width
        heightPx = height
        offsetX = clampX(offsetX, scale)
        offsetY = clampY(offsetY, scale)
    }

    /** A pinch: [factor] is the change in finger spread, [dx] and [dy] where it moved. */
    fun zoomBy(factor: Float, dx: Float, dy: Float) {
        val next = (scale * factor).coerceIn(MIN, MAX)
        scale = next
        if (next <= MIN + 0.01f) {
            offsetX = 0f
            offsetY = 0f
        } else {
            offsetX = clampX(offsetX + dx, next)
            offsetY = clampY(offsetY + dy, next)
        }
    }

    /** One finger on an enlarged picture moves it. */
    fun panBy(dx: Float, dy: Float) {
        if (!zoomed) return
        offsetX = clampX(offsetX + dx, scale)
        offsetY = clampY(offsetY + dy, scale)
    }

    fun reset() {
        scale = MIN
        offsetX = 0f
        offsetY = 0f
    }

    private fun clampX(value: Float, scale: Float): Float {
        val limit = (scale - MIN) * widthPx / 2f
        return if (limit <= 0f) 0f else value.coerceIn(-limit, limit)
    }

    private fun clampY(value: Float, scale: Float): Float {
        val limit = (scale - MIN) * heightPx / 2f
        return if (limit <= 0f) 0f else value.coerceIn(-limit, limit)
    }

    companion object {
        const val MIN = 1f
        const val MAX = 4f
    }
}

@Composable
fun rememberVideoZoom(): VideoZoom = remember { VideoZoom() }

/** Draws a video surface at its current zoom and keeps the zoom's size in step with it. */
fun Modifier.videoZoom(zoom: VideoZoom): Modifier = this
    .onSizeChanged { zoom.onSize(it.width, it.height) }
    .graphicsLayer {
        scaleX = zoom.scale
        scaleY = zoom.scale
        translationX = zoom.offsetX
        translationY = zoom.offsetY
    }

private enum class GestureAxis { NONE, SEEK, BRIGHTNESS, VOLUME, PAN }

private sealed interface GestureIndicator {
    data class Seek(val targetMs: Long, val durationMs: Long) : GestureIndicator
    data class Level(val value: Float, val icon: ImageVector, val label: String) : GestureIndicator
    data class PlayPause(val playing: Boolean) : GestureIndicator
}

private fun readBrightness(context: Context): Float {
    val activity = context as? Activity ?: return 0.5f
    val value = activity.window?.attributes?.screenBrightness ?: -1f
    return if (value < 0f) 0.5f else value.coerceIn(0.01f, 1f)
}

private fun writeBrightness(context: Context, value: Float) {
    val activity = context as? Activity ?: return
    runCatching {
        val attributes = activity.window.attributes
        attributes.screenBrightness = value.coerceIn(0.01f, 1f)
        activity.window.attributes = attributes
    }
}

private fun audioManager(context: Context): AudioManager? =
    context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

private fun readVolume(context: Context): Float {
    val manager = audioManager(context) ?: return 0f
    val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    return manager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
}

private fun writeVolume(context: Context, value: Float) {
    val manager = audioManager(context) ?: return
    val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    runCatching {
        manager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            (value.coerceIn(0f, 1f) * max).roundToInt(),
            0,
        )
    }
}
