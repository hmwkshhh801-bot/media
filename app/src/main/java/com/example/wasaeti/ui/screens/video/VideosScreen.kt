package com.example.wasaeti.ui.screens.video

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.filled.MoreVert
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
import com.example.wasaeti.domain.models.Album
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
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedFolder.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()

    LaunchedEffect(status) {
        if (status.canRead) viewModel.refreshFolders()
    }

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

        VideosFilterRow(selected = filter, onSelect = viewModel::selectFilter)

        if (filter == VideoFilter.FOLDERS) {
            FolderRow(
                folders = folders,
                selected = selectedFolder,
                onSelect = viewModel::selectFolder,
            )
        }

        CountsStrip(summary = summary)

        if (filter == VideoFilter.ALL) {
            continueWatching?.let { card ->
                ContinueWatchingCard(
                    video = card.video,
                    positionMs = card.positionMs,
                    onPlay = { onOpenVideo(card.video.id) },
                )
            }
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

        VideoList(
            viewModel = viewModel,
            favourites = favourites,
            filter = filter,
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

/** The three chips the design puts above the videos: الكل, حديثة, المجلدات. */
@Composable
private fun VideosFilterRow(selected: VideoFilter, onSelect: (VideoFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VideosChip(R.string.videos_filter_all, selected == VideoFilter.ALL) {
            onSelect(VideoFilter.ALL)
        }
        VideosChip(R.string.videos_filter_recent, selected == VideoFilter.RECENT) {
            onSelect(VideoFilter.RECENT)
        }
        VideosChip(R.string.videos_filter_folders, selected == VideoFilter.FOLDERS) {
            onSelect(VideoFilter.FOLDERS)
        }
    }
}

@Composable
private fun VideosChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** One chip per folder, plus كل المجلدات, shown only while the المجلدات chip is on. */
@Composable
private fun FolderRow(
    folders: List<Album>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            VideosChip(R.string.videos_folder_all, selected == null) { onSelect(null) }
        }
        items(count = folders.size, key = { index -> folders[index].bucketId }) { index ->
            val folder = folders[index]
            VideosChipLabel(
                label = folder.name,
                selected = selected == folder.bucketId,
                onClick = { onSelect(folder.bucketId) },
            )
        }
    }
}

@Composable
private fun VideosChipLabel(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** The one big card the design puts first: the video the user stopped in the middle of. */
@Composable
private fun ContinueWatchingCard(
    video: VideoItem,
    positionMs: Long,
    onPlay: () -> Unit,
) {
    val fraction = if (video.durationMs > 0L) {
        (positionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            text = stringResource(R.string.videos_continue),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onPlay),
        ) {
            ThumbnailImage(
                uri = video.uri,
                contentDescription = video.name,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Text(
                text = "${video.name} · ${formatDuration(positionMs)} / " +
                    formatDuration(video.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            )
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

/** The list itself: a 120x68 thumbnail, the name, "المدة · الحجم" and a three-dot menu. */
@Composable
private fun VideoList(
    viewModel: VideosViewModel,
    favourites: Set<Long>,
    filter: VideoFilter,
    onOpenVideo: (Long) -> Unit,
) {
    val videos = viewModel.videos.collectAsLazyPagingItems()
    val mediaChanges by viewModel.mediaChanges.collectAsStateWithLifecycle()
    // The first value is just the counter's starting point. Refreshing on it threw away the
    // page that was already loading and started the whole scan again, which is what made the
    // page look stuck when it was opened.
    var seenMediaChange by remember { mutableStateOf(mediaChanges) }
    LaunchedEffect(mediaChanges) {
        if (mediaChanges != seenMediaChange) {
            seenMediaChange = mediaChanges
            videos.refresh()
        }
    }

    if (videos.itemCount == 0 && videos.loadState.refresh is androidx.paging.LoadState.Loading) {
        // Something on screen while the first scan runs, instead of an empty page.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }

    if (videos.itemCount == 0 && videos.loadState.refresh is androidx.paging.LoadState.NotLoading) {
        EmptyVideos()
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.videos_all_videos),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 2.dp),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(
                count = videos.itemCount,
                key = { index -> "video-${videos.peek(index)?.id ?: index}" },
            ) { index ->
                val video = videos[index]
                if (video != null) {
                    VideoRow(
                        video = video,
                        isFavourite = favourites.contains(video.id),
                        onOpen = { onOpenVideo(video.id) },
                        onToggleFavourite = { viewModel.toggleFavourite(video.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoRow(
    video: VideoItem,
    isFavourite: Boolean,
    onOpen: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(8.dp)),
        ) {
            ThumbnailImage(
                uri = video.uri,
                contentDescription = video.name,
                modifier = Modifier.fillMaxSize(),
            )
            if (isFavourite) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.cd_favourite),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(14.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
        ) {
            Text(
                text = video.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${formatDuration(video.durationMs)} · ${formatSize(video.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.videos_menu_play),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.videos_menu_play)) },
                    onClick = {
                        menuOpen = false
                        onOpen()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                if (isFavourite) {
                                    R.string.videos_menu_favourite_remove
                                } else {
                                    R.string.videos_menu_favourite_add
                                },
                            ),
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onToggleFavourite()
                    },
                )
            }
        }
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
