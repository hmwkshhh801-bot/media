package com.example.wasaeti.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Crop32
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wasaeti.R

/**
 * The aspect ratio panel. It covers the starting side of the screen and leaves the
 * video visible on the other side, so a choice can be judged while it is being made.
 * The chosen entry is drawn in the app's own accent colour.
 */
@Composable
fun AspectRatioSheet(
    selected: AspectRatioOption,
    onSelect: (AspectRatioOption) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val idle = Color.White

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(Color.Black.copy(alpha = 0.94f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = idle,
                    )
                }
                Text(
                    text = stringResource(R.string.aspect_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = idle,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            GroupTitle(text = stringResource(R.string.aspect_group_common))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SHARED_OPTIONS.forEach { option ->
                    IconOption(
                        option = option,
                        selected = option == selected,
                        accent = accent,
                        onClick = { onSelect(option) },
                    )
                }
            }

            GroupTitle(text = stringResource(R.string.aspect_group_immersive))
            RatioRow(
                options = IMMERSIVE_RATIOS,
                selected = selected,
                accent = accent,
                onSelect = onSelect,
            )

            GroupTitle(text = stringResource(R.string.aspect_group_film))
            RatioRow(
                options = FILM_RATIOS,
                selected = selected,
                accent = accent,
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
    )
}

@Composable
private fun IconOption(
    option: AspectRatioOption,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val tint = if (selected) accent else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 28.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = tint,
                    shape = RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = option.icon(),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = stringResource(option.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun RatioRow(
    options: List<AspectRatioOption>,
    selected: AspectRatioOption,
    accent: Color,
    onSelect: (AspectRatioOption) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        options.forEach { option ->
            Text(
                text = stringResource(option.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                color = if (option == selected) accent else Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }
    }
}

private fun AspectRatioOption.icon(): ImageVector = when (this) {
    AspectRatioOption.FIT_HORIZONTAL -> Icons.Filled.Straighten
    AspectRatioOption.STRETCH -> Icons.Filled.Crop32
    AspectRatioOption.ORIGINAL -> Icons.Filled.Hd
    AspectRatioOption.FULL -> Icons.Filled.Fullscreen
    else -> Icons.Filled.AspectRatio
}

private val SHARED_OPTIONS = listOf(
    AspectRatioOption.FIT_HORIZONTAL,
    AspectRatioOption.STRETCH,
    AspectRatioOption.ORIGINAL,
    AspectRatioOption.FULL,
    AspectRatioOption.CROP,
)

private val IMMERSIVE_RATIOS = listOf(
    AspectRatioOption.RATIO_20_9,
    AspectRatioOption.RATIO_19_5_9,
    AspectRatioOption.RATIO_4_3,
    AspectRatioOption.RATIO_16_9,
    AspectRatioOption.RATIO_18_9,
)

private val FILM_RATIOS = listOf(
    AspectRatioOption.RATIO_2_39,
    AspectRatioOption.RATIO_2_35,
    AspectRatioOption.RATIO_2_21,
    AspectRatioOption.RATIO_1_85,
)
