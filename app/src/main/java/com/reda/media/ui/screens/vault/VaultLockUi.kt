package com.reda.media.ui.screens.vault

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reda.media.R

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
 * A three by three pattern lock. Dragging over a dot adds it to the pattern; the dots
 * light up and a line follows the finger. Releasing reports the pattern as "0-4-8".
 */
@Composable
fun PatternLock(
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember { mutableStateOf<List<Int>>(emptyList()) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    val accent = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        selected = emptyList()
                        pointer = offset
                        cellAt(offset, size.width.toFloat(), size.height.toFloat())?.let {
                            selected = listOf(it)
                        }
                    },
                    onDrag = { change, _ ->
                        pointer = change.position
                        val cell = cellAt(change.position, size.width.toFloat(), size.height.toFloat())
                        if (cell != null && !selected.contains(cell)) {
                            selected = selected + cell
                        }
                    },
                    onDragEnd = {
                        if (selected.size >= MIN_PATTERN) onComplete(selected.joinToString("-"))
                        selected = emptyList()
                    },
                    onDragCancel = { selected = emptyList() },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            val step = size.width / 3f
            val radius = step * 0.12f
            val points = (0 until 9).map { index ->
                Offset(
                    x = step * (index % 3) + step / 2f,
                    y = step * (index / 3) + step / 2f,
                )
            }
            selected.zipWithNext().forEach { (from, to) ->
                drawLine(
                    color = accent,
                    start = points[from],
                    end = points[to],
                    strokeWidth = with(density) { 6.dp.toPx() },
                    cap = StrokeCap.Round,
                )
            }
            points.forEachIndexed { index, point ->
                val isSelected = selected.contains(index)
                drawCircle(
                    color = if (isSelected) accent else idle.copy(alpha = 0.35f),
                    radius = if (isSelected) radius * 1.5f else radius,
                    center = point,
                )
            }
        }
    }
}

private fun cellAt(position: Offset, width: Float, height: Float): Int? {
    if (width <= 0f || height <= 0f) return null
    val column = (position.x / (width / 3f)).toInt()
    val row = (position.y / (height / 3f)).toInt()
    if (column !in 0..2 || row !in 0..2) return null
    return row * 3 + column
}

private const val MIN_PATTERN = 4

/** The number pad used for a numeric vault password. */
@Composable
fun NumberPad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { digit ->
                    KeypadKey(
                        label = digit.toString(),
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.weight(1f))
            KeypadKey(
                label = "0",
                onClick = { onDigit('0') },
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
        modifier = modifier.size(64.dp),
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
