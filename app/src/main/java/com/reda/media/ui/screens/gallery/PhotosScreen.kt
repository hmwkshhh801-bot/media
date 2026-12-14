package com.reda.media.ui.screens.gallery

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Photos: albums on top, the grid below. Tapping a photo selects it and pins an action bar
 * to the bottom of the screen with move, delete and share; a double tap opens the photo.
 * Selecting several photos applies the chosen action to all of them.
 */
@Composable
fun PhotosScreen(
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
    onSendToVault: (List<Uri>) -> Unit,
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

    var selection by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val knownUris = remember { mutableStateMapOf<Long, Uri>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(status) {
        if (status.canRead) viewModel.refreshAlbums()
    }

    // The phone asks for its own confirmation before anything is deleted, so the delete is
    // one system dialog for the whole selection.
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selection = emptySet()
            viewModel.refreshAlbums()
        }
    }

    fun selectedUris(): List<Uri> = selection.mapNotNull { knownUris[it] }

    fun deleteSelected() {
        val uris = selectedUris()
        if (uris.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val request = runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, uris)
            }.getOrNull()
            if (request != null) {
                deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                return
            }
        }
        scope.launch {
            withContext(Dispatchers.IO) {
                uris.forEach { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
            }
            selection = emptySet()
            viewModel.refreshAlbums()
        }
    }

    fun shareSelected() {
        val uris = selectedUris()
        if (uris.isEmpty()) return
        val share = Intent(Intent.ACTION_SEND_MULTIPLE)
            .setType("image/*")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            context.startActivity(
                Intent.createChooser(share, context.getString(R.string.photos_share)),
            )
        }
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
            selected = selection,
            onRegister = { id, uri -> knownUris[id] = uri },
            onToggle = { id ->
                selection = if (selection.contains(id)) selection - id else selection + id
            },
            onOpenPhoto = onOpenPhoto,
            modifier = Modifier.weight(1f),
        )

        if (selection.isNotEmpty()) {
            PhotoActionBar(
                count = selection.size,
                actions = listOf(
                    PhotoAction(
                        label = R.string.photos_move,
                        icon = Icons.Filled.Lock,
                        onClick = {
                            val uris = selectedUris()
                            if (uris.isNotEmpty()) onSendToVault(uris)
                            selection = emptySet()
                        },
                    ),
                    PhotoAction(
                        label = R.string.photos_delete,
                        icon = Icons.Filled.Delete,
                        onClick = { deleteSelected() },
                    ),
                    PhotoAction(
                        label = R.string.photos_share,
                        icon = Icons.Filled.Share,
                        onClick = { shareSelected() },
                    ),
                ),
                onClear = { selection = emptySet() },
            )
        }
    }
}

private data class PhotoAction(
    val label: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/** The bar that sits at the bottom while photos are selected. It never covers the grid. */
@Composable
private fun PhotoActionBar(
    count: Int,
    actions: List<PhotoAction>,
    onClear: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.photos_selected, count),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.photos_clear_selection),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions.forEach { action ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(onClick = action.onClick)
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(action.label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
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
    selected: Set<Long>,
    onRegister: (Long, Uri) -> Unit,
    onToggle: (Long) -> Unit,
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
    modifier: Modifier = Modifier,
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
            modifier = modifier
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(
            count = photos.itemCount,
            key = { index -> photos.peek(index)?.id ?: index.toLong() },
        ) { index ->
            val photo = photos[index]
            if (photo != null) {
                LaunchedEffect(photo.id) { onRegister(photo.id, photo.uri) }
                PhotoCell(
                    photo = photo,
                    isFavourite = favourites.contains(photo.id),
                    selected = selected.contains(photo.id),
                    // A tap opens the photo; a long press starts a selection, and while a
                    // selection is on, a tap adds to it.
                    onClick = {
                        if (selected.isNotEmpty()) onToggle(photo.id) else onOpenPhoto(album, photo.id)
                    },
                    onLongClick = { onToggle(photo.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoCell(
    photo: PhotoItem,
    isFavourite: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        ThumbnailImage(
            uri = photo.uri,
            contentDescription = photo.name,
            modifier = Modifier.fillMaxSize(),
        )
        if (isFavourite && !selected) {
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
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
