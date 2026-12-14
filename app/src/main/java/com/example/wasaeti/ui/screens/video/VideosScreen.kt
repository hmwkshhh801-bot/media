package com.example.wasaeti.ui.screens.video

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.wasaeti.R
import com.example.wasaeti.data.media.MediaPermissions
import com.example.wasaeti.domain.models.MediaPermissionStatus
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.domain.models.HomeSummary
import com.example.wasaeti.domain.models.VideoSort
import com.example.wasaeti.ui.components.MediaPermissionCard
import com.example.wasaeti.ui.components.ThumbnailImage
import com.example.wasaeti.ui.components.formatDuration
import com.example.wasaeti.ui.components.formatSize
import com.example.wasaeti.ui.screens.common.MediaCountsViewModel

/**
 * The videos section: a permission gate, a sort row and a paged grid. Nothing here
 * reads a file directly; the grid asks the repository for one page at a time and the
 * cells show system thumbnails.
 */
@Composable
fun VideosScreen(
    onOpenVideo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VideosViewModel = hiltViewModel(),
    countsViewModel: MediaCountsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(MediaPermissions.status(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        status = MediaPermissions.status(context)
    }

    val summary by countsViewModel.summary.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // Only the permission is re-checked here; the counts follow MediaStore changes.
        status = MediaPermissions.status(context)
    }

    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        CountsStrip(summary = summary)

        if (!status.canRead) {
            MediaPermissionCard(
                status = status,
                onRequest = { permissionLauncher.launch(MediaPermissions.required()) },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
            )
            return@Column
        }

        if (status == MediaPermissionStatus.PARTIAL) {
            PartialAccessNotice(
                onSelectMore = { permissionLauncher.launch(MediaPermissions.required()) },
            )
        }

        SortRow(
            options = VideoSort.entries,
            selected = sortOrder,
            label = { sort ->
                stringResource(
                    when (sort) {
                        VideoSort.DATE -> R.string.sort_date
                        VideoSort.NAME -> R.string.sort_name
                        VideoSort.SIZE -> R.string.sort_size
                        VideoSort.DURATION -> R.string.sort_duration
                    },
                )
            },
            onSelect = viewModel::setSort,
        )

        VideoGrid(
            viewModel = viewModel,
            favourites = favourites,
            onOpenVideo = onOpenVideo,
        )
    }
}

@Composable
private fun CountsStrip(summary: HomeSummary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CountItem(
            icon = Icons.Filled.VideoLibrary,
            value = summary.videoCount,
            label = stringResource(R.string.stat_videos),
        )
        CountItem(
            icon = Icons.Filled.PhotoLibrary,
            value = summary.photoCount,
            label = stringResource(R.string.stat_photos),
        )
        CountItem(
            icon = Icons.Filled.Favorite,
            value = summary.favoriteCount,
            label = stringResource(R.string.stat_favourites),
        )
    }
}

@Composable
private fun CountItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: Int,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = "$value $label",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PartialAccessNotice(onSelectMore: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.permission_partial_message),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        androidx.compose.material3.TextButton(onClick = onSelectMore) {
            Text(text = stringResource(R.string.permission_partial_action))
        }
    }
}

@Composable
private fun <T> SortRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(text = label(option)) },
            )
        }
    }
}

@Composable
private fun VideoGrid(
    viewModel: VideosViewModel,
    favourites: Set<Long>,
    onOpenVideo: (Long) -> Unit,
) {
    val videos = viewModel.videos.collectAsLazyPagingItems()
    val mediaChanges by viewModel.mediaChanges.collectAsStateWithLifecycle()
    LaunchedEffect(mediaChanges) {
        if (mediaChanges > 0L) videos.refresh()
    }

    if (videos.itemCount == 0 && videos.loadState.refresh is androidx.paging.LoadState.NotLoading) {
        EmptyVideos()
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            count = videos.itemCount,
            key = { index -> videos.peek(index)?.id ?: index.toLong() },
        ) { index ->
            val video = videos[index]
            if (video != null) {
                VideoCell(
                    video = video,
                    isFavourite = favourites.contains(video.id),
                    onClick = { onOpenVideo(video.id) },
                )
            }
        }
    }
}

@Composable
private fun VideoCell(
    video: VideoItem,
    isFavourite: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(bottom = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f),
        ) {
            ThumbnailImage(
                uri = video.uri,
                contentDescription = video.name,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = formatDuration(video.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.cd_play),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp),
            )
            if (isFavourite) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.cd_favourite),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp),
                )
            }
        }
        Text(
            text = video.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp),
        )
        Text(
            text = formatSize(video.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 2.dp),
        )
    }
}

@Composable
private fun EmptyVideos() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.empty_videos_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.empty_videos_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
