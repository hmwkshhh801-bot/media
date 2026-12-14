package com.example.wasaeti.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R

/**
 * What sits under the video when the phone is upright: the file name, the line with its
 * quality, length, size and format, the eight tools the design draws, and the next file.
 * Every button here opens the same panel or runs the same command the fullscreen player
 * already uses, so portrait adds no second way of doing anything.
 */
@Composable
fun PortraitPlayerPanel(
    title: String,
    infoLine: String,
    nextName: String?,
    repeatLabel: String?,
    modifier: Modifier = Modifier,
    onSpeed: () -> Unit,
    onSubtitles: () -> Unit,
    onAudio: () -> Unit,
    onAspect: () -> Unit,
    onSleep: () -> Unit,
    onLock: () -> Unit,
    onScreenshot: () -> Unit,
    onRepeat: () -> Unit,
    onOpenNext: () -> Unit,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = infoLine,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolButton(
                label = stringResource(R.string.player_speed),
                icon = Icons.Filled.Speed,
                onClick = onSpeed,
                modifier = Modifier.weight(1f),
            )
            ToolButton(
                label = stringResource(R.string.player_subtitles),
                icon = Icons.Filled.Subtitles,
                onClick = onSubtitles,
                modifier = Modifier.weight(1f),
            )
            ToolButton(
                label = stringResource(R.string.player_volume),
                icon = Icons.Filled.VolumeUp,
                onClick = onAudio,
                modifier = Modifier.weight(1f),
            )
            ToolButton(
                label = stringResource(R.string.player_aspect),
                icon = Icons.Filled.AspectRatio,
                onClick = onAspect,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolButton(
                label = stringResource(R.string.music_sleep),
                icon = Icons.Filled.Bedtime,
                onClick = onSleep,
                modifier = Modifier.weight(1f),
            )
            ToolButton(
                label = stringResource(R.string.player_lock),
                icon = Icons.Filled.Lock,
                onClick = onLock,
                modifier = Modifier.weight(1f),
            )
            ToolButton(
                label = stringResource(R.string.player_screenshot),
                icon = Icons.Filled.PhotoCamera,
                onClick = onScreenshot,
                modifier = Modifier.weight(1f),
            )
            ToolButton(
                label = repeatLabel ?: stringResource(R.string.music_repeat),
                icon = Icons.Filled.Repeat,
                onClick = onRepeat,
                modifier = Modifier.weight(1f),
            )
        }

        if (nextName != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.player_next_file),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenNext),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = nextName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One tool: an icon over its Arabic name, never smaller than the 48dp touch target. */
@Composable
private fun ToolButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
