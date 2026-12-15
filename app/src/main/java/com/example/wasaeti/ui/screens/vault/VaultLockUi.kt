package com.example.wasaeti.ui.screens.vault

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R

/** How the vault is unlocked. */
enum class LockMode { PATTERN, PIN }

/** The switch between a drawn pattern and a number pad. */
@Composable
fun LockModeSwitch(mode: LockMode, onChange: (LockMode) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = mode == LockMode.PATTERN,
            onClick = { onChange(LockMode.PATTERN) },
            label = { Text(text = stringResource(R.string.lock_mode_pattern)) },
        )
        FilterChip(
            selected = mode == LockMode.PIN,
            onClick = { onChange(LockMode.PIN) },
            label = { Text(text = stringResource(R.string.lock_mode_pin)) },
        )
    }
}

/**
 * A three by three pattern lock. The dots are hit by distance, not by the gesture
 * detector's slop, so a dot responds the moment a finger is on it; the line follows the
 * finger; a dot passed over on the way to another one is added automatically; and the
 * finger can leave the grid and come back without breaking the pattern.
 */
@Composable
fun PatternLock(
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    idleColor: Color? = null,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    // The lock screens draw the pad on the dark glass with the reference's purple, so those
    // colours come in from there; everywhere else keeps the theme's own.
    val accent = accentColor ?: MaterialTheme.colorScheme.primary
    val idle = idleColor ?: MaterialTheme.colorScheme.onSurfaceVariant
    val selected = remember { mutableStateListOf<Int>() }
    val pointer = remember { mutableStateOf<Offset?>(null) }
    val chosen = remember { BooleanArray(9) }

    // Two layers: the dots and the finished line only redraw when a dot is added, and the
    // line that follows the finger has its own layer. That keeps every finger move cheap.
    // The board is as large as the screen allows: never wider than 320dp, and never so tall
    // that it pushes the title, the dots or the switch off the bottom of a short phone.
    val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val boardSide = minOf(320.dp, (screenHeight * 0.42f).dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = boardSide)
            .aspectRatio(1f)
            // Without this the line that follows the finger paints outside the grid and
            // over whatever is around it.
            .clipToBounds()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val side = minOf(size.width, size.height).toFloat()
                        selected.clear()
                        chosen.fill(false)
                        pointer.value = down.position
                        dotAt(down.position, side)?.let { dot ->
                            selected.add(dot)
                            chosen[dot] = true
                            haptics.tick()
                        }
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            pointer.value = change.position
                            val hit = dotAt(change.position, side)
                            if (hit != null && !chosen[hit]) {
                                addWithSkipped(selected, hit)
                                chosen.fill(false)
                                selected.forEach { index -> chosen[index] = true }
                                haptics.tick()
                            }
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                        }
                        pointer.value = null
                        if (selected.size >= MIN_PATTERN) {
                            onComplete(selected.joinToString("-"))
                        }
                        selected.clear()
                        chosen.fill(false)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.minDimension / 3f
            val radius = step * 0.085f
            val stroke = step * 0.055f

            for (index in 0 until selected.size - 1) {
                val from = selected[index]
                val to = selected[index + 1]
                val startPoint = Offset(
                    x = step * (from % 3) + step / 2f,
                    y = step * (from / 3) + step / 2f,
                )
                val endPoint = Offset(
                    x = step * (to % 3) + step / 2f,
                    y = step * (to / 3) + step / 2f,
                )
                drawLine(
                    color = accent.copy(alpha = 0.22f),
                    start = startPoint,
                    end = endPoint,
                    strokeWidth = stroke * 2.4f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = accent,
                    start = startPoint,
                    end = endPoint,
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }

            for (index in 0 until 9) {
                val point = Offset(
                    x = step * (index % 3) + step / 2f,
                    y = step * (index / 3) + step / 2f,
                )
                if (chosen[index]) {
                    drawCircle(
                        color = accent.copy(alpha = 0.20f),
                        radius = radius * 2.6f,
                        center = point,
                    )
                    drawCircle(color = accent, radius = radius * 1.35f, center = point)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = radius * 0.45f,
                        center = point,
                    )
                } else {
                    drawCircle(
                        color = idle.copy(alpha = 0.30f),
                        radius = radius,
                        center = point,
                        style = Stroke(width = stroke * 0.8f),
                    )
                    drawCircle(color = idle.copy(alpha = 0.18f), radius = radius * 0.55f, center = point)
                }
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val current = pointer.value ?: return@Canvas
            val last = selected.lastOrNull() ?: return@Canvas
            val step = size.minDimension / 3f
            val stroke = step * 0.055f
            val startPoint = Offset(
                x = step * (last % 3) + step / 2f,
                y = step * (last / 3) + step / 2f,
            )
            drawLine(
                color = accent.copy(alpha = 0.55f),
                start = startPoint,
                end = Offset(
                    current.x.coerceIn(0f, size.width),
                    current.y.coerceIn(0f, size.height),
                ),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** The dot under a finger, if any, measured from the dot's centre. */
internal fun dotAt(position: Offset, side: Float): Int? {
    if (side <= 0f) return null
    val step = side / 3f
    val column = (position.x / step).toInt()
    val row = (position.y / step).toInt()
    if (column !in 0..2 || row !in 0..2) return null
    val centre = Offset(step * column + step / 2f, step * row + step / 2f)
    val distance = (position - centre).getDistance()
    return if (distance <= step * 0.42f) row * 3 + column else null
}

/**
 * Adds [index], and first the dot it jumps over when it is directly between the last dot
 * and this one, so a line never skips a dot it crossed.
 */
internal fun addWithSkipped(selected: MutableList<Int>, index: Int) {
    val last = selected.lastOrNull()
    if (last != null) {
        skippedDot(last, index)?.let { middle ->
            if (!selected.contains(middle)) selected.add(middle)
        }
    }
    selected.add(index)
}

internal fun skippedDot(from: Int, to: Int): Int? {
    val rowFrom = from / 3
    val columnFrom = from % 3
    val rowTo = to / 3
    val columnTo = to % 3
    val rowDelta = rowTo - rowFrom
    val columnDelta = columnTo - columnFrom
    val straight = (rowDelta == 0 && kotlin.math.abs(columnDelta) == 2) ||
        (columnDelta == 0 && kotlin.math.abs(rowDelta) == 2) ||
        (kotlin.math.abs(rowDelta) == 2 && kotlin.math.abs(columnDelta) == 2)
    if (!straight) return null
    return ((rowFrom + rowTo) / 2) * 3 + ((columnFrom + columnTo) / 2)
}

private const val MIN_PATTERN = 4

/** The number pad used for a numeric vault password. */
@Composable
fun NumberPad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Every digit gives the phone's own short tick, through the app's haptic switch.
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                row.forEach { digit ->
                    KeypadKey(
                        label = digit.toString(),
                        onClick = {
                            haptics.tick()
                            onDigit(digit)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            Box(modifier = Modifier.weight(1f))
            KeypadKey(
                label = "0",
                onClick = {
                    haptics.tick()
                    onDigit('0')
                },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Backspace,
                        contentDescription = stringResource(R.string.lock_delete),
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadKey(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        // The key takes the width the row gives it and stays round, so the pad grows with
        // the screen instead of sitting at a fixed 54dp in the middle of a big one.
        modifier = modifier
            .aspectRatio(1f)
            .heightIn(max = 76.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** The row of dots that shows how many digits have been typed, without showing them. */
@Composable
fun PinDots(length: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(length) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}
