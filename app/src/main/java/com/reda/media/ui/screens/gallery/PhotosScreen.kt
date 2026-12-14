package com.reda.media.ui.screens.gallery

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.reda.media.R
import com.reda.media.data.media.MediaPermissions
import com.reda.media.domain.models.Album
import com.reda.media.domain.models.MediaPermissionStatus
import com.reda.media.domain.models.PhotoItem
import com.reda.media.ui.components.MediaPermissionCard
import com.reda.media.ui.components.ThumbnailImage

/**
 * The photos section: permission gate, album filter and a paged thumbnail grid. A tap
 * opens the full screen viewer at that photo.
 */
@Composable
fun PhotosScreen(
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PhotosViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(MediaPermissions.status(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        status = MediaPermissions.status(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        status = MediaPermissions.status(context)
    }

    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val selectedAlbum by viewModel.selectedAlbum.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()

    LaunchedEffect(status) {
        if (status.canRead) viewModel.refreshAlbums()
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!status.canRead) {
            MediaPermissionCard(
                status = status,
                onRequest = { permissionLauncher.launch(MediaPermissions.required()) },
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
            return@Column
        }

        if (status == MediaPermissionStatus.PARTIAL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.permission_partial_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.TextButton(
                    onClick = { permissionLauncher.launch(MediaPermissions.required()) },
                ) {
                    Text(text = stringResource(R.string.permission_partial_action))
                }
            }
        }

        AlbumRow(
            albums = albums,
            selectedAlbum = selectedAlbum,
            onSelect = viewModel::selectAlbum,
        )

        PhotoGrid(
            viewModel = viewModel,
            favourites = favourites,
            onOpenPhoto = onOpenPhoto,
        )
    }
}

@Composable
private fun AlbumRow(
    albums: List<Album>,
    selectedAlbum: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selectedAlbum == null,
                onClick = { onSelect(null) },
                label = { Text(text = stringResource(R.string.albums_all)) },
            )
        }
        items(count = albums.size, key = { index -> albums[index].bucketId }) { index ->
            val album = albums[index]
            FilterChip(
                selected = selectedAlbum == album.bucketId,
                onClick = { onSelect(album.bucketId) },
                label = { Text(text = album.name) },
            )
        }
    }
}

@Composable
private fun PhotoGrid(
    viewModel: PhotosViewModel,
    favourites: Set<Long>,
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
) {
    val photos = viewModel.photos.collectAsLazyPagingItems()
    val mediaChanges by viewModel.mediaChanges.collectAsStateWithLifecycle()
    LaunchedEffect(mediaChanges) {
        if (mediaChanges > 0L) {
            photos.refresh()
            viewModel.refreshAlbums()
        }
    }
    val album by viewModel.selectedAlbum.collectAsStateWithLifecycle()

    if (photos.itemCount == 0 && photos.loadState.refresh is LoadState.NotLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.empty_photos_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.empty_photos_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(
            count = photos.itemCount,
            key = { index -> photos.peek(index)?.id ?: index.toLong() },
        ) { index ->
            val photo = photos[index]
            if (photo != null) {
                PhotoCell(
                    photo = photo,
                    isFavourite = favourites.contains(photo.id),
                    onClick = { onOpenPhoto(album, photo.id) },
                )
            }
        }
    }
}

@Composable
private fun PhotoCell(
    photo: PhotoItem,
    isFavourite: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        ThumbnailImage(
            uri = photo.uri,
            contentDescription = photo.name,
            modifier = Modifier.fillMaxSize(),
        )
        if (isFavourite) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = stringResource(R.string.cd_favourite),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp),
            )
        }
    }
}
