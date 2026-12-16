package com.example.wasaeti.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.example.wasaeti.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The small window the film shrinks into when he leaves the player. It is the same player
 * the full screen used - it never builds one - so the film carries on from where it was.
 *
 * It can be dragged with one finger, pinched to a bigger or smaller size while keeping the
 * film's own shape, and it settles against the nearest side when he lets go. It is never
 * allowed off the screen and there is only ever one of them.
 */
@Composable
fun MiniPlayerWindow(
    player: Player?,
    title: String,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (player == null) return
    val density = LocalDensity.current
    val aspect = remember(player) {
        val size = player.videoSize
        if (size.height > 0) size.width.toFloat() / size.height.toFloat() else 16f / 9f
    }
    var widthDp by remember { mutableFloatStateOf(180f) }
    var offsetX by remember { mutableFloatStateOf(-1f) }
    var offsetY by remember { mutableFloatStateOf(-1f) }
    var isPlaying by remember { mutableStateOf(player.isPlaying) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWidthDp = maxWidth.value
        val maxHeightDp = maxHeight.value
        val minWidth = 120f
        val maxWidthAllowed = (maxWidthDp * 0.7f).coerceAtMost(320f)
        val width = widthDp.coerceIn(minWidth, maxWidthAllowed.coerceAtLeast(minWidth))
        val height = width / aspect
        // First appearance: bottom-right, the way a small window usually sits.
        if (offsetX < 0f) offsetX = (maxWidthDp - width - 12f).coerceAtLeast(0f)
        if (offsetY < 0f) offsetY = (maxHeightDp - height - 96f).coerceAtLeast(0f)

        fun clamp(x: Float, y: Float): Pair<Float, Float> = Pair(
            x.coerceIn(0f, (maxWidthDp - width).coerceAtLeast(0f)),
            y.coerceIn(0f, (maxHeightDp - height).coerceAtLeast(0f)),
        )

        Box(
            modifier = Modifier
                .width(width.dp)
                .height(height.dp)
                .offset { IntOffset(offsetX.dp.roundToPx(), offsetY.dp.roundToPx()) }
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                // One finger moves it; letting go settles it against the nearest side.
                .pointerInput(width, maxWidthDp, maxHeightDp) {
                    detectDragGestures(
                        onDragEnd = {
                            val (x, y) = clamp(offsetX, offsetY)
                            val mid = (maxWidthDp - width) / 2f
                            offsetX = if (x < mid) 0f else (maxWidthDp - width).coerceAtLeast(0f)
                            offsetY = y
                        },
                    ) { change, drag ->
                        change.consume()
                        val (x, y) = clamp(offsetX + drag.x / density.density, offsetY + drag.y / density.density)
                        offsetX = x
                        offsetY = y
                    }
                }
                // Two fingers change the size, keeping the film's shape.
                .pointerInput(maxWidthDp, minWidth, maxWidthAllowed) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var previousDistance = 0f
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                val first = pressed[0].position
                                val second = pressed[1].position
                                val distance = (first - second).getDistance()
                                if (previousDistance > 0f) {
                                    val scale = distance / previousDistance
                                    widthDp = (widthDp * scale).coerceIn(minWidth, maxWidthAllowed.coerceAtLeast(minWidth))
                                }
                                previousDistance = distance
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .clickable(onClick = onRestore),
        ) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false
                        keepScreenOn = true
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { view -> view.player = player },
                modifier = Modifier.fillMaxSize(),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MiniControl(
                    icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    description = stringResource(if (isPlaying) R.string.player_pause else R.string.cd_play),
                ) {
                    if (player.isPlaying) player.pause() else player.play()
                    isPlaying = player.isPlaying
                }
                MiniControl(
                    icon = Icons.Filled.Close,
                    description = stringResource(R.string.player_close_float),
                ) { onClose() }
            }
        }
    }
}

@Composable
private fun MiniControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}
