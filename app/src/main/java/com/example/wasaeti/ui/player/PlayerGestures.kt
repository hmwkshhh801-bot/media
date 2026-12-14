package com.example.wasaeti.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R
import com.example.wasaeti.ui.components.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The touch layer both players sit under: a tap shows or hides the controls, a double tap on
 * the left or right side jumps back or forward, a horizontal drag scrubs with a live preview,
 * and a vertical drag changes the brightness on the left half and the volume on the right half.
 * It draws its own small indicator so a gesture always shows what it is changing.
 */
@Composable
fun PlayerGestureLayer(
    enabled: Boolean,
    seekStepMs: Long,
    currentPositionMs: Long,
    durationMs: Long,
    onTap: () -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    onSeekCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var indicator by remember { mutableStateOf<GestureIndicator?>(null) }
    val brightnessLabel = stringResource(R.string.player_brightness)
    val volumeLabel = stringResource(R.string.player_volume)

    LaunchedEffect(indicator) {
        if (indicator != null) {
            delay(900)
            indicator = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(enabled, seekStepMs, durationMs) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { offset ->
                        if (durationMs <= 0L) return@detectTapGestures
                        val forward = offset.x > size.width / 2f
                        val target = (currentPositionMs + if (forward) seekStepMs else -seekStepMs)
                            .coerceIn(0L, durationMs)
                        onSeekCommit(target)
                        indicator = GestureIndicator.Seek(target, durationMs)
                    },
                )
            }
            .pointerInput(enabled, durationMs) {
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
                        startPosition = currentPositionMs
                        target = currentPositionMs
                        startValue = if (start.x < size.width / 2f) {
                            readBrightness(context)
                        } else {
                            readVolume(context)
                        }
                    },
                    onDragEnd = {
                        when (axis) {
                            GestureAxis.SEEK -> onSeekCommit(target)
                            GestureAxis.BRIGHTNESS, GestureAxis.VOLUME -> Unit
                            GestureAxis.NONE -> onSeekCancel()
                        }
                        axis = GestureAxis.NONE
                        indicator = null
                    },
                    onDragCancel = {
                        if (axis == GestureAxis.SEEK) onSeekCancel()
                        axis = GestureAxis.NONE
                        indicator = null
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dx += dragAmount.x
                        dy += dragAmount.y
                        if (axis == GestureAxis.NONE) {
                            if (abs(dx) + abs(dy) < slop) return@detectDragGestures
                            axis = if (abs(dx) > abs(dy)) {
                                GestureAxis.SEEK
                            } else if (change.position.x < size.width / 2f) {
                                GestureAxis.BRIGHTNESS
                            } else {
                                GestureAxis.VOLUME
                            }
                        }
                        when (axis) {
                            GestureAxis.SEEK -> {
                                if (durationMs <= 0L) return@detectDragGestures
                                val span = durationMs.coerceAtLeast(1L).toFloat()
                                target = (startPosition + (dx / size.width.toFloat()) * span)
                                    .toLong()
                                    .coerceIn(0L, durationMs)
                                onSeekPreview(target)
                                indicator = GestureIndicator.Seek(target, durationMs)
                            }
                            GestureAxis.BRIGHTNESS -> {
                                val value = (startValue - dy / size.height.toFloat()).coerceIn(0.01f, 1f)
                                writeBrightness(context, value)
                                indicator = GestureIndicator.Level(
                                    value = value,
                                    icon = Icons.Filled.BrightnessMedium,
                                    label = brightnessLabel,
                                )
                            }
                            GestureAxis.VOLUME -> {
                                val value = (startValue - dy / size.height.toFloat()).coerceIn(0f, 1f)
                                writeVolume(context, value)
                                indicator = GestureIndicator.Level(
                                    value = value,
                                    icon = Icons.Filled.VolumeUp,
                                    label = volumeLabel,
                                )
                            }
                            GestureAxis.NONE -> Unit
                        }
                    },
                )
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
                                imageVector = if (shown.targetMs >= currentPositionMs) {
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
                    }
                }
            }
        }
    }
}

private enum class GestureAxis { NONE, SEEK, BRIGHTNESS, VOLUME }

private sealed interface GestureIndicator {
    data class Seek(val targetMs: Long, val durationMs: Long) : GestureIndicator
    data class Level(val value: Float, val icon: ImageVector, val label: String) : GestureIndicator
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
